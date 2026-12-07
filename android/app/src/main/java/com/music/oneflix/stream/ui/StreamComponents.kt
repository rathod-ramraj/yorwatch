package com.music.ONEFLIX.stream.ui

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.ONEFLIX.data.settings.AppSettings
import com.music.ONEFLIX.stream.data.CategoryCardData
import com.music.ONEFLIX.stream.data.ContinueWatchingEntry
import com.music.ONEFLIX.stream.data.Genre
import com.music.ONEFLIX.stream.data.MediaItem
import com.music.ONEFLIX.stream.data.PosterCardSize
import com.music.ONEFLIX.stream.data.StreamCatalog
import com.music.ONEFLIX.stream.data.StudioItem
import com.music.ONEFLIX.stream.data.TmdbClient
import com.music.ONEFLIX.stream.data.WatchStore
import com.music.ONEFLIX.ui.components.PAGE_GUTTER
import com.music.ONEFLIX.ui.components.ShelfRow
import com.music.ONEFLIX.ui.components.ShimmerBox
import com.music.ONEFLIX.ui.components.lightweightLiquidGlass
import com.music.ONEFLIX.ui.components.liquidGlassRim
import com.music.ONEFLIX.ui.components.thumbnailBorder
import com.music.ONEFLIX.ui.haptics.Haptic
import com.music.ONEFLIX.ui.haptics.rememberHaptics
import com.music.ONEFLIX.ui.theme.rememberArtworkPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.random.Random

