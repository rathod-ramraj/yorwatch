package com.music.ONEFLIX.stream.ui

import android.os.Build
import androidx.compose.animation.core.EaseInOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.ONEFLIX.data.model.UiState
import com.music.ONEFLIX.data.settings.AppSettings
import com.music.ONEFLIX.stream.data.CollectionDestination
import com.music.ONEFLIX.stream.data.EpisodeItem
import com.music.ONEFLIX.stream.data.MediaItem
import com.music.ONEFLIX.stream.data.MyListEntry
import com.music.ONEFLIX.stream.data.PersonDetails
import com.music.ONEFLIX.stream.data.StreamingServer
import com.music.ONEFLIX.stream.data.TmdbClient
import com.music.ONEFLIX.stream.data.WatchProviderCountry
import com.music.ONEFLIX.stream.data.WatchStore
import com.music.ONEFLIX.stream.data.formatUpcomingReleaseDate
import com.music.ONEFLIX.stream.data.isMediaUnreleased
import com.music.ONEFLIX.ui.components.MessageState
import com.music.ONEFLIX.ui.components.PAGE_GUTTER
import com.music.ONEFLIX.ui.components.PillSegmentedControl
import com.music.ONEFLIX.ui.components.ShelfRow
import com.music.ONEFLIX.ui.components.ShimmerBox
import com.music.ONEFLIX.ui.components.lightweightLiquidGlass
import com.music.ONEFLIX.ui.components.liquidGlassRim
import com.music.ONEFLIX.ui.components.thumbnailBorder
import com.music.ONEFLIX.ui.haptics.Haptic
import com.music.ONEFLIX.ui.haptics.rememberHaptics
import com.music.ONEFLIX.ui.player.MeshGradientBackground
import com.music.ONEFLIX.ui.player.MeshPalette
import com.music.ONEFLIX.ui.theme.rememberArtworkPalette
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StreamDetailScreen(
    entry: DetailStackEntry,
    listState: LazyListState,
    onSelectSeason: (Int) -> Unit,
    onPlay: (MediaDetailData, Int, Int, StreamingServer?, List<EpisodeItem>) -> Unit,
    onPlayTrailer: (MediaDetailData) -> Unit,
    onOpenGenre: (Int, String, String) -> Unit,
    onOpenStudioOrNetwork: (Int, String) -> Unit,
    onOpenPerson: (Int) -> Unit,
    onOpenMedia: (MediaItem) -> Unit,
    onRetry: () -> Unit,
    contentPadding: PaddingValues,
) {
    val haptics = rememberHaptics()
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val detailMeshBackdrop by WatchStore.detailMeshBackdrop.collectAsStateWithLifecycle()
    val watchlist by WatchStore.watchlist.collectAsStateWithLifecycle()
    val favorites by WatchStore.favorites.collectAsStateWithLifecycle()
    val continueWatching by WatchStore.continueWatching.collectAsStateWithLifecycle()
    val preferredServerName by WatchStore.preferredServerName.collectAsStateWithLifecycle()
    val servers by WatchStore.servers.collectAsStateWithLifecycle()
    val preferredAnimeServerId by WatchStore.preferredAnimeServerId.collectAsStateWithLifecycle()
    val animeServers by WatchStore.animeServers.collectAsStateWithLifecycle()

    val availableServers = remember(servers, entry.mediaType) {
        servers.filter {
            if (entry.mediaType == "movie") it.moviePattern.isNotBlank() else it.tvPattern.isNotBlank()
        }
    }
    val availableAnimeServers = remember(animeServers) {
        animeServers.filter { it.canPlay }.sortedBy { it.priority }
    }
    var activeServer by remember(availableServers, preferredServerName) {
        mutableStateOf(
            availableServers.firstOrNull { it.name == preferredServerName }
                ?: availableServers.firstOrNull { it.label == "Main 1" }
                ?: availableServers.firstOrNull(),
        )
    }
    var activeAnimeServer by remember(availableAnimeServers, preferredAnimeServerId) {
        mutableStateOf(
            availableAnimeServers.firstOrNull { it.id == preferredAnimeServerId }
                ?: availableAnimeServers.firstOrNull(),
        )
    }

    val backdropImageUrl = remember(entry.state, entry.initialBackdropPath, entry.initialPosterPath) {
        val data = (entry.state as? UiState.Success)?.data
        TmdbClient.backdropUrl(data?.backdropPath ?: entry.initialBackdropPath ?: data?.posterPath ?: entry.initialPosterPath, "w780")
    }
    val palette = rememberArtworkPalette(imageUrl = backdropImageUrl)
    val meshPalette = remember(palette) {
        MeshPalette(listOf(palette.background, palette.wash, palette.elevated, palette.accent.copy(alpha = 0.45f)))
    }

    val savedCw = remember(continueWatching, entry.mediaId, entry.mediaType) {
        continueWatching.firstOrNull { it.id == entry.mediaId && it.mediaType == entry.mediaType }
    }
    var selectedEpisode by remember(savedCw?.episode, entry.selectedSeason) {
        mutableIntStateOf(
            if (savedCw != null && savedCw.season == entry.selectedSeason) savedCw.episode ?: 1 else 1,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        if (detailMeshBackdrop) {
            // Dynamic glassmorphic mesh wash matching ONEFLIX DetailScreen
            MeshGradientBackground(
                palette = meshPalette,
                trackKey = entry.mediaId,
                animated = false,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.62f)),
            )
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = 0.dp, bottom = contentPadding.calculateBottomPadding()),
            modifier = Modifier.fillMaxSize(),
        ) {
            // Hero Header
            item(key = "detail_hero") {
                val detailData = (entry.state as? UiState.Success)?.data
                val title = detailData?.title ?: entry.initialTitle
                val posterUrl = TmdbClient.imageUrl(detailData?.posterPath ?: entry.initialPosterPath, "w500")
                val logoUrl = TmdbClient.imageUrl(detailData?.logoPath, "w500")
                val bottomFadeBrush = remember {
                    val start = 0.56f
                    val stops = 8
                    Brush.verticalGradient(
                        colorStops = Array(stops + 1) { i ->
                            val t = i / stops.toFloat()
                            val pos = if (i == 0) 0f else start + (1f - start) * t
                            val alpha = if (i == 0) 1f else 1f - EaseInOut.transform(t)
                            pos to Color.Black.copy(alpha = alpha)
                        },
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(410.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                            .drawWithContent {
                                drawContent()
                                drawRect(brush = bottomFadeBrush, blendMode = BlendMode.DstIn)
                            },
                    ) {
                        val heroModel = backdropImageUrl ?: posterUrl
                        AsyncImage(
                            model = heroModel,
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (!reduceDynamicBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                    .drawWithContent {
                                        drawContent()
                                        drawRect(
                                            brush = Brush.verticalGradient(
                                                colorStops = arrayOf(
                                                    0.0f to Color.Transparent,
                                                    0.48f to Color.Transparent,
                                                    0.74f to Color.Black.copy(alpha = 0.65f),
                                                    1.0f to Color.Black,
                                                ),
                                            ),
                                            blendMode = BlendMode.DstIn,
                                        )
                                    },
                            ) {
                                AsyncImage(
                                    model = heroModel,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .blur(18.dp),
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colorStops = arrayOf(
                                            0.0f to Color.Black.copy(alpha = 0.28f),
                                            0.50f to Color.Black.copy(alpha = 0.42f),
                                            0.82f to Color.Black.copy(alpha = 0.72f),
                                            1.0f to Color.Black.copy(alpha = 0.84f),
                                        ),
                                    ),
                                ),
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = PAGE_GUTTER, vertical = 14.dp),
                    ) {
                        val posterShape = RoundedCornerShape(14.dp)
                        Box(
                            modifier = Modifier
                                .width(106.dp)
                                .aspectRatio(2f / 3f)
                                .clip(posterShape)
                                .thumbnailBorder(posterShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                        ) {
                            AsyncImage(
                                model = posterUrl,
                                contentDescription = title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                GlassBadge(
                                    text = if (entry.mediaType == "tv") "TV SERIES" else "MOVIE",
                                    accent = true,
                                )
                                if (!detailData?.status.isNullOrBlank()) {
                                    GlassBadge(text = detailData!!.status)
                                }
                            }
                            if (!logoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = logoUrl,
                                    contentDescription = title,
                                    contentScale = ContentScale.Fit,
                                    alignment = Alignment.CenterStart,
                                    modifier = Modifier
                                        .fillMaxWidth(0.85f)
                                        .height(54.dp),
                                )
                            } else {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (detailData != null) {
                                val upcomingReleaseDate = formatUpcomingReleaseDate(detailData.releaseDate)
                                val metaParts = buildList {
                                    if (upcomingReleaseDate != null) {
                                        add("Releases $upcomingReleaseDate")
                                    } else {
                                        detailData.releaseDate?.takeIf { it.isNotBlank() }?.let { add(it.take(4)) }
                                    }
                                    detailData.runtime?.takeIf { it > 0 }?.let { mins ->
                                        val h = mins / 60
                                        val m = mins % 60
                                        add(if (h > 0) "${h}h ${m}m" else "${m}m")
                                    }
                                    detailData.tvDetails?.let { tv ->
                                        add("${tv.numberOfSeasons}S • ${tv.numberOfEpisodes}E")
                                    }
                                }
                                if (metaParts.isNotEmpty()) {
                                    Text(
                                        text = metaParts.joinToString(" • "),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.8f),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            when (val state = entry.state) {
                UiState.Loading -> item {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.padding(PAGE_GUTTER),
                    ) {
                        ShimmerBox(Modifier.fillMaxWidth().height(52.dp), RoundedCornerShape(14.dp))
                        ShimmerBox(Modifier.fillMaxWidth().height(90.dp), RoundedCornerShape(14.dp))
                        ShimmerBox(Modifier.fillMaxWidth().height(120.dp), RoundedCornerShape(14.dp))
                    }
                }
                is UiState.Error -> item {
                    MessageState(state.message, actionLabel = "Retry", onAction = onRetry)
                }
                is UiState.Success -> {
                    val data = state.data
                    val isUnreleased = isMediaUnreleased(data.releaseDate, data.status)
                    val inWatchlist = watchlist.any { it.id == data.mediaId && it.mediaType == data.mediaType }
                    val inFavorites = favorites.any { it.id == data.mediaId && it.mediaType == data.mediaType }
                    val listEntry = MyListEntry(
                        id = data.mediaId,
                        mediaType = data.mediaType,
                        title = data.title,
                        posterPath = data.posterPath,
                        backdropPath = data.backdropPath,
                        voteAverage = data.voteAverage,
                        releaseDate = data.releaseDate,
                        isAnime = data.isAnime,
                        aniListId = data.aniListId,
                    )

                    if (!data.tagline.isNullOrBlank()) {
                        item(key = "detail_tagline") {
                            Text(
                                text = "“${data.tagline}”",
                                style = MaterialTheme.typography.bodyMedium,
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = PAGE_GUTTER, vertical = 4.dp),
                            )
                        }
                    }

                    // Rating & Action Pills
                    item(key = "detail_actions") {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(horizontal = PAGE_GUTTER, vertical = 10.dp),
                        ) {
                            BoxWithConstraints {
                                val pillShape = RoundedCornerShape(percent = 50)
                                val compactActions = !isUnreleased && maxWidth < 460.dp

                                val playResumePill: @Composable (Modifier) -> Unit = { pillModifier ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = pillModifier
                                            .clip(pillShape)
                                            .background(MaterialTheme.colorScheme.primary, pillShape)
                                            .liquidGlassRim(pillShape)
                                            .clickable {
                                                haptics.play(Haptic.Select)
                                                onPlay(data, entry.selectedSeason, selectedEpisode, if (data.isAnime) null else activeServer, entry.episodes)
                                            }
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (savedCw != null) {
                                                if (data.mediaType == "tv" && savedCw.season != null && savedCw.episode != null) {
                                                    "Resume S${savedCw.season}E${savedCw.episode}"
                                                } else {
                                                    "Resume"
                                                }
                                            } else {
                                                "Play"
                                            },
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                val trailerPill: @Composable (Modifier) -> Unit = { pillModifier ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = pillModifier
                                            .lightweightLiquidGlass(
                                                shape = pillShape,
                                                fallbackColor = MaterialTheme.colorScheme.surfaceVariant,
                                            )
                                            .clickable {
                                                haptics.play(Haptic.Tap)
                                                onPlayTrailer(data)
                                            }
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Movie,
                                            contentDescription = "Trailer",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "Trailer",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }

                                val watchlistButton: @Composable () -> Unit = {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .lightweightLiquidGlass(
                                                shape = CircleShape,
                                                fallbackColor = MaterialTheme.colorScheme.surfaceVariant,
                                            )
                                            .clickable {
                                                haptics.play(Haptic.Select)
                                                WatchStore.toggleWatchlist(listEntry)
                                            },
                                    ) {
                                        Icon(
                                            imageVector = if (inWatchlist) Icons.Rounded.Check else Icons.Rounded.Add,
                                            contentDescription = "My List",
                                            tint = if (inWatchlist) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }

                                val favoriteButton: @Composable () -> Unit = {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .lightweightLiquidGlass(
                                                shape = CircleShape,
                                                fallbackColor = MaterialTheme.colorScheme.surfaceVariant,
                                            )
                                            .clickable {
                                                haptics.play(Haptic.Select)
                                                WatchStore.toggleFavorite(listEntry)
                                            },
                                    ) {
                                        Icon(
                                            imageVector = if (inFavorites) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = "Favorite",
                                            tint = if (inFavorites) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }

                                if (compactActions) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            if (data.voteAverage > 0.0) {
                                                CircularRatingRing(rating = data.voteAverage, size = 46.dp)
                                            }
                                            playResumePill(Modifier.weight(1f))
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            trailerPill(Modifier.weight(1f))
                                            watchlistButton()
                                            favoriteButton()
                                        }
                                    }
                                } else {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        if (data.voteAverage > 0.0) {
                                            CircularRatingRing(rating = data.voteAverage, size = 46.dp)
                                        }
                                        if (!isUnreleased) {
                                            playResumePill(Modifier.weight(1f))
                                        }
                                        trailerPill(if (isUnreleased) Modifier.weight(1f) else Modifier)
                                        watchlistButton()
                                        favoriteButton()
                                    }
                                }
                            }

                            // Genres
                            if (data.genres.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    data.genres.forEach { genre ->
                                        val chipShape = CircleShape
                                        Box(
                                            modifier = Modifier
                                                .lightweightLiquidGlass(
                                                    shape = chipShape,
                                                    fallbackColor = MaterialTheme.colorScheme.surfaceVariant,
                                                )
                                                .clickable { onOpenGenre(genre.id, genre.name, data.mediaType) }
                                                .padding(horizontal = 12.dp, vertical = 6.dp),
                                        ) {
                                            Text(
                                                text = genre.name,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Streaming Server Picker (Movies & TV separate from Anime providers)
                    if (data.isAnime && availableAnimeServers.isNotEmpty()) {
                        item(key = "detail_anime_servers") {
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                StreamSectionHeader(title = "Anime Provider")
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items(availableAnimeServers, key = { it.id }) { srv ->
                                        val selected = activeAnimeServer?.id == srv.id
                                        val pillShape = CircleShape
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
                                                .clickable {
                                                    activeAnimeServer = srv
                                                    WatchStore.setPreferredAnimeServer(srv.id)
                                                }
                                                .padding(horizontal = 14.dp, vertical = 8.dp),
                                        ) {
                                            Text(
                                                text = srv.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else if (!data.isAnime && availableServers.isNotEmpty()) {
                        item(key = "detail_servers") {
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                StreamSectionHeader(title = "Streaming Server")
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items(availableServers, key = { it.name }) { srv ->
                                        val selected = activeServer?.name == srv.name
                                        val pillShape = CircleShape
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
                                                .clickable {
                                                    activeServer = srv
                                                    WatchStore.setPreferredServer(srv.name)
                                                }
                                                .padding(horizontal = 14.dp, vertical = 8.dp),
                                        ) {
                                            Text(
                                                text = srv.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // TV Seasons & Episode Cards
                    val validSeasons = data.tvDetails?.seasons?.filter { it.seasonNumber > 0 }.orEmpty()
                    if (data.mediaType == "tv" && validSeasons.isNotEmpty()) {
                        item(key = "detail_seasons") {
                            Column(modifier = Modifier.padding(top = 8.dp)) {
                                StreamSectionHeader(
                                    title = "Episodes",
                                    subtitle = "${entry.episodes.size} Episodes",
                                )
                                if (validSeasons.size > 1) {
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = PAGE_GUTTER, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        items(validSeasons, key = { "season_${it.seasonNumber}" }) { season ->
                                            val selected = entry.selectedSeason == season.seasonNumber
                                            val pillShape = CircleShape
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
                                                    .clickable {
                                                        selectedEpisode = 1
                                                        onSelectSeason(season.seasonNumber)
                                                    }
                                                    .padding(horizontal = 14.dp, vertical = 7.dp),
                                            ) {
                                                Text(
                                                    text = season.name.ifBlank { "Season ${season.seasonNumber}" },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (entry.loadingEpisodes) {
                            item(key = "ep_loading") {
                                ShimmerBox(
                                    modifier = Modifier
                                        .padding(horizontal = PAGE_GUTTER, vertical = 8.dp)
                                        .fillMaxWidth()
                                        .height(110.dp),
                                    shape = RoundedCornerShape(14.dp),
                                )
                            }
                        } else {
                            items(entry.episodes, key = { "ep_${entry.selectedSeason}_${it.episodeNumber}" }) { ep ->
                                val epUnreleased = isUnreleased || isMediaUnreleased(ep.airDate)
                                EpisodeGlassRow(
                                    episode = ep,
                                    fallbackBackdrop = data.backdropPath,
                                    selected = selectedEpisode == ep.episodeNumber,
                                    playable = !epUnreleased,
                                    onClick = {
                                        selectedEpisode = ep.episodeNumber
                                        onPlay(data, entry.selectedSeason, ep.episodeNumber, if (data.isAnime) null else activeServer, entry.episodes)
                                    },
                                )
                            }
                        }
                    }

                    // Watch Providers
                    data.watchProviders?.let { providers ->
                        val allProviders = (providers.flatrate + providers.free + providers.rent + providers.buy)
                            .distinctBy { it.providerId }
                        if (allProviders.isNotEmpty()) {
                            item(key = "detail_providers") {
                                WatchProvidersRow(providers = providers)
                            }
                        }
                    }

                    // Overview
                    if (data.overview.isNotBlank()) {
                        item(key = "detail_overview") {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = PAGE_GUTTER, vertical = 10.dp),
                            ) {
                                StreamSectionHeader(
                                    title = "Overview",
                                    modifier = Modifier.padding(horizontal = 0.dp),
                                )
                                Text(
                                    text = data.overview,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }

                    // Production Companies / Networks
                    val companies = data.movieDetails?.productionCompanies.orEmpty()
                    val networks = data.tvDetails?.networks.orEmpty()
                    if (companies.isNotEmpty() || networks.isNotEmpty()) {
                        item(key = "detail_prod") {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = PAGE_GUTTER, vertical = 8.dp),
                            ) {
                                Text(
                                    text = if (networks.isNotEmpty()) "Networks" else "Production",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    companies.take(5).forEach { co ->
                                        val chipShape = RoundedCornerShape(12.dp)
                                        Box(
                                            modifier = Modifier
                                                .lightweightLiquidGlass(chipShape, MaterialTheme.colorScheme.surfaceVariant)
                                                .clickable { onOpenStudioOrNetwork(co.id, co.name) }
                                                .padding(horizontal = 12.dp, vertical = 7.dp),
                                        ) {
                                            Text(co.name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                    networks.forEach { net ->
                                        val chipShape = RoundedCornerShape(12.dp)
                                        Box(
                                            modifier = Modifier
                                                .lightweightLiquidGlass(chipShape, MaterialTheme.colorScheme.surfaceVariant)
                                                .clickable { onOpenStudioOrNetwork(net.id, net.name) }
                                                .padding(horizontal = 12.dp, vertical = 7.dp),
                                        ) {
                                            Text(net.name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Cast Row
                    val cast = (data.movieDetails?.credits?.cast ?: data.tvDetails?.credits?.cast).orEmpty().take(15)
                    if (cast.isNotEmpty()) {
                        item(key = "detail_cast") {
                            Column(modifier = Modifier.padding(top = 6.dp, bottom = 10.dp)) {
                                StreamSectionHeader(title = "Cast")
                                ShelfRow(
                                    contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    items(cast, key = { "cast_${it.id}" }) { member ->
                                        val cardShape = RoundedCornerShape(12.dp)
                                        Column(
                                            horizontalAlignment = Alignment.Start,
                                            modifier = Modifier
                                                .width(92.dp)
                                                .clickable { onOpenPerson(member.id) },
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(2f / 3f)
                                                    .clip(cardShape)
                                                    .thumbnailBorder(cardShape)
                                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                            ) {
                                                if (!member.profilePath.isNullOrBlank()) {
                                                    AsyncImage(
                                                        model = TmdbClient.imageUrl(member.profilePath, "w185"),
                                                        contentDescription = member.name,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize(),
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Person,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = member.name,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onBackground,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (member.character.isNotBlank()) {
                                                Text(
                                                    text = member.character,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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

                    // More Like This
                    if (data.recommendations.isNotEmpty()) {
                        item(key = "detail_more") {
                            MediaPosterShelf(
                                title = "More Like This",
                                items = data.recommendations,
                                onItemClick = onOpenMedia,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EpisodeGlassRow(
    episode: EpisodeItem,
    fallbackBackdrop: String?,
    selected: Boolean,
    playable: Boolean = true,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    val stillUrl = TmdbClient.backdropUrl(episode.stillPath ?: fallbackBackdrop, "w500")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PAGE_GUTTER, vertical = 5.dp)
            .lightweightLiquidGlass(
                shape = shape,
                fallbackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            )
            .then(
                if (selected) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, shape) else Modifier,
            )
            .then(if (playable) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(10.dp),
    ) {
        Box(
            modifier = Modifier
                .width(126.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surface),
        ) {
            AsyncImage(
                model = stillUrl,
                contentDescription = episode.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(5.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.7f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "EP ${episode.episodeNumber}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
            }
            if (playable) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = "${episode.episodeNumber}. ${episode.name.ifBlank { "Episode ${episode.episodeNumber}" }}",
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = buildList {
                episode.airDate?.takeIf { it.isNotBlank() }?.let { add(it) }
                episode.runtime?.takeIf { it > 0 }?.let { add("${it}m") }
                if (episode.voteAverage > 0.0) add("★ ${String.format(Locale.US, "%.1f", episode.voteAverage)}")
            }.joinToString(" • ")
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            if (episode.overview.isNotBlank()) {
                Text(
                    text = episode.overview,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun WatchProvidersRow(providers: WatchProviderCountry) {
    val entries = remember(providers) {
        (providers.flatrate + providers.free + providers.rent + providers.buy).distinctBy { it.providerId }
    }
    if (entries.isEmpty()) return
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        StreamSectionHeader(title = "Where to Watch")
        LazyRow(
            contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(entries, key = { "wp_${it.providerId}" }) { p ->
                val shape = RoundedCornerShape(12.dp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .lightweightLiquidGlass(shape, MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                ) {
                    AsyncImage(
                        model = TmdbClient.imageUrl(p.logoPath, "w92"),
                        contentDescription = p.providerName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(6.dp)),
                    )
                    Text(
                        text = p.providerName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonBioSheet(
    state: UiState<PersonDetails>,
    onDismiss: () -> Unit,
    onCreditClick: (MediaItem) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        when (state) {
            UiState.Loading -> Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxWidth().height(260.dp),
            ) {
                ShimmerBox(Modifier.width(90.dp).aspectRatio(2f / 3f), RoundedCornerShape(12.dp))
            }
            is UiState.Error -> Column(Modifier.padding(PAGE_GUTTER)) {
                MessageState(state.message)
            }
            is UiState.Success -> {
                val person = state.data
                var filter by remember { mutableIntStateOf(0) }
                val allCredits = remember(person) {
                    person.combinedCredits?.cast.orEmpty()
                        .filter { !it.posterPath.isNullOrBlank() }
                        .sortedByDescending { it.voteAverage }
                        .distinctBy { it.mediaType to it.id }
                }
                val movieCredits = remember(allCredits) { allCredits.filter { it.mediaType == "movie" } }
                val tvCredits = remember(allCredits) { allCredits.filter { it.mediaType == "tv" } }
                val shown = if (filter == 0) movieCredits else tvCredits

                LazyColumn(
                    contentPadding = PaddingValues(start = PAGE_GUTTER, end = PAGE_GUTTER, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AsyncImage(
                                model = TmdbClient.imageUrl(person.profilePath, "w342"),
                                contentDescription = person.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(90.dp)
                                    .aspectRatio(2f / 3f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                            )
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = person.name,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (person.knownForDepartment.isNotBlank()) {
                                    Text(
                                        text = person.knownForDepartment,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                listOfNotNull(person.birthday, person.placeOfBirth)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" • ")
                                    .takeIf { it.isNotBlank() }
                                    ?.let {
                                        Text(
                                            text = it,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                    if (person.biography.isNotBlank()) {
                        item {
                            Text(
                                text = person.biography,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                maxLines = 6,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    item {
                        PillSegmentedControl(
                            options = listOf("Movies (${movieCredits.size})", "TV Shows (${tvCredits.size})"),
                            selectedIndex = filter,
                            onSelect = { filter = it },
                        )
                    }
                    item {
                        MediaGridChunkedRows(
                            items = shown.map { c ->
                                MediaItem(
                                    id = c.id,
                                    title = if (c.mediaType == "movie") c.displayTitle else null,
                                    name = if (c.mediaType == "tv") c.displayTitle else null,
                                    posterPath = c.posterPath,
                                    backdropPath = c.backdropPath,
                                    voteAverage = c.voteAverage,
                                    mediaType = c.mediaType,
                                )
                            },
                            onItemClick = { item ->
                                onDismiss()
                                onCreditClick(item)
                            },
                            modifier = Modifier.padding(horizontal = 0.dp),
                        )
                    }
                }
            }
        }
    }
}
