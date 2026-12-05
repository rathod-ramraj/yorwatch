package com.music.ONEFLIX.stream.ui

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.Color as AndroidColor
import android.media.AudioManager
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceResponse
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.ONEFLIX.stream.data.PlayerOrientationMode
import com.music.ONEFLIX.stream.data.AnimeStreamingServer
import com.music.ONEFLIX.stream.data.StreamingServer
import com.music.ONEFLIX.stream.data.WatchStore
import com.music.ONEFLIX.ui.components.MessageState
import com.music.ONEFLIX.ui.components.lightweightLiquidGlass
import com.music.ONEFLIX.ui.components.liquidGlassRim
import java.util.Locale

private val AD_BLOCK_HOST_FRAGMENTS = listOf(
    "doubleclick.net",
    "googlesyndication",
    "popads",
    "popcash",
    "propellerads",
    "adsterra",
    "exoclick",
    "juicyads",
    "trafficjunky",
    "hilltopads",
    "onclick",
    "mc.yandex",
    "histats",
    "bet365",
    "1xbet",
)

@Composable
private fun ServerMenuRow(label: String, selected: Boolean, onClick: () -> Unit) {
    val rowShape = RoundedCornerShape(12.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .then(
                if (selected) {
                    Modifier.background(Color.White.copy(alpha = 0.18f), rowShape)
                        .border(0.8.dp, Color.White.copy(alpha = 0.7f), rowShape)
                } else {
                    Modifier.background(Color.White.copy(alpha = 0.05f), rowShape)
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = Color.White,
        )
        if (selected) {
            Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(18.dp))
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun StreamPlayerScreen(
    request: StreamPlayerRequest,
    onSelectServer: (StreamingServer) -> Unit,
    onSelectAnimeServer: (AnimeStreamingServer) -> Unit,
    onAnimeLanguageChange: (String) -> Unit,
    onAnimeProviderFailure: (String) -> Unit,
    onEpisodeChange: (Int, Int) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val view = LocalView.current
    val window = activity?.window
    val servers by WatchStore.servers.collectAsStateWithLifecycle()
    val configuredAnimeServers by WatchStore.animeServers.collectAsStateWithLifecycle()
    val autoHideMode by WatchStore.playerAutoHideMode.collectAsStateWithLifecycle()
    val defaultOrientation by WatchStore.playerDefaultOrientation.collectAsStateWithLifecycle()
    val swipeGesturesEnabled by WatchStore.playerSwipeGestures.collectAsStateWithLifecycle()
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }
    val availableServers = remember(servers, request.mediaType) {
        servers.filter {
            if (request.mediaType == "movie") it.moviePattern.isNotBlank() else it.tvPattern.isNotBlank()
        }
    }
    val activeServer = request.server ?: availableServers.firstOrNull()
    val availableAnimeServers = remember(configuredAnimeServers) {
        configuredAnimeServers.filter { it.canPlay }.sortedBy { it.priority }
    }
    val activeAnimeServer = request.animeServer?.takeIf { it in availableAnimeServers }
        ?: availableAnimeServers.firstOrNull()
    val currentIsAnime by rememberUpdatedState(request.isAnime)
    val currentAnimeServer by rememberUpdatedState(activeAnimeServer)
    val currentFailureCallback by rememberUpdatedState(onAnimeProviderFailure)

    val trailerOrigin = remember(context) { "https://${context.packageName.lowercase(Locale.US)}" }

    val streamUrl = remember(request, activeServer, activeAnimeServer, trailerOrigin) {
        if (request.isTrailerOnly) {
            request.trailerKey?.let { key ->
                "https://www.youtube-nocookie.com/embed/$key?autoplay=1&playsinline=1&rel=0&modestbranding=1&enablejsapi=1&origin=${Uri.encode(trailerOrigin)}"
            }
        } else if (request.isAnime) {
            val absoluteEpisode = (request.animeEpisodeOffsets[request.season] ?: 0) + request.episode
            if (request.aniListId == null || activeAnimeServer == null) null else WatchStore.buildAnimeEmbedUrl(
                server = activeAnimeServer,
                aniListId = request.aniListId,
                episode = absoluteEpisode,
                language = request.animeLanguage,
            )
        } else {
            activeServer?.let { srv ->
                WatchStore.buildEmbedUrl(
                    server = srv,
                    mediaId = request.mediaId,
                    mediaType = request.mediaType,
                    season = request.season,
                    episode = request.episode,
                    imdbId = request.imdbId,
                )
            }
        }
    }
    val currentStreamUrl by rememberUpdatedState(streamUrl)
    val currentAllowedHost by rememberUpdatedState(Uri.parse(streamUrl.orEmpty()).host.orEmpty())
    var animeFrameLoading by remember(streamUrl) { mutableStateOf(request.isAnime && !streamUrl.isNullOrBlank()) }

    LaunchedEffect(streamUrl, animeFrameLoading) {
        if (animeFrameLoading) {
            delay(5_000L)
            animeFrameLoading = false
        }
    }

    var isLandscape by remember(defaultOrientation) {
        mutableStateOf(defaultOrientation == PlayerOrientationMode.LANDSCAPE)
    }
    var showOverlay by remember { mutableStateOf(true) }
    var showServerMenu by remember { mutableStateOf(false) }
    var interactionTick by remember { mutableIntStateOf(0) }
    var customFullscreenView by remember { mutableStateOf<View?>(null) }
    var gestureHudLabel by remember { mutableStateOf<String?>(null) }
    var gestureHudPercent by remember { mutableIntStateOf(0) }
    var gestureHudIsBrightness by remember { mutableStateOf(false) }
    var brightnessAdjusted by remember { mutableStateOf(false) }
    var currentBrightness by remember {
        mutableFloatStateOf(
            window?.attributes?.screenBrightness?.takeIf { it in 0f..1f } ?: 0.5f,
        )
    }

    LaunchedEffect(defaultOrientation) {
        if (defaultOrientation == PlayerOrientationMode.LANDSCAPE) {
            isLandscape = true
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    LaunchedEffect(showOverlay, showServerMenu, interactionTick, autoHideMode) {
        if (showOverlay && !showServerMenu && autoHideMode.timeoutMs > 0L) {
            delay(autoHideMode.timeoutMs)
            showOverlay = false
        }
    }

    LaunchedEffect(gestureHudLabel, gestureHudPercent) {
        if (gestureHudLabel != null) {
            delay(1100L)
            gestureHudLabel = null
        }
    }

    BackHandler {
        when {
            showServerMenu -> showServerMenu = false
            isLandscape -> {
                isLandscape = false
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
            else -> onClose()
        }
    }

    DisposableEffect(window, view) {
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            if (brightnessAdjusted) {
                window?.let { w ->
                    w.attributes = w.attributes.apply {
                        screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                    }
                }
            }
        }
    }

    LaunchedEffect(window, view, isLandscape, customFullscreenView, showOverlay) {
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        if (streamUrl.isNullOrBlank()) {
            MessageState(
                message = when {
                    request.isTrailerOnly -> "No trailer available for this title."
                    request.isAnime -> request.animeProviderError ?: "No active anime provider is enabled."
                    else -> "No active streaming server available."
                },
                actionLabel = "Close",
                onAction = onClose,
                modifier = Modifier.align(Alignment.Center),
            )
        } else {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        setBackgroundColor(AndroidColor.BLACK)
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            mediaPlaybackRequiresUserGesture = false
                            allowFileAccess = false
                            setSupportMultipleWindows(false)
                            javaScriptCanOpenWindowsAutomatically = false
                            loadWithOverviewMode = true
                            useWideViewPort = true
                            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            userAgentString =
                                "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                        }
                        webViewClient = object : WebViewClient() {
                            private fun signalFailure() {
                                animeFrameLoading = false
                                if (currentIsAnime) {
                                    currentAnimeServer?.let { server -> currentFailureCallback(server.id) }
                                }
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                if (currentIsAnime) {
                                    animeFrameLoading = false
                                    view?.evaluateJavascript("window.__oneflixMarkLoaded && window.__oneflixMarkLoaded()", null)
                                }
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                req: WebResourceRequest?,
                                error: WebResourceError?,
                            ) {
                                if (currentIsAnime && req != null &&
                                    (req.isForMainFrame || req.url.toString() == currentStreamUrl)
                                ) signalFailure()
                            }

                            override fun onReceivedHttpError(
                                view: WebView?,
                                req: WebResourceRequest?,
                                response: WebResourceResponse?,
                            ) {
                                if (currentIsAnime && req != null &&
                                    (req.isForMainFrame || req.url.toString() == currentStreamUrl) &&
                                    (response?.statusCode ?: 200) >= 400
                                ) {
                                    signalFailure()
                                }
                            }

                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                req: WebResourceRequest?,
                            ): Boolean {
                                val uri = req?.url ?: return true
                                val host = uri.host.orEmpty().lowercase(Locale.US)
                                if (uri.scheme != "http" && uri.scheme != "https") return true
                                if (AD_BLOCK_HOST_FRAGMENTS.any { host.contains(it) }) return true
                                // Block main-frame popup redirects away from the embed host
                                if (req.isForMainFrame && currentAllowedHost.isNotBlank() && !host.endsWith(currentAllowedHost)) {
                                    return true
                                }
                                return false
                            }
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                if (currentIsAnime && newProgress >= 80) {
                                    animeFrameLoading = false
                                    view?.evaluateJavascript("window.__oneflixMarkLoaded && window.__oneflixMarkLoaded()", null)
                                }
                            }

                            override fun onReceivedTitle(view: WebView?, title: String?) {
                                if (currentIsAnime) {
                                    when {
                                        title == "ONEFLIX_FRAME_LOADED" -> animeFrameLoading = false
                                        title?.startsWith("ONEFLIX_PROVIDER_ERROR:") == true -> {
                                            animeFrameLoading = false
                                            currentFailureCallback(title.substringAfter(':'))
                                        }
                                    }
                                }
                            }

                            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                                animeFrameLoading = false
                                customFullscreenView = view
                            }

                            override fun onHideCustomView() {
                                customFullscreenView = null
                            }
                        }
                    }
                },
                update = { webView ->
                    if (webView.tag != streamUrl) {
                        webView.tag = streamUrl
                        if (request.isTrailerOnly) {
                            val quotedUrl = org.json.JSONObject.quote(streamUrl)
                            val html = """
                                <!doctype html><html><head><meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1">
                                <style>html,body,iframe{margin:0;width:100%;height:100%;border:0;background:#000;overflow:hidden}</style></head>
                                <body><iframe id="player" referrerpolicy="strict-origin-when-cross-origin" allow="autoplay; encrypted-media; fullscreen; picture-in-picture" allowfullscreen></iframe>
                                <script>document.getElementById('player').src = $quotedUrl;</script></body></html>
                            """.trimIndent()
                            webView.loadDataWithBaseURL("$trailerOrigin/", html, "text/html", "UTF-8", null)
                        } else if (request.isAnime && activeAnimeServer?.embedding?.mode == "iframe") {
                            val quotedFrameUrl = org.json.JSONObject.quote(streamUrl)
                            val allow = activeAnimeServer.embedding.allowAttributes.joinToString("; ")
                            val providerOrigin = Uri.parse(streamUrl).let { "${it.scheme}://${it.host}" }
                            val providerId = org.json.JSONObject.quote(activeAnimeServer.id)
                            val html = """
                                <!doctype html><html><head><meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1">
                                <style>html,body,iframe{margin:0;width:100%;height:100%;border:0;background:#000;overflow:hidden}</style></head>
                                <body><iframe id="player" allow="$allow" allowfullscreen></iframe>
                                <script>
                                  const frame = document.getElementById('player');
                                  let frameLoaded = false;
                                  function markLoaded() {
                                    if (!frameLoaded) {
                                      frameLoaded = true;
                                      document.title = 'ONEFLIX_FRAME_LOADED';
                                    }
                                  }
                                  window.__oneflixMarkLoaded = markLoaded;
                                  const providerId = $providerId;
                                  frame.onload = markLoaded;
                                  frame.onerror = function() { document.title = 'ONEFLIX_PROVIDER_ERROR:' + providerId; };
                                  frame.src = $quotedFrameUrl;
                                  window.addEventListener('blur', markLoaded);
                                  setTimeout(function() { if (!frameLoaded) document.title = 'ONEFLIX_PROVIDER_ERROR:' + providerId; }, 25000);
                                  const providerOrigin = ${org.json.JSONObject.quote(providerOrigin)};
                                  window.addEventListener('message', function(event) {
                                    if (event.origin !== providerOrigin) return;
                                    const data = event.data;
                                    if (data === 'error' || (data && (data.type === 'error' || data.event === 'error'))) {
                                      document.title = 'ONEFLIX_PROVIDER_ERROR:' + providerId;
                                    } else {
                                      markLoaded();
                                    }
                                  });
                                </script></body></html>
                            """.trimIndent()
                            webView.loadDataWithBaseURL("https://appassets.androidplatform.net/", html, "text/html", "UTF-8", null)
                        } else {
                            webView.loadUrl(streamUrl)
                        }
                    }
                },
                onRelease = { webView ->
                    webView.stopLoading()
                    webView.destroy()
                },
                modifier = Modifier.fillMaxSize(),
            )

            if (request.isAnime && animeFrameLoading && request.animeProviderError == null && streamUrl != null) {
                Text(
                    text = "Loading anime provider…",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
            if (request.isAnime && request.animeProviderError != null && streamUrl != null) {
                Text(
                    text = request.animeProviderError,
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .background(Color.Black.copy(alpha = 0.82f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }

            customFullscreenView?.let { fsView ->
                AndroidView(
                    factory = { ctx ->
                        FrameLayout(ctx).apply {
                            (fsView.parent as? ViewGroup)?.removeView(fsView)
                            addView(
                                fsView,
                                FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                ),
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize().background(Color.Black),
                )
            }
        }

        // Edge vertical swipe zones for brightness (left) and media volume (right)
        if (swipeGesturesEnabled) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(vertical = 84.dp)
                    .width(48.dp)
                    .fillMaxSize()
                    .pointerInput(window) {
                        var accumPx = 0f
                        detectVerticalDragGestures(
                            onDragStart = { accumPx = 0f },
                            onVerticalDrag = { _, deltaY ->
                                accumPx -= deltaY
                                val step = accumPx / (size.height.coerceAtLeast(300).toFloat() * 0.7f)
                                if (kotlin.math.abs(step) >= 0.02f) {
                                    accumPx = 0f
                                    currentBrightness = (currentBrightness + step).coerceIn(0.05f, 1f)
                                    window?.let { w ->
                                        w.attributes = w.attributes.apply { screenBrightness = currentBrightness }
                                    }
                                    brightnessAdjusted = true
                                    gestureHudIsBrightness = true
                                    gestureHudPercent = (currentBrightness * 100f).toInt().coerceIn(5, 100)
                                    gestureHudLabel = "Brightness"
                                }
                            },
                        )
                    },
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(vertical = 84.dp)
                    .width(48.dp)
                    .fillMaxSize()
                    .pointerInput(audioManager) {
                        var accumPx = 0f
                        val maxVol = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
                        detectVerticalDragGestures(
                            onDragStart = { accumPx = 0f },
                            onVerticalDrag = { _, deltaY ->
                                accumPx -= deltaY
                                val threshold = (size.height.coerceAtLeast(300).toFloat() * 0.7f) / maxVol
                                if (kotlin.math.abs(accumPx) >= threshold) {
                                    val dir = if (accumPx > 0f) 1 else -1
                                    accumPx -= dir * threshold
                                    audioManager?.let { am ->
                                        val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
                                        val next = (cur + dir).coerceIn(0, maxVol)
                                        if (next != cur) {
                                            am.setStreamVolume(AudioManager.STREAM_MUSIC, next, 0)
                                        }
                                        gestureHudIsBrightness = false
                                        gestureHudPercent = ((next.toFloat() / maxVol) * 100f).toInt().coerceIn(0, 100)
                                        gestureHudLabel = "Volume"
                                    }
                                }
                            },
                        )
                    },
            )
        }

        AnimatedVisibility(
            visible = gestureHudLabel != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            val hudShape = RoundedCornerShape(16.dp)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .clip(hudShape)
                    .background(Color.Black.copy(alpha = 0.78f), hudShape)
                    .border(0.7.dp, Color.White.copy(alpha = 0.22f), hudShape)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Icon(
                    imageVector = when {
                        gestureHudIsBrightness -> Icons.Rounded.BrightnessHigh
                        gestureHudPercent == 0 -> Icons.Rounded.VolumeOff
                        else -> Icons.Rounded.VolumeUp
                    },
                    contentDescription = gestureHudLabel,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "${gestureHudLabel.orEmpty()} $gestureHudPercent%",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                )
            }
        }

        // Top floating glass controls
        AnimatedVisibility(
            visible = showOverlay,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth(),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .displayCutoutPadding()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(40.dp)
                            .lightweightLiquidGlass(CircleShape, Color.White.copy(alpha = 0.14f)),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White,
                        )
                    }

                    Spacer(Modifier.weight(1f))

                    if (!request.isTrailerOnly && request.mediaType == "tv") {
                        val maxEp = request.episodes.maxOfOrNull { it.episodeNumber } ?: 99
                        val previousEpisode = when {
                            request.episode > 1 -> request.season to request.episode - 1
                            request.isAnime && request.season > 1 -> {
                                val previousSeason = request.season - 1
                                val offset = request.animeEpisodeOffsets[request.season] ?: 0
                                val previousOffset = request.animeEpisodeOffsets[previousSeason]
                                previousOffset?.let { previousSeason to (offset - it) }
                            }
                            else -> null
                        }
                        val nextEpisode = when {
                            request.episode < maxEp -> request.season to request.episode + 1
                            request.isAnime && request.animeEpisodeOffsets.containsKey(request.season + 1) -> (request.season + 1) to 1
                            else -> null
                        }
                        if (previousEpisode != null) {
                            IconButton(
                                onClick = {
                                    interactionTick++
                                    onEpisodeChange(previousEpisode.first, previousEpisode.second)
                                },
                                modifier = Modifier
                                    .size(38.dp)
                                    .lightweightLiquidGlass(CircleShape, Color.White.copy(alpha = 0.14f)),
                            ) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous Episode", tint = Color.White)
                            }
                        }
                        if (nextEpisode != null) {
                            IconButton(
                                onClick = {
                                    interactionTick++
                                    onEpisodeChange(nextEpisode.first, nextEpisode.second)
                                },
                                modifier = Modifier
                                    .size(38.dp)
                                    .lightweightLiquidGlass(CircleShape, Color.White.copy(alpha = 0.14f)),
                            ) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "Next Episode", tint = Color.White)
                            }
                        }
                    }

                    if (!request.isTrailerOnly && (if (request.isAnime) availableAnimeServers.isNotEmpty() else availableServers.isNotEmpty())) {
                        val serverBtnShape = RoundedCornerShape(12.dp)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(serverBtnShape)
                                .lightweightLiquidGlass(serverBtnShape, Color.White.copy(alpha = 0.14f))
                                .border(0.7.dp, Color.White.copy(alpha = 0.22f), serverBtnShape)
                                .clickable {
                                    interactionTick++
                                    showServerMenu = !showServerMenu
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Dns,
                                contentDescription = "Servers",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (request.isAnime) activeAnimeServer?.label ?: "Server" else activeServer?.label ?: "Server",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.75f),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            interactionTick++
                            isLandscape = !isLandscape
                            activity?.requestedOrientation = if (isLandscape) {
                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                            }
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .lightweightLiquidGlass(CircleShape, Color.White.copy(alpha = 0.14f)),
                    ) {
                        Icon(
                            imageVector = if (isLandscape) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                            contentDescription = "Rotate",
                            tint = Color.White,
                        )
                    }
                }

                if (request.isAnime && activeAnimeServer != null && activeAnimeServer.supportedLanguages.size > 1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        activeAnimeServer.supportedLanguages.forEach { language ->
                            val selected = request.animeLanguage == language
                            val shape = RoundedCornerShape(50)
                            Text(
                                text = language.uppercase(Locale.US),
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier
                                    .clip(shape)
                                    .background(if (selected) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f), shape)
                                    .clickable {
                                        interactionTick++
                                        onAnimeLanguageChange(language)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                // Compact handle to tuck top bar away early
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { showOverlay = false }
                        .pointerInput(Unit) {
                            var drag = 0f
                            detectVerticalDragGestures(
                                onDragStart = { drag = 0f },
                                onVerticalDrag = { _, delta -> drag += delta },
                                onDragEnd = { if (drag < -16f) showOverlay = false },
                            )
                        }
                        .padding(horizontal = 24.dp, vertical = 2.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(38.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.45f)),
                    )
                }
            }
        }

        // All-servers glass selector popup
        AnimatedVisibility(
            visible = showServerMenu && !request.isTrailerOnly &&
                (if (request.isAnime) availableAnimeServers.isNotEmpty() else availableServers.isNotEmpty()),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            val menuShape = RoundedCornerShape(18.dp)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { showServerMenu = false }
                    .statusBarsPadding()
                    .padding(top = 64.dp, end = 16.dp, start = 16.dp, bottom = 24.dp),
                contentAlignment = Alignment.TopEnd,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(min = 210.dp, max = 280.dp)
                        .heightIn(max = 360.dp)
                        .clip(menuShape)
                        .background(Color(0xFF121216).copy(alpha = 0.94f), menuShape)
                        .border(0.8.dp, Color.White.copy(alpha = 0.18f), menuShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        )
                        .padding(vertical = 8.dp),
                ) {
                    Text(
                        text = "Select Server",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (request.isAnime) {
                            items(availableAnimeServers, key = { it.id }) { srv ->
                                ServerMenuRow(
                                    label = srv.label,
                                    selected = activeAnimeServer?.id == srv.id,
                                    onClick = {
                                        onSelectAnimeServer(srv)
                                        showServerMenu = false
                                        showOverlay = false
                                    },
                                )
                            }
                        } else {
                            items(availableServers, key = { it.name }) { srv ->
                                ServerMenuRow(
                                    label = srv.label,
                                    selected = activeServer?.name == srv.name,
                                    onClick = {
                                        onSelectServer(srv)
                                        showServerMenu = false
                                        showOverlay = false
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Subtle top-center pull/tap handle when controls are hidden
        AnimatedVisibility(
            visible = !showOverlay && !showServerMenu,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .displayCutoutPadding(),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        interactionTick++
                        showOverlay = true
                    }
                    .pointerInput(Unit) {
                        var drag = 0f
                        detectVerticalDragGestures(
                            onDragStart = { drag = 0f },
                            onVerticalDrag = { _, delta -> drag += delta },
                            onDragEnd = {
                                if (drag > 16f) {
                                    interactionTick++
                                    showOverlay = true
                                }
                            },
                        )
                    }
                    .padding(horizontal = 24.dp, vertical = 10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                        .border(0.6.dp, Color.White.copy(alpha = 0.55f), CircleShape),
                )
            }
        }
    }
}
