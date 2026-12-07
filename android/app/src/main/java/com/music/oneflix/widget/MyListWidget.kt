package com.music.ONEFLIX.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import com.music.ONEFLIX.R
import com.music.ONEFLIX.stream.data.TmdbClient
import com.music.ONEFLIX.stream.data.WatchStore
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

class MyListWidget : StreamAsyncWidgetProvider() {
    override val defaultWidthDp: Int = 250
    override val defaultHeightDp: Int = 140

    override suspend fun renderWidget(
        context: Context,
        manager: AppWidgetManager,
        id: Int,
        dims: WidgetDimsDp,
    ) {
        val saved = (WatchStore.watchlist.value + WatchStore.favorites.value)
            .distinctBy { it.mediaType to it.id }

        val views = RemoteViews(context.packageName, R.layout.widget_stream_my_list)
        val openMyListIntent = StreamDeepLink.openTabPendingIntent(
            context = context,
            requestCode = id * 20 + 1,
            openMyList = true,
        )
        views.setOnClickPendingIntent(R.id.mylist_open_all, openMyListIntent)

        if (saved.isEmpty()) {
            views.setViewVisibility(R.id.mylist_content, View.GONE)
            views.setViewVisibility(R.id.mylist_empty, View.VISIBLE)
            views.setOnClickPendingIntent(R.id.mylist_root, openMyListIntent)
            manager.updateAppWidget(id, views)
            return
        }

        views.setViewVisibility(R.id.mylist_content, View.VISIBLE)
        views.setViewVisibility(R.id.mylist_empty, View.GONE)
        views.setOnClickPendingIntent(R.id.mylist_root, openMyListIntent)
        views.setTextViewText(R.id.mylist_header, "MY LIST · ${saved.size}")

        val tier = OneFlixWidgets.classifySize(dims)
        val cols = if (tier == WidgetSizeTier.SMALL) 2 else 3
        val rows = if (tier == WidgetSizeTier.LARGE && saved.size > cols) 2 else 1
        val visibleItems = saved.take(cols * rows)

        val tileW = OneFlixWidgets.dpToPx(context, ((dims.widthDp - 36f) / cols).coerceAtLeast(64f))
        val tileH = OneFlixWidgets.dpToPx(
            context,
            (((dims.heightDp - 52f) / rows).coerceAtLeast(72f)),
        )
        val radiusPx = OneFlixWidgets.dpToPx(context, 10f).toFloat()

        val bitmaps = coroutineScope {
            visibleItems.map { entry ->
                async {
                    OneFlixWidgets.loadPosterTile(
                        context = context,
                        url = TmdbClient.imageUrl(entry.posterPath ?: entry.backdropPath, "w342"),
                        widthPx = tileW,
                        heightPx = tileH,
                        cornerRadiusPx = radiusPx,
                        withBottomScrim = true,
                    )
                }
            }.awaitAll()
        }

        val row1Ids = arrayOf(
            Triple(R.id.mylist_tile_0, R.id.mylist_img_0, R.id.mylist_title_0),
            Triple(R.id.mylist_tile_1, R.id.mylist_img_1, R.id.mylist_title_1),
            Triple(R.id.mylist_tile_2, R.id.mylist_img_2, R.id.mylist_title_2),
        )
        val row2Ids = arrayOf(
            Triple(R.id.mylist_tile_3, R.id.mylist_img_3, R.id.mylist_title_3),
            Triple(R.id.mylist_tile_4, R.id.mylist_img_4, R.id.mylist_title_4),
            Triple(R.id.mylist_tile_5, R.id.mylist_img_5, R.id.mylist_title_5),
        )

        bindRowTiles(context, views, row1Ids, saved, bitmaps, offset = 0, cols = cols, baseReq = id * 20 + 2)
        views.setViewVisibility(R.id.mylist_row_2, if (rows == 2) View.VISIBLE else View.GONE)
        if (rows == 2) {
            bindRowTiles(context, views, row2Ids, saved, bitmaps, offset = cols, cols = cols, baseReq = id * 20 + 10)
        }

        manager.updateAppWidget(id, views)
    }

    private fun bindRowTiles(
        context: Context,
        views: RemoteViews,
        slotIds: Array<Triple<Int, Int, Int>>,
        saved: List<com.music.ONEFLIX.stream.data.MyListEntry>,
        bitmaps: List<android.graphics.Bitmap?>,
        offset: Int,
        cols: Int,
        baseReq: Int,
    ) {
        for (col in slotIds.indices) {
            val (tileId, imgId, titleId) = slotIds[col]
            if (col >= cols) {
                views.setViewVisibility(tileId, View.GONE)
                continue
            }
            val itemIdx = offset + col
            val item = saved.getOrNull(itemIdx)
            if (item == null) {
                views.setViewVisibility(tileId, View.INVISIBLE)
                continue
            }
            views.setViewVisibility(tileId, View.VISIBLE)
            views.setTextViewText(titleId, item.title)
            val bmp = bitmaps.getOrNull(itemIdx)
            if (bmp != null) {
                views.setImageViewBitmap(imgId, bmp)
            } else {
                views.setImageViewResource(imgId, android.R.color.transparent)
            }
            views.setOnClickPendingIntent(
                tileId,
                StreamDeepLink.openDetailPendingIntent(
                    context = context,
                    requestCode = baseReq + col,
                    mediaId = item.id,
                    mediaType = item.mediaType,
                    title = item.title,
                    posterPath = item.posterPath,
                    backdropPath = item.backdropPath,
                    isAnime = item.isAnime,
                    aniListId = item.aniListId,
                ),
            )
        }
    }

    companion object {
        fun refreshAll(context: Context) {
            val app = context.applicationContext
            OneFlixWidgets.scope.launch {
                WatchStore.init(app)
                val manager = runCatching { AppWidgetManager.getInstance(app) }.getOrNull() ?: return@launch
                val ids = OneFlixWidgets.widgetIds<MyListWidget>(app, manager)
                if (ids.isEmpty()) return@launch
                val provider = MyListWidget()
                for (id in ids) {
                    val dims = OneFlixWidgets.measureDp(app, manager, id, 250, 140)
                    provider.renderWidget(app, manager, id, dims)
                }
            }
        }
    }
}
