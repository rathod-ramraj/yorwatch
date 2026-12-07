package com.music.ONEFLIX.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import com.music.ONEFLIX.R
import com.music.ONEFLIX.stream.data.ContinueWatchingEntry
import com.music.ONEFLIX.stream.data.TmdbClient
import com.music.ONEFLIX.stream.data.WatchStore
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

class ContinueWatchingWidget : StreamAsyncWidgetProvider() {
    override val defaultWidthDp: Int = 250
    override val defaultHeightDp: Int = 120

    override suspend fun renderWidget(
        context: Context,
        manager: AppWidgetManager,
        id: Int,
        dims: WidgetDimsDp,
    ) {
        val allEntries = WatchStore.continueWatching.value
        val entry = allEntries.firstOrNull()
        if (entry == null) {
            val views = RemoteViews(context.packageName, R.layout.widget_stream_continue_watching).apply {
                setViewVisibility(R.id.cw_content, View.GONE)
                setViewVisibility(R.id.cw_backdrop, View.GONE)
                setViewVisibility(R.id.cw_empty, View.VISIBLE)
                setOnClickPendingIntent(
                    R.id.cw_root,
                    StreamDeepLink.openTabPendingIntent(context, id * 20 + 19, StreamDeepLink.TAB_HOME),
                )
            }
            manager.updateAppWidget(id, views)
            return
        }

        val tier = OneFlixWidgets.classifySize(dims)
        val widthPx = OneFlixWidgets.dpToPx(context, dims.widthDp.toFloat())
        val heightPx = OneFlixWidgets.dpToPx(context, dims.heightDp.toFloat())
        val cornerPx = OneFlixWidgets.dpToPx(context, 16f).toFloat()
        val bandPx = OneFlixWidgets.dpToPx(
            context,
            when (tier) {
                WidgetSizeTier.SMALL -> 68f
                WidgetSizeTier.MEDIUM -> 80f
                WidgetSizeTier.LARGE -> 126f
            },
        )

        val backdropUrl = TmdbClient.imageUrl(entry.backdropPath ?: entry.posterPath, "w780")
        val posterUrl = TmdbClient.imageUrl(entry.posterPath ?: entry.backdropPath, "w342")
        val (thumbW, thumbH) = when (tier) {
            WidgetSizeTier.SMALL -> 38f to 56f
            WidgetSizeTier.MEDIUM -> 54f to 80f
            WidgetSizeTier.LARGE -> 70f to 104f
        }
        val recentItems = if (tier == WidgetSizeTier.LARGE) allEntries.drop(1).take(3) else emptyList()
        val recentTileW = OneFlixWidgets.dpToPx(context, ((dims.widthDp - 40f) / 3f).coerceAtLeast(60f))
        val recentTileH = OneFlixWidgets.dpToPx(context, 84f)
        val thumbRadiusPx = OneFlixWidgets.dpToPx(context, 9f).toFloat()

        val (backdropBmp, posterBmp, recentBmps) = coroutineScope {
            val bgDeferred = async {
                MediaWidgetArt.render(
                    context = context,
                    artworkUrl = backdropUrl,
                    widthPx = widthPx,
                    heightPx = heightPx,
                    bandPx = bandPx,
                    key = "cw_bg_${tier.name}_${entry.mediaType}_${entry.id}",
                    cornerRadiusPx = cornerPx,
                )
            }
            val thumbDeferred = async {
                OneFlixWidgets.loadPosterTile(
                    context = context,
                    url = posterUrl,
                    widthPx = OneFlixWidgets.dpToPx(context, thumbW),
                    heightPx = OneFlixWidgets.dpToPx(context, thumbH),
                    cornerRadiusPx = thumbRadiusPx,
                )
            }
            val recentDeferred = async {
                recentItems.map { item ->
                    async {
                        OneFlixWidgets.loadPosterTile(
                            context = context,
                            url = TmdbClient.imageUrl(item.posterPath ?: item.backdropPath, "w342"),
                            widthPx = recentTileW,
                            heightPx = recentTileH,
                            cornerRadiusPx = thumbRadiusPx,
                            withBottomScrim = true,
                        )
                    }
                }.awaitAll()
            }
            Triple(bgDeferred.await(), thumbDeferred.await(), recentDeferred.await())
        }

        val views = RemoteViews(context.packageName, R.layout.widget_stream_continue_watching).apply {
            setViewVisibility(R.id.cw_content, View.VISIBLE)
            setViewVisibility(R.id.cw_backdrop, View.VISIBLE)
            setViewVisibility(R.id.cw_empty, View.GONE)
            setImageViewBitmap(R.id.cw_backdrop, backdropBmp)

            setViewVisibility(R.id.cw_poster_small, if (tier == WidgetSizeTier.SMALL) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.cw_poster, if (tier == WidgetSizeTier.MEDIUM) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.cw_poster_large, if (tier == WidgetSizeTier.LARGE) View.VISIBLE else View.GONE)
            val targetPosterId = when (tier) {
                WidgetSizeTier.SMALL -> R.id.cw_poster_small
                WidgetSizeTier.MEDIUM -> R.id.cw_poster
                WidgetSizeTier.LARGE -> R.id.cw_poster_large
            }
            if (posterBmp != null) {
                setImageViewBitmap(targetPosterId, posterBmp)
            }

            setTextViewText(R.id.cw_badge, badgeFor(entry))
            setTextViewText(R.id.cw_title, entry.title)
            val showOverview = tier == WidgetSizeTier.LARGE && entry.overview.isNotBlank()
            setViewVisibility(R.id.cw_overview, if (showOverview) View.VISIBLE else View.GONE)
            if (showOverview) {
                setTextViewText(R.id.cw_overview, entry.overview)
            }

            val progress = entry.progressPercent.coerceIn(1, 100)
            setProgressBar(R.id.cw_progress, 100, progress, false)
            val subtitle = buildString {
                append("$progress% watched")
                if (tier != WidgetSizeTier.SMALL) {
                    entry.serverLabel?.takeIf { it.isNotBlank() }?.let {
                        append("  ·  ")
                        append(it)
                    }
                }
            }
            setTextViewText(R.id.cw_subtitle, subtitle)
            setTextViewText(
                R.id.cw_resume_label,
                context.getString(
                    if (tier == WidgetSizeTier.SMALL) R.string.widget_resume_short else R.string.widget_resume_watching,
                ),
            )

            val detailIntent = StreamDeepLink.openDetailPendingIntent(
                context = context,
                requestCode = id * 20 + 2,
                mediaId = entry.id,
                mediaType = entry.mediaType,
                title = entry.title,
                posterPath = entry.posterPath,
                backdropPath = entry.backdropPath,
                isAnime = entry.isAnime,
                aniListId = entry.aniListId,
            )
            setOnClickPendingIntent(
                R.id.cw_resume_btn,
                StreamDeepLink.resumePendingIntent(context, id * 20 + 1, entry),
            )
            setOnClickPendingIntent(R.id.cw_root, detailIntent)
            setViewVisibility(R.id.cw_info_btn, if (tier != WidgetSizeTier.SMALL) View.VISIBLE else View.GONE)
            setOnClickPendingIntent(R.id.cw_info_btn, detailIntent)

            val showRecent = tier == WidgetSizeTier.LARGE && recentItems.isNotEmpty()
            setViewVisibility(R.id.cw_recent_section, if (showRecent) View.VISIBLE else View.GONE)
            if (showRecent) {
                val slots = arrayOf(
                    Triple(R.id.cw_recent_0, R.id.cw_recent_img_0, R.id.cw_recent_title_0),
                    Triple(R.id.cw_recent_1, R.id.cw_recent_img_1, R.id.cw_recent_title_1),
                    Triple(R.id.cw_recent_2, R.id.cw_recent_img_2, R.id.cw_recent_title_2),
                )
                for (i in slots.indices) {
                    val (tileId, imgId, titleId) = slots[i]
                    val item = recentItems.getOrNull(i)
                    if (item == null) {
                        setViewVisibility(tileId, View.INVISIBLE)
                        continue
                    }
                    setViewVisibility(tileId, View.VISIBLE)
                    setTextViewText(titleId, item.title)
                    recentBmps.getOrNull(i)?.let { setImageViewBitmap(imgId, it) }
                    setOnClickPendingIntent(
                        tileId,
                        StreamDeepLink.resumePendingIntent(context, id * 20 + 10 + i, item),
                    )
                }
            }
        }
        manager.updateAppWidget(id, views)
    }

    private fun badgeFor(entry: ContinueWatchingEntry): String = when {
        entry.mediaType == "tv" && entry.season != null && entry.episode != null ->
            if (entry.isAnime) "ANIME · S${entry.season}E${entry.episode}" else "S${entry.season} · E${entry.episode}"
        entry.isAnime -> "ANIME"
        entry.mediaType == "tv" -> "SERIES"
        else -> "MOVIE"
    }

    companion object {
        fun refreshAll(context: Context) {
            val app = context.applicationContext
            OneFlixWidgets.scope.launch {
                WatchStore.init(app)
                val manager = runCatching { AppWidgetManager.getInstance(app) }.getOrNull() ?: return@launch
                val ids = OneFlixWidgets.widgetIds<ContinueWatchingWidget>(app, manager)
                if (ids.isEmpty()) return@launch
                val provider = ContinueWatchingWidget()
                for (id in ids) {
                    val dims = OneFlixWidgets.measureDp(app, manager, id, 250, 120)
                    provider.renderWidget(app, manager, id, dims)
                }
            }
        }
    }
}