@Composable
fun GlassHeroCarousel(
    items: List<MediaItem>,
    onPlayClick: (MediaItem) -> Unit,
    onInfoClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
    fullScreenHeight: Dp = 680.dp,
    bottomSafePadding: Dp = 0.dp,
) {
    if (items.isEmpty()) return
    val heroSlideCount by WatchStore.heroSlideCount.collectAsStateWithLifecycle()
    val display = remember(items, heroSlideCount) { items.take(heroSlideCount.coerceIn(1, 8)) }
    val initialIndex = remember(display.size) { if (display.size > 1) Random.nextInt(display.size) else 0 }
    val pagerState = rememberPagerState(initialPage = initialIndex) { display.size }
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val pageBg = MaterialTheme.colorScheme.background

    LaunchedEffect(display.size) {
        if (pagerState.currentPage >= display.size && display.isNotEmpty()) {
            pagerState.scrollToPage(0)
        }
    }

    val heroFullScreen by WatchStore.heroFullScreen.collectAsStateWithLifecycle()
    val heroAutoSlide by WatchStore.heroAutoSlide.collectAsStateWithLifecycle()
    val heroSlideSeconds by WatchStore.heroSlideSeconds.collectAsStateWithLifecycle()
    val heroShowLogos by WatchStore.heroShowLogos.collectAsStateWithLifecycle()
    val heroShowOverview by WatchStore.heroShowOverview.collectAsStateWithLifecycle()
    val showRatingBadges by WatchStore.showRatingBadges.collectAsStateWithLifecycle()

    val heroHeight = if (heroFullScreen) maxOf(520.dp, fullScreenHeight) else 440.dp
    val overlayBottomPadding = if (heroFullScreen) bottomSafePadding + 12.dp else 14.dp

    LaunchedEffect(display, pagerState.currentPage, pagerState.isScrollInProgress, heroAutoSlide, heroSlideSeconds) {
        if (heroAutoSlide && display.size > 1) {
            delay(heroSlideSeconds.coerceAtLeast(3) * 1000L)
            pagerState.animateScrollToPage((pagerState.currentPage + 1) % display.size)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heroHeight),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val current = display[page]
            val backdropUrl = TmdbClient.backdropUrl(current.backdropPath ?: current.posterPath)
            val logoUrl = remember(current.logoPath) {
                current.logoPath?.takeIf { it.isNotBlank() }?.let { TmdbClient.imageUrl(it, "w500") }
            }
            var logoLoadFailed by remember(logoUrl) { mutableStateOf(false) }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable {
                        haptics.play(Haptic.Tap)
                        onInfoClick(current)
                    },
            ) {
                AsyncImage(
                    model = backdropUrl,
                    contentDescription = current.displayTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )

                // Seamless fade into the page background & legibility scrim
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Black.copy(alpha = if (heroFullScreen) 0.30f else 0.25f),
                                    0.45f to Color.Black.copy(alpha = if (heroFullScreen) 0.28f else 0.35f),
                                    0.80f to pageBg.copy(alpha = 0.88f),
                                    1.0f to pageBg,
                                ),
                            ),
                        ),
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(
                            start = PAGE_GUTTER,
                            end = PAGE_GUTTER,
                            top = 14.dp,
                            bottom = overlayBottomPadding,
                        ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val upcomingReleaseDate = current.upcomingReleaseDateText()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        GlassBadge(
                            text = if (current.resolvedMediaType == "tv") "SERIES" else "MOVIE",
                            accent = true,
                        )
                        if (upcomingReleaseDate != null) {
                            GlassBadge(text = "Releases $upcomingReleaseDate")
                        } else if (current.displayYear.isNotBlank()) {
                            GlassBadge(text = current.displayYear)
                        }
                        if (showRatingBadges && current.voteAverage > 0.0) {
                            CircularRatingRing(rating = current.voteAverage, size = 34.dp)
                        }
                    }

                    if (heroShowLogos && !logoUrl.isNullOrBlank() && !logoLoadFailed) {
                        AsyncImage(
                            model = logoUrl,
                            contentDescription = current.displayTitle,
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.CenterStart,
                            onError = { logoLoadFailed = true },
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(64.dp),
                        )
                    } else {
                        Text(
                            text = current.displayTitle,
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (heroShowOverview && current.overview.isNotBlank()) {
                        Text(
                            text = current.overview,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    val isUnreleased = current.isUnreleased()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(top = 4.dp),
                    ) {
                        val pillShape = RoundedCornerShape(percent = 50)
                        if (!isUnreleased) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .clip(pillShape)
                                    .background(Color.White, pillShape)
                                    .liquidGlassRim(pillShape)
                                    .clickable {
                                        haptics.play(Haptic.Select)
                                        onPlayClick(current)
                                    }
                                    .padding(horizontal = 20.dp, vertical = 10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Play",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.Black,
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .lightweightLiquidGlass(
                                    shape = pillShape,
                                    fallbackColor = Color.White.copy(alpha = 0.16f),
                                )
                                .clickable {
                                    haptics.play(Haptic.Tap)
                                    onInfoClick(current)
                                }
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(17.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Details",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                            )
                        }
                    }
                }
            }
        }

        if (display.size > 1) {
            // Dot indicators pinned over the bottom-right corner across swipes
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = PAGE_GUTTER, bottom = overlayBottomPadding + 17.dp),
            ) {
                display.forEachIndexed { idx, _ ->
                    val active = idx == pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (active) 18.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) Color.White else Color.White.copy(alpha = 0.4f),
                            )
                            .clickable {
                                scope.launch { pagerState.animateScrollToPage(idx) }
                            },
                    )
                }
            }
        }
    }
}

