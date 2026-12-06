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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.ONEFLIX.data.settings.AppSettings
import com.music.ONEFLIX.stream.data.PlayerOrientationMode
import com.music.ONEFLIX.stream.data.AnimeStreamingServer
import com.music.ONEFLIX.stream.data.StreamingServer
import com.music.ONEFLIX.stream.data.TmdbClient
import com.music.ONEFLIX.stream.data.WatchStore
import com.music.ONEFLIX.ui.components.MessageState
import com.music.ONEFLIX.ui.components.lightweightLiquidGlass
import com.music.ONEFLIX.ui.components.liquidGlassRim
import com.music.ONEFLIX.ui.components.thumbnailBorder
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import java.text.NumberFormat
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
                    Modifier.background(MaterialTheme.colorScheme.primary, rowShape)
                        .liquidGlassRim(rowShape)
                } else {
                    Modifier.lightweightLiquidGlass(
                        shape = rowShape,
                        fallbackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        )
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Selected",
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalHazeApi::class)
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
    val availableAnimeLanguages = remember(availableAnimeServers) {
        listOf("sub", "dub").filter { language ->
            availableAnimeServers.any { language in it.supportedLanguages }
        }
    }
    val activeAnimeServer = request.animeServer?.takeIf { it in availableAnimeServers }
        ?: availableAnimeServers.firstOrNull()
    val effectiveAnimeLanguage = activeAnimeServer?.let { srv ->
        request.animeLanguage.takeIf { it in srv.supportedLanguages }
            ?: srv.supportedLanguages.firstOrNull { it == "sub" }
            ?: srv.supportedLanguages.firstOrNull()
    } ?: request.animeLanguage
    val currentIsAnime by rememberUpdatedState(request.isAnime)
    val currentIsTrailer by rememberUpdatedState(request.isTrailerOnly)
    val currentAnimeServer by rememberUpdatedState(activeAnimeServer)
    val activeProviderLabel = if (request.isAnime) activeAnimeServer?.label else activeServer?.label
    val currentServerLabel by rememberUpdatedState(activeProviderLabel)
    val currentFailureCallback by rememberUpdatedState(onAnimeProviderFailure)

    val trailerOrigin = remember(context) { "https://${context.packageName.lowercase(Locale.US)}" }

    val streamUrl = remember(
        request.isTrailerOnly,
        request.trailerKey,
        request.isAnime,
        request.aniListId,
        request.mediaId,
        request.mediaType,
        request.season,
        request.episode,
        request.imdbId,
        effectiveAnimeLanguage,
        request.animeEpisodeOffsets,
        activeServer,
        activeAnimeServer,
        trailerOrigin,
    ) {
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
                language = effectiveAnimeLanguage,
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
    var providerLoading by remember(streamUrl) { mutableStateOf(!request.isTrailerOnly && !streamUrl.isNullOrBlank()) }
    var providerError by remember(streamUrl) { mutableStateOf<String?>(null) }
    val hasServerMenu = !request.isTrailerOnly &&
        (if (request.isAnime) availableAnimeServers.isNotEmpty() else availableServers.isNotEmpty())
    val activeError = request.animeProviderError ?: providerError

    LaunchedEffect(streamUrl, providerLoading) {
        if (providerLoading) {
            delay(5_000L)
            providerLoading = false
        }
    }

    var isLandscape by remember(defaultOrientation) {
        mutableStateOf(defaultOrientation == PlayerOrientationMode.LANDSCAPE)
    }
    var showServerMenu by remember { mutableStateOf(false) }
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

    LaunchedEffect(window, view, isLandscape, customFullscreenView) {
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
    }

    val playerHazeState = remember { HazeState() }
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (!reduceDynamicBlur) Modifier.hazeSource(playerHazeState) else Modifier),
        ) {
        if (streamUrl.isNullOrBlank()) {
            if (request.isAnime && request.aniListId == null && request.animeProviderError == null && availableAnimeServers.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .background(Color.Black.copy(alpha = 0.76f), RoundedCornerShape(14.dp))
                        .border(0.6.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Loading ${activeProviderLabel ?: "anime"}…",
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            } else {
                MessageState(
                    message = when {
                        request.isTrailerOnly -> "No trailer available for this title."
                        request.isAnime -> request.animeProviderError ?: "Unable to load this anime right now."
                        else -> "No active streaming server available."
                    },
                    actionLabel = "Close",
                    onAction = onClose,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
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
                                providerLoading = false
                                if (currentIsAnime) {
                                    currentAnimeServer?.let { server -> currentFailureCallback(server.id) }
                                } else if (!currentIsTrailer) {
                                    providerError = "Failed to load ${currentServerLabel ?: "server"}. Try another server."
                                }
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                if (!currentIsTrailer) {
                                    providerLoading = false
                                }
                                if (currentIsAnime) {
                                    view?.evaluateJavascript("window.__oneflixMarkLoaded && window.__oneflixMarkLoaded()", null)
                                }
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                req: WebResourceRequest?,
                                error: WebResourceError?,
                            ) {
                                if (!currentIsTrailer && req != null &&
                                    (req.isForMainFrame || req.url.toString() == currentStreamUrl)
                                ) signalFailure()
                            }

                            override fun onReceivedHttpError(
                                view: WebView?,
                                req: WebResourceRequest?,
                                response: WebResourceResponse?,
                            ) {
                                if (!currentIsTrailer && req != null &&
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
                                if (!currentIsTrailer && newProgress >= 80) {
                                    providerLoading = false
                                    if (currentIsAnime) {
                                        view?.evaluateJavascript("window.__oneflixMarkLoaded && window.__oneflixMarkLoaded()", null)
                                    }
                                }
                            }

                            override fun onReceivedTitle(view: WebView?, title: String?) {
                                if (currentIsAnime) {
                                    when {
                                        title == "ONEFLIX_FRAME_LOADED" -> providerLoading = false
                                        title?.startsWith("ONEFLIX_PROVIDER_ERROR:") == true -> {
                                            providerLoading = false
                                            currentFailureCallback(title.substringAfter(':'))
                                        }
                                    }
                                }
                            }

                            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                                providerLoading = false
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

            if (!request.isTrailerOnly && providerLoading && activeError == null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .background(Color.Black.copy(alpha = 0.76f), RoundedCornerShape(14.dp))
                        .border(0.6.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Loading ${activeProviderLabel ?: "server"}…",
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            if (activeError != null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp)
                        .background(Color.Black.copy(alpha = 0.84f), RoundedCornerShape(14.dp))
                        .border(0.7.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = activeError,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (hasServerMenu) {
                        val actionShape = RoundedCornerShape(percent = 50)
                        Text(
                            text = "Switch Server",
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(actionShape)
                                .background(MaterialTheme.colorScheme.primary, actionShape)
                                .clickable { showServerMenu = true }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                        )
                    }
                }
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

        // Fixed plain back arrow (top-left)
        IconButton(
            onClick = onClose,
            modifier = Modifier
                .align(Alignment.TopStart)
                .displayCutoutPadding()
                .statusBarsPadding()
                .padding(start = 10.dp, top = 48.dp)
                .size(40.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                tint = Color.White,
            )
        }

        // Compact vertical server tab anchored to the physical right edge
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                contentAlignment = AbsoluteAlignment.CenterRight,
                modifier = Modifier.fillMaxSize(),
            ) {
                AnimatedVisibility(
                    visible = hasServerMenu && !showServerMenu,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    val tabShape = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .lightweightLiquidGlass(
                                shape = tabShape,
                                fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                            )
                            .clickable { showServerMenu = true },
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(30.dp)
                                .clip(RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
                                .background(MaterialTheme.colorScheme.primary),
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(start = 6.dp, end = 5.dp, top = 13.dp, bottom = 13.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(20.dp)
                                    .lightweightLiquidGlass(
                                        shape = CircleShape,
                                        fallbackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    ),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronLeft,
                                    contentDescription = "Open Servers",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            val tabLabel = when {
                                request.isAnime -> "ANIME"
                                request.mediaType == "tv" -> "TV SHOW"
                                else -> "MOVIE"
                            }
                            Text(
                                text = tabLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    letterSpacing = 1.4.sp,
                                ),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .layout { measurable, constraints ->
                                        val placeable = measurable.measure(
                                            constraints.copy(
                                                minWidth = 0,
                                                maxWidth = Constraints.Infinity,
                                                minHeight = 0,
                                                maxHeight = Constraints.Infinity,
                                            ),
                                        )
                                        layout(placeable.height, placeable.width) {
                                            placeable.place(
                                                x = (placeable.height - placeable.width) / 2,
                                                y = (placeable.width - placeable.height) / 2,
                                            )
                                        }
                                    }
                                    .graphicsLayer { rotationZ = -90f },
                            )
                        }
                    }
                }
            }
        }

        // Transparent blurred Server Details overlay matching reference layout
        AnimatedVisibility(
            visible = showServerMenu && hasServerMenu,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            var serverDropdownExpanded by remember(showServerMenu) { mutableStateOf(false) }

            Box(
                contentAlignment = Alignment.TopEnd,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (!reduceDynamicBlur) {
                            Modifier.hazeEffect(state = playerHazeState) {
                                backgroundColor = Color.Black.copy(alpha = 0.62f)
                                tints = emptyList()
                                blurRadius = 26.dp
                                noiseFactor = 0f
                                inputScale = HazeInputScale.Fixed(0.33f)
                            }
                        } else {
                            Modifier.background(Color.Black.copy(alpha = 0.74f))
                        },
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { showServerMenu = false }
                    .displayCutoutPadding()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 14.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .widthIn(max = 360.dp)
                        .fillMaxWidth(),
                ) {
                    val closeShape = RoundedCornerShape(10.dp)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .lightweightLiquidGlass(
                                shape = closeShape,
                                fallbackColor = Color.White.copy(alpha = 0.08f),
                            )
                            .border(0.8.dp, Color.White.copy(alpha = 0.16f), closeShape)
                            .clickable { showServerMenu = false },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = Color.White.copy(alpha = 0.90f),
                            modifier = Modifier.size(16.dp),
                        )
                    }

                    // Wide rounded Server selector row directly below Close button
                    Column(
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                            ),
                    ) {
                        val selectorShape = RoundedCornerShape(12.dp)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .lightweightLiquidGlass(
                                    shape = selectorShape,
                                    fallbackColor = Color.White.copy(alpha = 0.07f),
                                )
                                .border(0.8.dp, Color.White.copy(alpha = 0.16f), selectorShape)
                                .clickable { serverDropdownExpanded = !serverDropdownExpanded }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = "SERVER",
                                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.sp),
                                color = Color.White.copy(alpha = 0.58f),
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = buildString {
                                        append(activeProviderLabel ?: "Server")
                                        if (request.isAnime) {
                                            append(" • ")
                                            append(effectiveAnimeLanguage.uppercase(Locale.US))
                                        }
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Icon(
                                    imageVector = if (serverDropdownExpanded) {
                                        Icons.Rounded.KeyboardArrowUp
                                    } else {
                                        Icons.Rounded.KeyboardArrowDown
                                    },
                                    contentDescription = if (serverDropdownExpanded) "Collapse servers" else "Expand servers",
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        if (request.isAnime && availableAnimeLanguages.size > 1) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "AUDIO",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                                    color = Color.White.copy(alpha = 0.58f),
                                )
                                availableAnimeLanguages.forEach { language ->
                                    val selected = effectiveAnimeLanguage.equals(language, ignoreCase = true)
                                    val languageShape = CircleShape
                                    Text(
                                        text = language.replaceFirstChar { it.uppercase(Locale.US) },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else Color.White,
                                        modifier = Modifier
                                            .clip(languageShape)
                                            .then(
                                                if (selected) {
                                                    Modifier.background(MaterialTheme.colorScheme.primary, languageShape)
                                                        .liquidGlassRim(languageShape)
                                                } else {
                                                    Modifier.lightweightLiquidGlass(
                                                        shape = languageShape,
                                                        fallbackColor = Color.White.copy(alpha = 0.08f),
                                                    )
                                                },
                                            )
                                            .clickable {
                                                providerError = null
                                                val compatibleServer = activeAnimeServer
                                                    ?.takeIf { language in it.supportedLanguages }
                                                    ?: availableAnimeServers.firstOrNull { language in it.supportedLanguages }
                                                if (compatibleServer != null && compatibleServer.id != activeAnimeServer?.id) {
                                                    onSelectAnimeServer(compatibleServer)
                                                }
                                                if (compatibleServer != null) onAnimeLanguageChange(language)
                                            }
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = serverDropdownExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (request.isAnime) {
                                    availableAnimeServers.forEach { srv ->
                                        ServerMenuRow(
                                            label = srv.label,
                                            selected = activeAnimeServer?.id == srv.id,
                                            onClick = {
                                                providerError = null
                                                onSelectAnimeServer(srv)
                                                serverDropdownExpanded = false
                                                showServerMenu = false
                                            },
                                        )
                                    }
                                } else {
                                    availableServers.forEach { srv ->
                                        ServerMenuRow(
                                            label = srv.label,
                                            selected = activeServer?.name == srv.name,
                                            onClick = {
                                                providerError = null
                                                onSelectServer(srv)
                                                serverDropdownExpanded = false
                                                showServerMenu = false
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val bannerShape = RoundedCornerShape(14.dp)
                    val bannerUrl = TmdbClient.backdropUrl(request.backdropPath ?: request.posterPath)
                    Box(
                        modifier = Modifier
                            .widthIn(max = 300.dp)
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(bannerShape)
                            .thumbnailBorder(bannerShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                            ),
                    ) {
                        if (bannerUrl != null) {
                            AsyncImage(
                                model = bannerUrl,
                                contentDescription = request.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colorStops = arrayOf(
                                            0.0f to Color.Transparent,
                                            0.48f to Color.Transparent,
                                            1.0f to Color.Black.copy(alpha = 0.90f),
                                        ),
                                    ),
                                ),
                        )
                        request.viewCount?.takeIf { it > 0 }?.let { views ->
                            val viewPillShape = CircleShape
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .clip(viewPillShape)
                                    .background(Color.Black.copy(alpha = 0.65f), viewPillShape)
                                    .border(0.6.dp, Color.White.copy(alpha = 0.16f), viewPillShape)
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Visibility,
                                    contentDescription = null,
                                    tint = Color(0xFFE50914),
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = NumberFormat.getIntegerInstance(Locale.US).format(views),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                )
                            }
                        }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            if (request.mediaType == "tv") {
                                Text(
                                    text = "Season ${request.season} • Episode ${request.episode}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.80f),
                                )
                            }
                            Text(
                                text = request.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Three rounded metadata badges + OVERVIEW below banner
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                            ),
                    ) {
                        val releaseYear = request.releaseDate?.takeIf { it.length >= 4 }?.take(4)
                        val runtimeText = request.runtime?.takeIf { it > 0 }?.let { "${it}m" }
                        val hasRating = request.voteAverage > 0.0
                        if (releaseYear != null || runtimeText != null || hasRating) {
                            val pillShape = CircleShape
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (releaseYear != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .lightweightLiquidGlass(
                                                shape = pillShape,
                                                fallbackColor = Color.White.copy(alpha = 0.08f),
                                            )
                                            .border(0.8.dp, Color.White.copy(alpha = 0.16f), pillShape)
                                            .padding(horizontal = 12.dp, vertical = 7.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Schedule,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.72f),
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = releaseYear,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                        )
                                    }
                                }
                                if (runtimeText != null) {
                                    Text(
                                        text = runtimeText,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        modifier = Modifier
                                            .lightweightLiquidGlass(
                                                shape = pillShape,
                                                fallbackColor = Color.White.copy(alpha = 0.08f),
                                            )
                                            .border(0.8.dp, Color.White.copy(alpha = 0.16f), pillShape)
                                            .padding(horizontal = 12.dp, vertical = 7.dp),
                                    )
                                }
                                if (hasRating) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier
                                            .clip(pillShape)
                                            .background(Color(0xFFFFD60A).copy(alpha = 0.12f), pillShape)
                                            .border(0.8.dp, Color(0xFFFFD60A).copy(alpha = 0.55f), pillShape)
                                            .padding(horizontal = 12.dp, vertical = 7.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = Color(0xFFFFD60A),
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%.1f", request.voteAverage),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFFFFD60A),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
