package com.music.ONEFLIX.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.os.Bundle
import android.os.SystemClock
import android.util.LruCache
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.music.ONEFLIX.stream.data.WatchStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

enum class WidgetSizeTier { SMALL, MEDIUM, LARGE }

data class WidgetDimsDp(val widthDp: Int, val heightDp: Int)

abstract class StreamAsyncWidgetProvider : AppWidgetProvider() {
    protected abstract val defaultWidthDp: Int
    protected abstract val defaultHeightDp: Int

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        renderAsync(context, appWidgetIds)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle?,
    ) {
        renderAsync(context, intArrayOf(appWidgetId))
    }

    protected fun renderAsync(context: Context, ids: IntArray) {
        if (ids.isEmpty()) return
        val pending = goAsync()
        val app = context.applicationContext
        OneFlixWidgets.scope.launch {
            try {
                WatchStore.init(app)
                val manager = runCatching { AppWidgetManager.getInstance(app) }.getOrNull() ?: return@launch
                val deadline = SystemClock.elapsedRealtime() + BROADCAST_BUDGET_MS
                for (id in ids) {
                    val budget = minOf(WIDGET_TIMEOUT_MS, deadline - SystemClock.elapsedRealtime())
                    if (budget <= 0L) break
                    val dims = OneFlixWidgets.measureDp(app, manager, id, defaultWidthDp, defaultHeightDp)
                    withTimeoutOrNull(budget) {
                        renderWidget(app, manager, id, dims)
                    }
                }
            } finally {
                runCatching { pending.finish() }
            }
        }
    }

    protected abstract suspend fun renderWidget(
        context: Context,
        manager: AppWidgetManager,
        id: Int,
        dims: WidgetDimsDp,
    )

    companion object {
        private const val BROADCAST_BUDGET_MS = 8_000L
        private const val WIDGET_TIMEOUT_MS = 3_500L
    }
}

object OneFlixWidgets {
    internal val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val posterCache = object : LruCache<String, Bitmap>(6 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }
    private val failedUrls = ConcurrentHashMap<String, Long>()
    private const val FAILURE_COOLDOWN_MS = 30_000L

    fun refreshAll(context: Context) {
        refreshContinueWatching(context)
        refreshMyList(context)
        refreshFeatured(context)
        refreshQuickAccess(context)
    }

    fun refreshContinueWatching(context: Context) {
        ContinueWatchingWidget.refreshAll(context.applicationContext)
    }

    fun refreshMyList(context: Context) {
        MyListWidget.refreshAll(context.applicationContext)
    }

    fun refreshFeatured(context: Context) {
        FeaturedContentWidget.refreshAll(context.applicationContext)
    }

    fun refreshQuickAccess(context: Context) {
        QuickAccessWidget.refreshAll(context.applicationContext)
    }

    internal inline fun <reified T : AppWidgetProvider> widgetIds(context: Context, manager: AppWidgetManager): IntArray =
        runCatching { manager.getAppWidgetIds(ComponentName(context, T::class.java)) }.getOrDefault(IntArray(0))

    internal fun measureDp(
        context: Context,
        manager: AppWidgetManager,
        id: Int,
        defaultW: Int,
        defaultH: Int,
    ): WidgetDimsDp {
        val options = runCatching { manager.getAppWidgetOptions(id) }.getOrNull()
        val landscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val wKey = if (landscape) AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH
        val hKey = if (landscape) AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT
        val w = (options?.getInt(wKey, 0)?.takeIf { it > 0 } ?: defaultW).coerceIn(110, 460)
        val h = (options?.getInt(hKey, 0)?.takeIf { it > 0 } ?: defaultH).coerceIn(48, 460)
        return WidgetDimsDp(w, h)
    }

    internal fun dpToPx(context: Context, dp: Float): Int =
        (dp * context.resources.displayMetrics.density).roundToInt().coerceAtLeast(1)

    internal fun classifySize(dims: WidgetDimsDp): WidgetSizeTier = when {
        dims.heightDp >= 200 -> WidgetSizeTier.LARGE
        dims.widthDp >= 210 -> WidgetSizeTier.MEDIUM
        else -> WidgetSizeTier.SMALL
    }

    internal suspend fun loadPosterTile(
        context: Context,
        url: String?,
        widthPx: Int,
        heightPx: Int,
        cornerRadiusPx: Float,
        withBottomScrim: Boolean = false,
    ): Bitmap? {
        if (url.isNullOrBlank()) return null
        val key = "$url|$widthPx|$heightPx|$withBottomScrim"
        posterCache[key]?.takeIf { !it.isRecycled }?.let { return it }
        val failedAt = failedUrls[url]
        if (failedAt != null && SystemClock.elapsedRealtime() - failedAt < FAILURE_COOLDOWN_MS) {
            return null
        }
        val source = runCatching {
            val request = ImageRequest.Builder(context)
                .data(url)
                .size(maxOf(widthPx, 120), maxOf(heightPx, 120))
                .allowHardware(false)
                .build()
            (SingletonImageLoader.get(context).execute(request) as? SuccessResult)?.image?.toBitmap()
        }.getOrNull()
        if (source == null) {
            failedUrls[url] = SystemClock.elapsedRealtime()
            return null
        }

        val composed = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(composed)
        val scale = maxOf(widthPx.toFloat() / source.width, heightPx.toFloat() / source.height)
        val dx = (widthPx - source.width * scale) / 2f
        val dy = (heightPx - source.height * scale) * 0.25f
        val matrix = Matrix().apply {
            setScale(scale, scale)
            postTranslate(dx, dy)
        }
        canvas.drawBitmap(source, matrix, Paint(Paint.FILTER_BITMAP_FLAG))

        if (withBottomScrim) {
            val scrimTop = heightPx * 0.48f
            canvas.drawRect(
                0f,
                scrimTop,
                widthPx.toFloat(),
                heightPx.toFloat(),
                Paint().apply {
                    shader = LinearGradient(
                        0f,
                        scrimTop,
                        0f,
                        heightPx.toFloat(),
                        Color.TRANSPARENT,
                        0xD907090E.toInt(),
                        Shader.TileMode.CLAMP,
                    )
                },
            )
        }

        val rounded = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        Canvas(rounded).drawRoundRect(
            RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat()),
            cornerRadiusPx,
            cornerRadiusPx,
            Paint().apply {
                isAntiAlias = true
                shader = BitmapShader(composed, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            },
        )
        composed.recycle()
        posterCache.put(key, rounded)
        return rounded
    }
}