@Composable
fun HomeFeaturedCarousel(
    items: List<MediaItem>,
    onPlayClick: (MediaItem) -> Unit,
    onInfoClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
    fullScreenHeight: Dp = 760.dp,
) {
    if (items.isEmpty()) return
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val slideCount by WatchStore.heroSlideCount.collectAsStateWithLifecycle()
    val display = remember(items, slideCount) { items.take(slideCount.coerceIn(1, 8)) }
    val centeredZeroPage = remember(display.size) {
        val middlePage = Int.MAX_VALUE / 2
        middlePage - (middlePage % display.size)
    }
    val initialRandomOffset = remember(display.size) {
        if (display.size > 1) Random.nextInt(display.size) else 0
    }
    val pagerState = rememberPagerState(initialPage = centeredZeroPage + initialRandomOffset) { Int.MAX_VALUE }
    val currentDisplayIndex = pagerState.currentPage % display.size
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val heroAutoSlide by WatchStore.heroAutoSlide.collectAsStateWithLifecycle()
    val heroSlideSeconds by WatchStore.heroSlideSeconds.collectAsStateWithLifecycle()
    val heroFullScreen by WatchStore.heroFullScreen.collectAsStateWithLifecycle()
    val heroShowLogos by WatchStore.heroShowLogos.collectAsStateWithLifecycle()
    val cardShape = RoundedCornerShape(22.dp)
    val featuredItem = display[currentDisplayIndex]
    val featuredArtworkUrl = remember(featuredItem.posterPath, featuredItem.backdropPath) {
        TmdbClient.imageUrl(featuredItem.posterPath ?: featuredItem.backdropPath, "w780")
    }
    val ambientPalette = rememberArtworkPalette(imageUrl = featuredArtworkUrl, dark = true)
    val ambientAccent by animateColorAsState(
        targetValue = ambientPalette.accent,
        animationSpec = tween(durationMillis = 650),
        label = "heroAmbientAccent",
    )
    val ambientWash by animateColorAsState(
        targetValue = ambientPalette.wash,
        animationSpec = tween(durationMillis = 650),
        label = "heroAmbientWash",
    )
    val ambientBackground by animateColorAsState(
        targetValue = ambientPalette.background,
        animationSpec = tween(durationMillis = 650),
        label = "heroAmbientBackground",
    )

    LaunchedEffect(display.size) {
        val logicalIndex = pagerState.currentPage % display.size
        val centeredPage = centeredZeroPage + logicalIndex
        if (pagerState.currentPage != centeredPage) {
            pagerState.scrollToPage(centeredPage)
        }
    }
    LaunchedEffect(display, heroAutoSlide, heroSlideSeconds) {
        if (heroAutoSlide && display.size > 1) {
            while (true) {
                snapshotFlow { pagerState.isScrollInProgress }.first { !it }
                delay(heroSlideSeconds.coerceAtLeast(3) * 1000L)
                if (!pagerState.isScrollInProgress) {
                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                }
            }
        }
    }

    BoxWithConstraints(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds(),
    ) {
        val availableWidth = (maxWidth - PAGE_GUTTER * 2).coerceAtLeast(220.dp)
        val cardWidth = minOf(availableWidth, 430.dp)
        val desiredHeight = if (heroFullScreen) {
            maxOf(cardWidth * 1.54f, fullScreenHeight * 0.78f)
        } else {
            maxOf(cardWidth * 1.44f, fullScreenHeight * 0.68f)
        }
        val maxHeroHeight = if (heroFullScreen) 680.dp else 600.dp
        val cardHeight = desiredHeight.coerceIn(480.dp, maxOf(480.dp, maxHeroHeight))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(cardHeight),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .width(cardWidth * 0.88f)
                    .height(cardHeight * 0.62f)
                    .blur(64.dp, BlurredEdgeTreatment.Unbounded)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                ambientAccent.copy(alpha = 0.24f),
                                ambientWash.copy(alpha = 0.20f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .width(cardWidth * 0.96f)
                    .height(cardHeight * 0.46f)
                    .blur(72.dp, BlurredEdgeTreatment.Unbounded)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                ambientWash.copy(alpha = 0.30f),
                                ambientBackground.copy(alpha = 0.20f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(cardWidth)
                    .height(cardHeight)
                    .clip(cardShape)
                    .thumbnailBorder(cardShape),
            ) {
                HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                    val current = display[page % display.size]
                    val mediaType = current.resolvedMediaType
                    val backdropUrl = TmdbClient.imageUrl(current.posterPath ?: current.backdropPath, "w780")
                    val artworkPalette = rememberArtworkPalette(imageUrl = backdropUrl, dark = true)
                    val edgeTint = lerp(artworkPalette.wash, artworkPalette.elevated, 0.50f)
                    val softHighlight = lerp(edgeTint, artworkPalette.accent, 0.12f)
                    val deepTint = lerp(artworkPalette.background, artworkPalette.wash, 0.65f)
                    val blurSupported = !reduceDynamicBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    val logoUrl = remember(current.logoPath) {
                        current.logoPath?.takeIf { it.isNotBlank() }?.let { TmdbClient.imageUrl(it, "original") }
                    }
                    var logoLoadFailed by remember(logoUrl) { mutableStateOf(false) }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(deepTint)
                            .clickable {
                                haptics.play(Haptic.Tap)
                                onInfoClick(current)
                            },
                    ) {
                        if (blurSupported) {
                            AsyncImage(
                                model = backdropUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.BottomCenter,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .blur(24.dp, BlurredEdgeTreatment.Rectangle),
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
                                            0.64f to softHighlight.copy(alpha = if (blurSupported) 0.28f else 0.45f),
                                            0.78f to edgeTint.copy(alpha = if (blurSupported) 0.56f else 0.78f),
                                            1.0f to deepTint.copy(alpha = if (blurSupported) 0.74f else 0.90f),
                                        ),
                                    ),
                                ),
                        )
                        Column(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                            ) {
                                AsyncImage(
                                    model = backdropUrl,
                                    contentDescription = current.displayTitle,
                                    contentScale = ContentScale.Crop,
                                    alignment = remember { BiasAlignment(0f, -0.78f) },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                        .drawWithContent {
                                            drawContent()
                                            drawRect(
                                                Brush.verticalGradient(
                                                    0.0f to Color.Black,
                                                    0.82f to Color.Black,
                                                    1.0f to Color.Transparent,
                                                ),
                                                blendMode = BlendMode.DstIn,
                                            )
                                        },
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                // A. Release date pill
                                val upcomingReleaseDate = current.upcomingReleaseDateText()
                                if (upcomingReleaseDate != null) {
                                    val pillShape = RoundedCornerShape(percent = 50)
                                    Text(
                                        text = "Releases $upcomingReleaseDate",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .clip(pillShape)
                                            .background(Color.White.copy(alpha = 0.16f), pillShape)
                                            .border(0.7.dp, Color.White.copy(alpha = 0.24f), pillShape)
                                            .padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }

                                // B. Original movie / show logo (dedicated vertical space, aspect preserved)
                                Box(
                                    contentAlignment = Alignment.CenterStart,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 46.dp),
                                ) {
                                    if (heroShowLogos && !logoUrl.isNullOrBlank() && !logoLoadFailed) {
                                        AsyncImage(
                                            model = logoUrl,
                                            contentDescription = current.displayTitle,
                                            contentScale = ContentScale.Fit,
                                            alignment = Alignment.CenterStart,
                                            onError = { logoLoadFailed = true },
                                            modifier = Modifier
                                                .widthIn(max = 260.dp)
                                                .fillMaxWidth(0.75f)
                                                .heightIn(min = 32.dp, max = 54.dp),
                                        )
                                    } else {
                                        Text(
                                            text = current.displayTitle,
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                // C. Genre information
                                val genres = current.genreIds
                                    .mapNotNull { StreamCatalog.genreNameFor(it) }
                                    .distinct()
                                    .take(3)
                                Text(
                                    text = genres.takeIf { it.isNotEmpty() }?.joinToString("  ·  ")
                                        ?: when {
                                            current.isAnime -> "Anime"
                                            mediaType == "tv" -> "TV Series"
                                            else -> "Movie"
                                        },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.90f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )

                                // D. Action buttons (Play + Info)
                                val isUnreleased = current.isUnreleased()
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                ) {
                                    if (!isUnreleased) {
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(46.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color.White)
                                                .clickable {
                                                    haptics.play(Haptic.Select)
                                                    onPlayClick(current)
                                                },
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = null,
                                                tint = Color.Black,
                                                modifier = Modifier.size(22.dp),
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "Play",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = Color.Black,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp)
                                            .lightweightLiquidGlass(
                                                shape = RoundedCornerShape(10.dp),
                                                fallbackColor = Color.White.copy(alpha = 0.18f),
                                            )
                                            .clickable {
                                                haptics.play(Haptic.Tap)
                                                onInfoClick(current)
                                            },
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Info,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = "Info",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (display.size > 1) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(14.dp),
                    ) {
                        display.forEachIndexed { index, _ ->
                            val active = index == currentDisplayIndex
                            Box(
                                modifier = Modifier
                                    .height(6.dp)
                                    .width(if (active) 18.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(if (active) Color.White else Color.White.copy(alpha = 0.45f))
                                    .clickable {
                                        val forwardDistance = (index - currentDisplayIndex + display.size) % display.size
                                        val pageDelta = if (forwardDistance > display.size / 2) {
                                            forwardDistance - display.size
                                        } else {
                                            forwardDistance
                                        }
                                        scope.launch {
                                            pagerState.animateScrollToPage(pagerState.currentPage + pageDelta)
                                        }
                                    },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GlassBadge(
    text: String,
    accent: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                color = if (accent) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.52f),
                shape = shape,
            )
            .border(0.5.dp, Color.White.copy(alpha = 0.18f), shape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun RatingPill(rating: Double, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(8.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(shape)
            .background(Color.Black.copy(alpha = 0.56f), shape)
            .border(0.5.dp, Color.White.copy(alpha = 0.18f), shape)
            .padding(horizontal = 6.dp, vertical = 3.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Star,
            contentDescription = null,
            tint = Color(0xFFFFD60A),
            modifier = Modifier.size(12.dp),
        )
        Spacer(Modifier.width(3.dp))
        Text(
            text = String.format(Locale.US, "%.1f", rating),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
fun CircularRatingRing(
    rating: Double,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier,
) {
    val pct = (rating / 10.0).coerceIn(0.0, 1.0).toFloat()
    val animated by animateFloatAsState(targetValue = pct, label = "ratingRing")
    val ringColor = when {
        rating >= 7.0 -> Color(0xFF22C55E)
        rating >= 5.0 -> Color(0xFFEAB308)
        else -> Color(0xFFEF4444)
    }
    val strokeWidth = if (size <= 34.dp) 2.4.dp else 3.dp
    val fontSize = when {
        size <= 34.dp -> 10.sp
        size <= 42.dp -> 11.sp
        else -> 13.sp
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.70f)),
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(2.5.dp)) {
            val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = ringColor.copy(alpha = 0.22f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke,
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * animated,
                useCenter = false,
                style = stroke,
            )
        }
        Text(
            text = if (rating > 0.0) String.format(Locale.US, "%.1f", rating) else "NR",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = fontSize),
            color = Color.White,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun StreamSectionHeader(
    title: String,
    subtitle: String? = null,
    onSeeAll: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = PAGE_GUTTER, vertical = 8.dp),
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(18.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f)),
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (onSeeAll != null) {
            val shape = CircleShape
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .lightweightLiquidGlass(
                        shape = shape,
                        fallbackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                    .clickable(onClick = onSeeAll)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text(
                    text = "See all",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
fun MediaPosterShelf(
    title: String,
    items: List<MediaItem>,
    onItemClick: (MediaItem) -> Unit,
    onSeeAll: (() -> Unit)? = null,
) {
    if (items.isEmpty()) return
    val posterSize by WatchStore.posterCardSize.collectAsStateWithLifecycle()
    Column(modifier = Modifier.padding(top = 6.dp, bottom = 10.dp)) {
        StreamSectionHeader(title = title, onSeeAll = onSeeAll)
        ShelfRow(
            contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(items, key = { "${it.resolvedMediaType}_${it.id}" }) { item ->
                PosterCard(
                    item = item,
                    onClick = { onItemClick(item) },
                    modifier = Modifier.width(posterSize.widthDp.dp),
                )
            }
        }
    }
}

@Composable
fun PosterCard(
    item: MediaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    rank: Int? = null,
) {
    val haptics = rememberHaptics()
    val showRatingBadges by WatchStore.showRatingBadges.collectAsStateWithLifecycle()
    val showPosterCaptions by WatchStore.showPosterCaptions.collectAsStateWithLifecycle()
    val posterCornerStyle by WatchStore.posterCornerStyle.collectAsStateWithLifecycle()
    val shape = RoundedCornerShape(posterCornerStyle.radiusDp.dp)
    Column(
        modifier = modifier
            .clickable {
                haptics.play(Haptic.Tap)
                onClick()
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(shape)
                .thumbnailBorder(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            AsyncImage(
                model = TmdbClient.imageUrl(item.posterPath ?: item.backdropPath, "w500"),
                contentDescription = item.displayTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (showRatingBadges && item.voteAverage > 0.0) {
                CircularRatingRing(
                    rating = item.voteAverage,
                    size = 32.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                )
            }
            if (rank != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.78f))
                        .border(0.6.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "#$rank",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }
        if (showPosterCaptions) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = item.displayTitle,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.displayYear.isNotBlank()) {
                Text(
                    text = "${if (item.resolvedMediaType == "tv") "TV" else "Movie"} • ${item.displayYear}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun Top10PosterShelf(
    title: String,
    items: List<MediaItem>,
    onItemClick: (MediaItem) -> Unit,
) {
    val top10 = remember(items) { items.take(10) }
    if (top10.isEmpty()) return
    val posterSize by WatchStore.posterCardSize.collectAsStateWithLifecycle()
    Column(modifier = Modifier.padding(top = 6.dp, bottom = 10.dp)) {
        StreamSectionHeader(title = title)
        ShelfRow(
            contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(top10, key = { idx, it -> "${idx}_${it.resolvedMediaType}_${it.id}" }) { idx, item ->
                PosterCard(
                    item = item,
                    rank = idx + 1,
                    onClick = { onItemClick(item) },
                    modifier = Modifier.width(posterSize.top10WidthDp.dp),
                )
            }
        }
    }
}

@Composable
fun ContinueWatchingShelf(
    items: List<ContinueWatchingEntry>,
    onPlayClick: (ContinueWatchingEntry) -> Unit,
    onDetailClick: (ContinueWatchingEntry) -> Unit,
    onRemoveClick: (ContinueWatchingEntry) -> Unit,
) {
    if (items.isEmpty()) return
    Column(modifier = Modifier.padding(top = 6.dp, bottom = 10.dp)) {
        StreamSectionHeader(title = "Continue Watching")
        ShelfRow(
            contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(items, key = { "cw_${it.mediaType}_${it.id}" }) { entry ->
                val shape = RoundedCornerShape(16.dp)
                Box(
                    modifier = Modifier
                        .width(240.dp)
                        .aspectRatio(16f / 9f)
                        .clip(shape)
                        .thumbnailBorder(shape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { onPlayClick(entry) },
                ) {
                    AsyncImage(
                        model = TmdbClient.backdropUrl(entry.backdropPath ?: entry.posterPath, "w780"),
                        contentDescription = entry.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.85f),
                                    ),
                                ),
                            ),
                    )
                    // Remove button
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.6f))
                            .clickable { onRemoveClick(entry) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    // Center glass play button
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Resume",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    // Title + Episode pill
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onDetailClick(entry) },
                        ) {
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (entry.mediaType == "tv" && entry.season != null && entry.episode != null) {
                                GlassBadge(
                                    text = String.format(Locale.US, "S%02d E%02d", entry.season, entry.episode),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StudioShelfRow(
    title: String,
    studios: List<StudioItem>,
    onStudioClick: (StudioItem) -> Unit,
) {
    Column(modifier = Modifier.padding(top = 6.dp, bottom = 10.dp)) {
        StreamSectionHeader(title = title)
        ShelfRow(
            contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(studios, key = { "studio_${it.mediaType}_${it.id}" }) { studio ->
                val shape = RoundedCornerShape(14.dp)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .width(126.dp)
                        .height(72.dp)
                        .lightweightLiquidGlass(
                            shape = shape,
                            fallbackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                        .clickable { onStudioClick(studio) }
                        .padding(14.dp),
                ) {
                    AsyncImage(
                        model = TmdbClient.imageUrl(studio.logoPath, "w185"),
                        contentDescription = studio.name,
                        contentScale = ContentScale.Fit,
                        colorFilter = if (studio.preserveColor) {
                            null
                        } else {
                            ColorFilter.tint(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f))
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Composable
fun GenreFilterBar(
    genres: List<Genre>,
    selectedGenreId: Int?,
    onSelect: (Int?) -> Unit,
) {
    val pillShape = RoundedCornerShape(percent = 50)
    LazyRow(
        contentPadding = PaddingValues(horizontal = PAGE_GUTTER, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "genre_all") {
            val selected = selectedGenreId == null
            Box(
                modifier = Modifier
                    .clip(pillShape)
                    .then(
                        if (selected) {
                            Modifier.background(MaterialTheme.colorScheme.primary, pillShape).liquidGlassRim(pillShape)
                        } else {
                            Modifier.lightweightLiquidGlass(
                                shape = pillShape,
                                fallbackColor = MaterialTheme.colorScheme.surfaceVariant,
                            )
                        },
                    )
                    .clickable { onSelect(null) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    text = "All",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        items(genres, key = { "genre_${it.id}" }) { genre ->
            val selected = selectedGenreId == genre.id
            Box(
                modifier = Modifier
                    .clip(pillShape)
                    .then(
                        if (selected) {
                            Modifier.background(MaterialTheme.colorScheme.primary, pillShape).liquidGlassRim(pillShape)
                        } else {
                            Modifier.lightweightLiquidGlass(
                                shape = pillShape,
                                fallbackColor = MaterialTheme.colorScheme.surfaceVariant,
                            )
                        },
                    )
                    .clickable { onSelect(genre.id) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    text = genre.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
fun CategoryShelfRow(
    title: String,
    categories: List<CategoryCardData>,
    onCategoryClick: (CategoryCardData) -> Unit,
) {
    Column(modifier = Modifier.padding(top = 6.dp, bottom = 12.dp)) {
        StreamSectionHeader(title = title)
        ShelfRow(
            contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(categories, key = { "cat_${it.id}" }) { cat ->
                val shape = RoundedCornerShape(16.dp)
                Box(
                    modifier = Modifier
                        .width(210.dp)
                        .aspectRatio(16f / 10f)
                        .clip(shape)
                        .thumbnailBorder(shape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { onCategoryClick(cat) },
                ) {
                    AsyncImage(
                        model = TmdbClient.backdropUrl(cat.backdropPath, "w780"),
                        contentDescription = cat.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.25f),
                                        Color.Black.copy(alpha = 0.85f),
                                    ),
                                ),
                            ),
                    )
                    if (!cat.badge.isNullOrBlank()) {
                        GlassBadge(
                            text = cat.badge,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp),
                        )
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(12.dp),
                    ) {
                        if (!cat.logoPath.isNullOrBlank()) {
                            AsyncImage(
                                model = TmdbClient.imageUrl(cat.logoPath, "w185"),
                                contentDescription = cat.name,
                                contentScale = ContentScale.Fit,
                                colorFilter = if (cat.preserveColor) null else ColorFilter.tint(Color.White),
                                modifier = Modifier
                                    .height(26.dp)
                                    .width(100.dp),
                            )
                            Spacer(Modifier.height(4.dp))
                        } else {
                            Text(
                                text = cat.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (cat.subtitle.isNotBlank()) {
                            Text(
                                text = cat.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.75f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MediaGridChunkedRows(
    items: List<MediaItem>,
    onItemClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val cols = if (maxWidth >= 600.dp) 4 else 3
        val rows = remember(items, cols) { items.chunked(cols) }
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(horizontal = PAGE_GUTTER),
        ) {
            rows.forEach { rowItems ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    rowItems.forEach { item ->
                        PosterCard(
                            item = item,
                            onClick = { onItemClick(item) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(cols - rowItems.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun StreamHomeSkeleton() {
    Column(
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(400.dp),
            shape = RoundedCornerShape(0.dp),
        )
        repeat(3) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ShimmerBox(
                    modifier = Modifier
                        .padding(horizontal = PAGE_GUTTER)
                        .width(150.dp)
                        .height(18.dp),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = PAGE_GUTTER),
                ) {
                    repeat(3) {
                        ShimmerBox(
                            modifier = Modifier
                                .width(122.dp)
                                .aspectRatio(2f / 3f),
                            shape = RoundedCornerShape(14.dp),
                        )
                    }
                }
            }
        }
    }
}
