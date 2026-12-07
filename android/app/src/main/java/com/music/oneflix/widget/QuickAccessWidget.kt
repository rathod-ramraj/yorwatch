package com.music.ONEFLIX.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.music.ONEFLIX.R

class QuickAccessWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            render(context, appWidgetManager, id)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle?,
    ) {
        render(context, appWidgetManager, appWidgetId)
    }

    companion object {
        fun refreshAll(context: Context) {
            val manager = runCatching { AppWidgetManager.getInstance(context) }.getOrNull() ?: return
            for (id in OneFlixWidgets.widgetIds<QuickAccessWidget>(context, manager)) {
                render(context, manager, id)
            }
        }

        private fun render(context: Context, manager: AppWidgetManager, id: Int) {
            val dims = OneFlixWidgets.measureDp(context, manager, id, 250, 56)
            val labelVisibility = if (dims.widthDp >= 220) View.VISIBLE else View.GONE

            val views = RemoteViews(context.packageName, R.layout.widget_stream_quick_access).apply {
                setViewVisibility(R.id.qa_label_home, labelVisibility)
                setViewVisibility(R.id.qa_label_movies, labelVisibility)
                setViewVisibility(R.id.qa_label_tv, labelVisibility)
                setViewVisibility(R.id.qa_label_anime, labelVisibility)
                setViewVisibility(R.id.qa_label_search, labelVisibility)

                setOnClickPendingIntent(
                    R.id.qa_home,
                    StreamDeepLink.openTabPendingIntent(context, id * 10 + 1, StreamDeepLink.TAB_HOME),
                )
                setOnClickPendingIntent(
                    R.id.qa_movies,
                    StreamDeepLink.openTabPendingIntent(context, id * 10 + 2, StreamDeepLink.TAB_MOVIES),
                )
                setOnClickPendingIntent(
                    R.id.qa_tv,
                    StreamDeepLink.openTabPendingIntent(context, id * 10 + 3, StreamDeepLink.TAB_TV),
                )
                setOnClickPendingIntent(
                    R.id.qa_anime,
                    StreamDeepLink.openTabPendingIntent(context, id * 10 + 4, StreamDeepLink.TAB_ANIME),
                )
                setOnClickPendingIntent(
                    R.id.qa_search,
                    StreamDeepLink.openTabPendingIntent(
                        context = context,
                        requestCode = id * 10 + 5,
                        tabIndex = StreamDeepLink.TAB_HOME,
                        openSearch = true,
                    ),
                )
            }
            manager.updateAppWidget(id, views)
        }
    }
}
