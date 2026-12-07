package com.music.ONEFLIX.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.music.ONEFLIX.R
import com.music.ONEFLIX.stream.data.MediaItem
import com.music.ONEFLIX.stream.data.StreamCatalog
import com.music.ONEFLIX.stream.data.TmdbClient
import com.music.ONEFLIX.stream.data.WatchStore
import kotlinx.coroutines.launch
import java.util.Locale

class FeaturedContentWidget : StreamAsyncWidgetProvider() {
    override val defaultWidthDp: Int = 250
    override val defaultHeightDp: Int = 150

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_CYCLE_FEATURED) {
            val app = context.applicationContext
            val pending = goAsync()
            OneFlixWidgets.scope.launch {
                try {
                    WatchStore.init(app)
                    val items = ensureFeaturedCache(forceRefreshIfStale = true)
                    if (items.isNotEmpty()) {
                        val prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                        val next = (prefs.getInt(KEY_INDEX, 0) + 1) % items.size
                        prefs.edit().putInt(KEY_INDEX, next).apply()
                    }
                    refreshInternal(app, advanceIndex = false)
                } finally {
                    runCatching { pending.finish() }
                }
            }
            return
        }
        super.onReceive(context, intent)
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        val app = context.applicationContext
        OneFlixWidgets.scope.launch {
            try {
                WatchStore.init(app)
                refreshInternal(app, advanceIndex = true, targetIds = appWidgetIds)
            } finally {
                runCatching { pending.finish() }
            }
        }
    }

    override suspend fun renderWidget(
        context: Context,
        manager: AppWidgetManager,
        id: Int,
        dims: WidgetDimsDp,
    ) {
        val items = ensureFeaturedCache(forceRefreshIfStale = false)
        if (items.isEmpty()) {
            val views = RemoteViews(context.packageName, R.layout.widget_stream_featured).apply {
                setViewVisibility(R.id.feat_content, View.GONE)
                setViewVisibility(R.id.feat_backdrop, View.GONE)
                setViewVisibility(R.id.feat_empty, View.VISIBLE)
                setOnClickPendingIntent(
                    R.id.feat_root,
                    StreamDeepLink.openTabPendingIntent(context, id * 10 + 9, StreamDeepLink.TAB_HOME),
                )
            }
            manager.updateAppWidget(id, views)
            return
        }

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val idx = prefs.getInt(KEY_INDEX, 0).coerceAtLeast(0) % items.size
        val item = items[idx]
        val tier = OneFlixWidgets.classifySize(dims)
        val wide = tier != WidgetSizeTier.SMALL
        val widthPx = OneFlixWidgets.dpToPx(context, dims.widthDp.toFloat())
        val heightPx = OneFlixWidgets.dpToPx(context, dims.heightDp.toFloat())
        val cornerPx = OneFlixWidgets.dpToPx(context, 16f).toFloat()
        val bandPx = OneFlixWidgets.dpToPx(
            context,
            when (tier) {
                WidgetSizeTier.SMALL -> 82f
                WidgetSizeTier.MEDIUM -> 92f
                WidgetSizeTier.LARGE -> 124f
            },
        )
        val artPath = if (tier == WidgetSizeTier.MEDIUM) {
            item.backdropPath ?: item.posterPath
        } else {
            item.posterPath ?: item.backdropPath
        }
        val artUrl = TmdbClient.imageUrl(artPath, "w780")

        val backdropBmp = MediaWidgetArt.render(
            context = context,
            artworkUrl = artUrl,
            widthPx = widthPx,
            heightPx = heightPx,
            bandPx = bandPx,
            key = "feat_${tier.name}_${item.resolvedMediaType}_${item.id}",
            cornerRadiusPx = cornerPx,
        )

        val upcoming = item.upcomingReleaseDateText()
        val badgeText = when {
            upcoming != null -> "RELEASES ${upcoming.uppercase(Locale.US)}"
            item.isDetectedAnime -> "FEATURED ANIME"
            item.resolvedMediaType == "tv" -> "FEATURED SERIES"
            else -> "FEATURED"
        }
        val genres = item.genreIds.mapNotNull { StreamCatalog.genreNameFor(it) }.distinct().take(2)
        val subtitle = buildString {
            if (tier == WidgetSizeTier.LARGE) {
                item.displayDate?.takeIf { it.length >= 4 }?.take(4)?.let {
                    append(it)
                    append("  ·  ")
                }
            }
            if (genres.isNotEmpty()) {
                append(genres.joinToString(" · "))
            } else {
                append(if (item.resolvedMediaType == "tv") "TV Series" else "Movie")
            }
            if (item.voteAverage > 0.0) {
                append("  ·  ★ ")
                append(String.format(Locale.US, "%.1f", item.voteAverage))
            }
        }

        val cycleIntent = PendingIntent.getBroadcast(
            context,
            id * 10 + 4,
            Intent(context, FeaturedContentWidget::class.java).setAction(ACTION_CYCLE_FEATURED),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val detailIntent = StreamDeepLink.openDetailPendingIntent(
            context = context,
            requestCode = id * 10 + 1,
            mediaId = item.id,
            mediaType = item.resolvedMediaType,
            title = item.displayTitle,
            posterPath = item.posterPath,
            backdropPath = item.backdropPath,
            isAnime = item.isDetectedAnime,
            aniListId = item.aniListId,
        )

        val views = RemoteViews(context.packageName, R.layout.widget_stream_featured).apply {
            setViewVisibility(R.id.feat_content, View.VISIBLE)
            setViewVisibility(R.id.feat_backdrop, View.VISIBLE)
            setViewVisibility(R.id.feat_empty, View.GONE)
            setImageViewBitmap(R.id.feat_backdrop, backdropBmp)
            setTextViewText(R.id.feat_badge, badgeText)
            setTextViewText(R.id.feat_title, item.displayTitle)
            setTextViewText(R.id.feat_subtitle, subtitle)

            val showOverview = tier == WidgetSizeTier.LARGE && item.overview.isNotBlank()
            setViewVisibility(R.id.feat_overview, if (showOverview) View.VISIBLE else View.GONE)
            if (showOverview) {
                setTextViewText(R.id.feat_overview, item.overview)
            }

            val unreleased = item.isUnreleased()
            setViewVisibility(R.id.feat_play_btn, if (unreleased) View.GONE else View.VISIBLE)
            if (!unreleased) {
                setOnClickPendingIntent(
                    R.id.feat_play_btn,
                    StreamDeepLink.playFeaturedPendingIntent(context, id * 10 + 2, item),
                )
            }
            setOnClickPendingIntent(R.id.feat_info_btn, detailIntent)
            setOnClickPendingIntent(R.id.feat_root, detailIntent)
            setOnClickPendingIntent(R.id.feat_refresh, cycleIntent)
        }
        manager.updateAppWidget(id, views)
    }

    companion object {
        private const val ACTION_CYCLE_FEATURED = "com.music.ONEFLIX.action.WIDGET_CYCLE_FEATURED"
        private const val PREFS_NAME = "oneflix_stream_widgets"
        private const val KEY_INDEX = "featured_index"
        private const val CACHE_MAX_AGE_MS = 6L * 60L * 60L * 1000L

        private suspend fun ensureFeaturedCache(forceRefreshIfStale: Boolean): List<MediaItem> {
            val cached = WatchStore.featuredItems.value
            val stale = WatchStore.featuredCacheAgeMs() >= CACHE_MAX_AGE_MS
            if (cached.isEmpty() || (forceRefreshIfStale && stale)) {
                val fetched = runCatching {
                    TmdbClient.getTrending("all", "day").results
                        .filter { !it.posterPath.isNullOrBlank() || !it.backdropPath.isNullOrBlank() }
                        .take(8)
                }.getOrNull()
                if (!fetched.isNullOrEmpty()) {
                    WatchStore.cacheFeaturedItems(fetched)
                    return fetched
                }
            }
            return cached
        }

        private suspend fun refreshInternal(
            context: Context,
            advanceIndex: Boolean,
            targetIds: IntArray? = null,
        ) {
            val manager = runCatching { AppWidgetManager.getInstance(context) }.getOrNull() ?: return
            val ids = targetIds ?: OneFlixWidgets.widgetIds<FeaturedContentWidget>(context, manager)
            if (ids.isEmpty()) return
            val items = ensureFeaturedCache(forceRefreshIfStale = true)
            if (advanceIndex && items.isNotEmpty()) {
                val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val next = (prefs.getInt(KEY_INDEX, 0) + 1) % items.size
                prefs.edit().putInt(KEY_INDEX, next).apply()
            }
            val provider = FeaturedContentWidget()
            for (id in ids) {
                val dims = OneFlixWidgets.measureDp(context, manager, id, 250, 150)
                provider.renderWidget(context, manager, id, dims)
            }
        }

        fun refreshAll(context: Context) {
            val app = context.applicationContext
            OneFlixWidgets.scope.launch {
                WatchStore.init(app)
                refreshInternal(app, advanceIndex = false)
            }
        }
    }
}
