package com.music.ONEFLIX.stream.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Upgrade
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.music.ONEFLIX.R
import com.music.ONEFLIX.data.AppUpdateChecker
import com.music.ONEFLIX.data.model.UiState
import com.music.ONEFLIX.data.settings.AppSettings
import com.music.ONEFLIX.stream.data.CollectionDestination
import com.music.ONEFLIX.stream.data.ContinueWatchingEntry
import com.music.ONEFLIX.stream.data.FeedKind
import com.music.ONEFLIX.stream.data.MediaItem
import com.music.ONEFLIX.stream.data.WatchStore
import com.music.ONEFLIX.widget.StreamDeepAction
import com.music.ONEFLIX.widget.StreamDeepLink
import com.music.ONEFLIX.ui.components.BottomFadeScrim
import com.music.ONEFLIX.ui.components.BottomTab
import com.music.ONEFLIX.ui.components.FLOATING_BAR_MAX_WIDTH
import com.music.ONEFLIX.ui.components.FloatingBarsTapGuard
import com.music.ONEFLIX.ui.components.FloatingBottomBar
import com.music.ONEFLIX.ui.components.FrostedTopBar
import com.music.ONEFLIX.ui.components.GlassNavBar
import com.music.ONEFLIX.ui.components.LocalLiquidGlassEnabled
import com.music.ONEFLIX.ui.components.SearchField
import com.music.ONEFLIX.ui.components.TopFadeBlur
import com.music.ONEFLIX.ui.components.UpdateAvailableDialog
import com.music.ONEFLIX.ui.components.backdrop.backdrops.LayerBackdrop
import com.music.ONEFLIX.ui.components.backdrop.backdrops.layerBackdrop
import com.music.ONEFLIX.ui.components.floatingBarInsets
import com.music.ONEFLIX.ui.components.floatingtabbar.rememberFloatingTabBarScrollConnection
import com.music.ONEFLIX.ui.components.glassContentColor
import com.music.ONEFLIX.ui.components.isGlassSupported
import com.music.ONEFLIX.ui.components.topBarContentPadding
import com.music.ONEFLIX.ui.haptics.Haptic
import com.music.ONEFLIX.ui.haptics.rememberHaptics
import com.music.ONEFLIX.ui.theme.stableStatusBarInsets
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch

private const val TAB_HOME = 0
private const val TAB_MOVIES = 1
private const val TAB_TV = 2
private const val TAB_ANIME = 3
private const val TAB_CATEGORIES = 4

private enum class StreamOverlay {
    SEARCH,
    SETTINGS,
    MY_LIST,
}

private sealed interface StreamPageTarget {
    val key: String

    data class Detail(
        val mediaType: String,
        val mediaId: Int,
        val depth: Int,
    ) : StreamPageTarget {
        override val key: String get() = "detail_${mediaType}_${mediaId}_$depth"
    }

    data class Collection(
        val destination: CollectionDestination,
        val destHash: Int,
    ) : StreamPageTarget {
        override val key: String get() = "collection_$destHash"
    }

    data class Overlay(val kind: StreamOverlay) : StreamPageTarget {
        override val key: String get() = "overlay_${kind.name}"
    }

    data class Tab(val index: Int) : StreamPageTarget {
        override val key: String get() = "tab_$index"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OneFlixGlassApp(
    windowWidth: Dp,
    appBackdrop: LayerBackdrop,
    viewModel: StreamViewModel = viewModel(),
) {
    val haptics = rememberHaptics()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val hazeState = remember { HazeState() }
    val glassActive = LocalLiquidGlassEnabled.current && isGlassSupported()
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val progressiveBlur by AppSettings.progressiveBlur.collectAsStateWithLifecycle()
    val glassSamplesBackdrop = glassActive && !reduceDynamicBlur
    val navBarScroll = rememberFloatingTabBarScrollConnection()

    val updateAvailable by AppUpdateChecker.available.collectAsStateWithLifecycle()
    val openUpdateRequested by AppUpdateChecker.openDialogRequested.collectAsStateWithLifecycle()
    val updateDownloadState by AppUpdateChecker.download.collectAsStateWithLifecycle()
    val updateInstallNotice by AppUpdateChecker.installNotice.collectAsStateWithLifecycle()
    var showUpdateDialog by remember { mutableStateOf(false) }
    var updatePromptShown by rememberSaveable { mutableStateOf(false) }
    var autoInstallOnReady by remember { mutableStateOf(false) }
    val notifyPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { _ ->
        AppUpdateChecker.onNotificationPermissionUpdated(context)
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED &&
            !AppUpdateChecker.hasAskedNotificationPermission(context)
        ) {
            AppUpdateChecker.markNotificationPermissionAsked(context)
            notifyPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            AppUpdateChecker.schedulePeriodicCheckIfAllowed(context)
        }
        AppUpdateChecker.init(context)
        AppUpdateChecker.clearCache(context)
        AppUpdateChecker.check()
    }
    LaunchedEffect(openUpdateRequested) {
        if (openUpdateRequested) {
            AppUpdateChecker.clearOpenDialogRequest()
            showUpdateDialog = true
            if (updateAvailable == null) {
                AppUpdateChecker.check(force = true)
            }
        }
    }
    LaunchedEffect(updateAvailable) {
        if (updateAvailable != null && !updatePromptShown) {
            updatePromptShown = true
            showUpdateDialog = true
        }
    }
    LaunchedEffect(updateDownloadState, autoInstallOnReady) {
        val ready = updateDownloadState as? AppUpdateChecker.DownloadState.Ready
        if (autoInstallOnReady && ready != null) {
            autoInstallOnReady = false
            AppUpdateChecker.installApk(context, ready.file)
        }
    }
    DisposableEffect(lifecycleOwner, updateInstallNotice, updateDownloadState) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                AppUpdateChecker.onNotificationPermissionUpdated(context)
                if (updateInstallNotice != null) {
                    val ready = updateDownloadState as? AppUpdateChecker.DownloadState.Ready
                    if (ready != null && (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls())) {
                        AppUpdateChecker.clearInstallNotice()
                        AppUpdateChecker.installApk(context, ready.file)
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(TAB_HOME) }
    var overlay by remember { mutableStateOf<StreamOverlay?>(null) }
    var searchFocusRequested by remember { mutableStateOf(false) }
    val searchFieldFocus = remember { FocusRequester() }

    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val moviesState by viewModel.moviesState.collectAsStateWithLifecycle()
    val tvState by viewModel.tvState.collectAsStateWithLifecycle()
    val animeState by viewModel.animeState.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()

    val selectedMovieGenreId by viewModel.selectedMovieGenreId.collectAsStateWithLifecycle()
    val filteredMovies by viewModel.filteredMovies.collectAsStateWithLifecycle()
    val loadingFilteredMovies by viewModel.loadingFilteredMovies.collectAsStateWithLifecycle()

    val selectedTvGenreId by viewModel.selectedTvGenreId.collectAsStateWithLifecycle()
    val filteredTv by viewModel.filteredTv.collectAsStateWithLifecycle()
    val loadingFilteredTv by viewModel.loadingFilteredTv.collectAsStateWithLifecycle()

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val searchHistory by WatchStore.searchHistory.collectAsStateWithLifecycle()

    val continueWatching by WatchStore.continueWatching.collectAsStateWithLifecycle()
    val watchlist by WatchStore.watchlist.collectAsStateWithLifecycle()
    val favorites by WatchStore.favorites.collectAsStateWithLifecycle()

    val detailStack by viewModel.detailStack.collectAsStateWithLifecycle()
    val pendingWidgetAction by StreamDeepLink.pending.collectAsStateWithLifecycle()
    val topDetail = detailStack.lastOrNull()
    val collectionState by viewModel.collectionState.collectAsStateWithLifecycle()
    val personDetails by viewModel.personDetails.collectAsStateWithLifecycle()
    val playerRequest by viewModel.playerRequest.collectAsStateWithLifecycle()

    val homeListState = rememberLazyListState()
    val moviesListState = rememberLazyListState()
    val tvListState = rememberLazyListState()
    val animeListState = rememberLazyListState()
    val categoriesListState = rememberLazyListState()
    val myListState = rememberLazyListState()
    val searchListState = rememberLazyListState()
    val settingsListState = rememberLazyListState()
    val collectionGridStates = remember { mutableMapOf<String, LazyGridState>() }
    val detailListStates = remember { mutableMapOf<String, LazyListState>() }

    val topDetailKey = topDetail?.let { "${it.mediaType}_${it.mediaId}_${detailStack.size}" }
    val detailListState = topDetailKey?.let { key ->
        detailListStates.getOrPut(key) { LazyListState() }
    }
    val collectionKey = collectionState?.let { "collection_${it.destination.hashCode()}" }
    val collectionGridState = collectionKey?.let { key ->
        collectionGridStates.getOrPut(key) { LazyGridState() }
    }

    val homePull = rememberPullToRefreshState()
    val moviesPull = rememberPullToRefreshState()
    val tvPull = rememberPullToRefreshState()
    val animePull = rememberPullToRefreshState()

    val tabs = remember {
        listOf(
            BottomTab("Home", Icons.Rounded.Home),
            BottomTab("Movies", Icons.Rounded.Movie),
            BottomTab("TV Shows", Icons.Rounded.Tv),
            BottomTab("Anime", Icons.Rounded.AutoAwesome),
            BottomTab("Categories", Icons.Rounded.GridView),
        )
    }
    val currentTab = selectedTab.coerceIn(tabs.indices)

    LaunchedEffect(currentTab) {
        when (currentTab) {
            TAB_MOVIES -> viewModel.ensureMoviesLoaded()
            TAB_TV -> viewModel.ensureTvLoaded()
            TAB_ANIME -> viewModel.ensureAnimeLoaded()
        }
    }

    val currentPull = when {
        topDetail != null || collectionState != null || overlay != null -> null
        currentTab == TAB_HOME -> homePull
        currentTab == TAB_MOVIES -> moviesPull
        currentTab == TAB_TV -> tvPull
        currentTab == TAB_ANIME -> animePull
        else -> null
    }
    val currentRefreshing = when {
        topDetail != null || collectionState != null || overlay != null -> false
        currentTab == TAB_HOME -> "home" in refreshing
        currentTab == TAB_MOVIES -> "movies" in refreshing
        currentTab == TAB_TV -> "tv" in refreshing
        currentTab == TAB_ANIME -> "anime" in refreshing
        else -> false
    }

    val activeListState: LazyListState? = when {
        topDetail != null -> detailListState
        collectionState != null -> null
        overlay == StreamOverlay.SEARCH -> searchListState
        overlay == StreamOverlay.SETTINGS -> settingsListState
        overlay == StreamOverlay.MY_LIST -> myListState
        else -> when (currentTab) {
            TAB_HOME -> homeListState
            TAB_MOVIES -> moviesListState
            TAB_TV -> tvListState
            TAB_ANIME -> animeListState
            TAB_CATEGORIES -> categoriesListState
            else -> categoriesListState
        }
    }

    val scrolled by remember(activeListState, collectionGridState) {
        derivedStateOf {
            when {
                activeListState != null -> activeListState.firstVisibleItemIndex > 0 ||
                    activeListState.firstVisibleItemScrollOffset > 24
                collectionGridState != null -> collectionGridState.firstVisibleItemIndex > 0 ||
                    collectionGridState.firstVisibleItemScrollOffset > 24
                else -> false
            }
        }
    }

    val hasHeroHeader = topDetail != null ||
        (collectionState == null && overlay == null &&
            (currentTab == TAB_HOME || currentTab == TAB_MOVIES || currentTab == TAB_TV || currentTab == TAB_ANIME))

    val topFadeAlpha by remember(activeListState, hasHeroHeader, scrolled) {
        derivedStateOf {
            if (!hasHeroHeader) {
                if (scrolled) 1f else 0f
            } else {
                val list = activeListState ?: return@derivedStateOf 1f
                if (list.firstVisibleItemIndex > 0) return@derivedStateOf 1f
                val headerSize = list.layoutInfo.visibleItemsInfo
                    .firstOrNull { it.index == 0 }?.size?.toFloat()
                    ?: return@derivedStateOf 0f
                (list.firstVisibleItemScrollOffset / (headerSize * 0.65f)).coerceIn(0f, 1f)
            }
        }
    }

    val goBack: () -> Unit = {
        when {
            personDetails != null -> viewModel.closePerson()
            topDetail != null -> viewModel.popDetail()
            collectionState != null -> viewModel.closeCollection()
            overlay != null -> {
                if (overlay == StreamOverlay.SEARCH) viewModel.clearSearch()
                overlay = null
            }
        }
    }

    BackHandler(enabled = personDetails != null || topDetail != null || collectionState != null || overlay != null) {
        goBack()
    }

    val playMediaDirect: (MediaItem) -> Unit = { item ->
        val type = item.resolvedMediaType
        val isAnime = item.isDetectedAnime
        val animeServer = if (isAnime) WatchStore.defaultAnimeServer() else null
        val srv = if (isAnime) null else WatchStore.defaultServerFor(type)
        val animeLanguage = animeServer?.supportedLanguages?.firstOrNull { it == "sub" }
            ?: animeServer?.supportedLanguages?.firstOrNull()
        val entry = ContinueWatchingEntry(
            id = item.id,
            mediaType = type,
            title = item.displayTitle,
            posterPath = item.posterPath,
            backdropPath = item.backdropPath,
            season = if (type == "tv") 1 else null,
            episode = if (type == "tv") 1 else null,
            serverName = animeServer?.id ?: srv?.name,
            serverLabel = animeServer?.label ?: srv?.label,
            progressPercent = 12,
            isAnime = isAnime,
            aniListId = item.aniListId,
            animeLanguage = if (isAnime) animeLanguage else null,
            overview = item.overview,
            releaseDate = item.displayDate,
            voteAverage = item.voteAverage,
        )
        WatchStore.recordContinueWatching(entry)
        viewModel.playFromContinueWatching(entry)
    }

    LaunchedEffect(pendingWidgetAction) {
        val action = pendingWidgetAction ?: return@LaunchedEffect
        StreamDeepLink.clear()
        viewModel.closePerson()
        when (action) {
            is StreamDeepAction.OpenTab -> {
                viewModel.closePlayer()
                viewModel.clearDetails()
                viewModel.closeCollection()
                selectedTab = action.tabIndex.coerceIn(tabs.indices)
                overlay = when {
                    action.openSearch -> {
                        viewModel.clearSearch()
                        searchFocusRequested = true
                        StreamOverlay.SEARCH
                    }
                    action.openMyList -> StreamOverlay.MY_LIST
                    else -> null
                }
            }
            is StreamDeepAction.OpenDetail -> {
                viewModel.closePlayer()
                viewModel.closeCollection()
                overlay = null
                viewModel.openDetail(
                    mediaId = action.mediaId,
                    mediaType = action.mediaType,
                    title = action.title,
                    posterPath = action.posterPath,
                    backdropPath = action.backdropPath,
                    isAnime = action.isAnime,
                    aniListId = action.aniListId,
                )
            }
            is StreamDeepAction.ResumePlayback -> {
                viewModel.closeCollection()
                overlay = null
                viewModel.playFromContinueWatching(action.entry)
            }
            is StreamDeepAction.PlayFeatured -> {
                viewModel.closeCollection()
                overlay = null
                if (action.item.isUnreleased()) {
                    viewModel.openDetail(action.item)
                } else {
                    playMediaDirect(action.item)
                }
            }
        }
    }
    val topBarPadding = topBarContentPadding()
    val bottomBarInset = floatingBarInsets.asPaddingValues().calculateBottomPadding()
    val showBottomDock = topDetail == null && collectionState == null && overlay == null
    val bottomContentPadding = if (showBottomDock) bottomBarInset + 86.dp else bottomBarInset + 24.dp
    val contentPadding = PaddingValues(top = topBarPadding, bottom = bottomContentPadding)
    val floatingBarsHeight = remember { mutableIntStateOf(0) }

    val activeTitle = when {
        topDetail != null -> (topDetail.state as? UiState.Success)?.data?.title ?: topDetail.initialTitle
        collectionState != null -> when (val d = collectionState?.destination) {
            is CollectionDestination.Genre -> d.name
            is CollectionDestination.StudioOrNetwork -> d.name
            is CollectionDestination.Language -> d.name
            is CollectionDestination.Feed -> d.name
            is CollectionDestination.SearchQuery -> d.name
            null -> "Browse"
        }
        overlay == StreamOverlay.SEARCH -> "Search"
        overlay == StreamOverlay.SETTINGS -> "Settings"
        overlay == StreamOverlay.MY_LIST -> "My List"
        else -> tabs[currentTab].label
    }

    val pageTarget: StreamPageTarget = when {
        topDetail != null -> StreamPageTarget.Detail(topDetail.mediaType, topDetail.mediaId, detailStack.size)
        collectionState != null -> StreamPageTarget.Collection(
            destination = collectionState!!.destination,
            destHash = collectionState!!.destination.hashCode(),
        )
        overlay != null -> StreamPageTarget.Overlay(overlay!!)
        else -> StreamPageTarget.Tab(currentTab)
    }

    val pageColor = MaterialTheme.colorScheme.background

    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = pageTarget,
            contentKey = { it.key },
            label = "oneFlixPage",
            transitionSpec = {
                val tabSwap = initialState is StreamPageTarget.Tab && targetState is StreamPageTarget.Tab
                if (tabSwap) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(180))
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
                .then(
                    if (glassActive) {
                        Modifier
                            .then(if (glassSamplesBackdrop) Modifier.layerBackdrop(appBackdrop) else Modifier)
                            .nestedScroll(navBarScroll)
                    } else {
                        Modifier
                    },
                ),
        ) { target ->
            when (target) {
                is StreamPageTarget.Detail -> {
                    val live = detailStack.getOrNull(target.depth - 1)
                        ?.takeIf { it.mediaId == target.mediaId && it.mediaType == target.mediaType }
                    val held = remember(target.key) { mutableStateOf(live) }
                    if (live != null) held.value = live
                    val slotEntry = live ?: held.value ?: return@AnimatedContent
                    val slotListState = detailListStates.getOrPut(
                        "${target.mediaType}_${target.mediaId}_${target.depth}",
                    ) { LazyListState() }
                    StreamDetailScreen(
                        entry = slotEntry,
                        listState = slotListState,
                        onSelectSeason = { season -> viewModel.selectSeason(slotEntry.mediaId, season) },
                        onPlay = { detail, season, episode, server, episodes ->
                            viewModel.startPlayback(detail, season, episode, server, episodes)
                        },
                        onPlayTrailer = { detail -> viewModel.playTrailer(detail) },
                        onOpenGenre = { genreId, name, type ->
                            viewModel.clearDetails()
                            viewModel.openCollection(CollectionDestination.Genre(genreId, name, type))
                        },
                        onOpenStudioOrNetwork = { id, name ->
                            viewModel.clearDetails()
                            viewModel.openCollection(CollectionDestination.StudioOrNetwork(id, name))
                        },
                        onOpenPerson = { personId -> viewModel.openPerson(personId) },
                        onOpenMedia = { mediaItem -> viewModel.openDetail(mediaItem) },
                        onRetry = {
                            viewModel.openDetail(
                                mediaId = slotEntry.mediaId,
                                mediaType = slotEntry.mediaType,
                                title = slotEntry.initialTitle,
                                posterPath = slotEntry.initialPosterPath,
                                backdropPath = slotEntry.initialBackdropPath,
                            )
                        },
                        contentPadding = contentPadding,
                    )
                }

                is StreamPageTarget.Collection -> {
                    val live = collectionState?.takeIf { it.destination == target.destination }
                    val held = remember(target.key) { mutableStateOf(live) }
                    if (live != null) held.value = live
                    val slotCollection = live ?: held.value ?: return@AnimatedContent
                    val slotGridState = collectionGridStates.getOrPut(target.key) { LazyGridState() }
                    StreamCollectionScreen(
                        state = slotCollection,
                        gridState = slotGridState,
                        onLoadMore = viewModel::loadMoreCollection,
                        onItemClick = viewModel::openDetail,
                        contentPadding = contentPadding,
                    )
                }

                is StreamPageTarget.Overlay -> when (target.kind) {
                    StreamOverlay.SEARCH -> StreamSearchScreen(
                        query = searchQuery,
                        results = searchResults,
                        history = searchHistory,
                        listState = searchListState,
                        onHistoryClick = { term ->
                            viewModel.onSearchQueryChange(term)
                            viewModel.submitSearch(term)
                        },
                        onHistoryRemove = WatchStore::removeSearch,
                        onHistoryClear = WatchStore::clearSearchHistory,
                        onMediaClick = viewModel::openDetail,
                        onPersonClick = viewModel::openPerson,
                        contentPadding = contentPadding,
                    )

                    StreamOverlay.SETTINGS -> StreamSettingsScreen(
                        listState = settingsListState,
                        onRefreshCatalog = {
                            viewModel.loadHome(isRefresh = true)
                            viewModel.ensureMoviesLoaded(isRefresh = true)
                            viewModel.ensureTvLoaded(isRefresh = true)
                            viewModel.ensureAnimeLoaded(isRefresh = true)
                        },
                        onOpenUpdateDialog = { showUpdateDialog = true },
                        contentPadding = contentPadding,
                    )

                    StreamOverlay.MY_LIST -> StreamMyListScreen(
                        watchlist = watchlist,
                        favorites = favorites,
                        continueWatching = continueWatching,
                        listState = myListState,
                        onItemClick = viewModel::openDetail,
                        onContinuePlay = viewModel::playFromContinueWatching,
                        onContinueDetail = { cw ->
                            viewModel.openDetail(
                                mediaId = cw.id,
                                mediaType = cw.mediaType,
                                title = cw.title,
                                posterPath = cw.posterPath,
                                backdropPath = cw.backdropPath,
                                isAnime = cw.isAnime,
                                aniListId = cw.aniListId,
                            )
                        },
                        onContinueRemove = { cw -> WatchStore.removeContinueWatching(cw.id, cw.mediaType) },
                        contentPadding = contentPadding,
                    )
                }

                is StreamPageTarget.Tab -> when (target.index) {
                    TAB_HOME -> StreamHomeScreen(
                        state = homeState,
                        continueWatching = continueWatching,
                        listState = homeListState,
                        refreshing = currentRefreshing,
                        pullState = homePull,
                        onRefresh = { viewModel.loadHome(isRefresh = true) },
                        onRetry = { viewModel.loadHome(isRefresh = false) },
                        onItemClick = viewModel::openDetail,
                        onHeroPlay = playMediaDirect,
                        onContinuePlay = viewModel::playFromContinueWatching,
                        onContinueDetail = { cw ->
                            viewModel.openDetail(
                                mediaId = cw.id,
                                mediaType = cw.mediaType,
                                title = cw.title,
                                posterPath = cw.posterPath,
                                backdropPath = cw.backdropPath,
                                isAnime = cw.isAnime,
                                aniListId = cw.aniListId,
                            )
                        },
                        onContinueRemove = { cw -> WatchStore.removeContinueWatching(cw.id, cw.mediaType) },
                        onOpenCollection = viewModel::openCollection,
                        contentPadding = contentPadding,
                    )

                    TAB_MOVIES -> StreamMoviesScreen(
                        state = moviesState,
                        selectedGenreId = selectedMovieGenreId,
                        filteredItems = filteredMovies,
                        loadingFiltered = loadingFilteredMovies,
                        listState = moviesListState,
                        refreshing = currentRefreshing,
                        pullState = moviesPull,
                        onRefresh = { viewModel.ensureMoviesLoaded(isRefresh = true) },
                        onRetry = { viewModel.ensureMoviesLoaded(isRefresh = false) },
                        onSelectGenre = viewModel::selectMovieGenre,
                        onLoadMoreFiltered = viewModel::loadMoreFilteredMovies,
                        onItemClick = viewModel::openDetail,
                        onHeroPlay = playMediaDirect,
                        onOpenCollection = viewModel::openCollection,
                        contentPadding = contentPadding,
                    )

                    TAB_TV -> StreamTvScreen(
                        state = tvState,
                        selectedGenreId = selectedTvGenreId,
                        filteredItems = filteredTv,
                        loadingFiltered = loadingFilteredTv,
                        listState = tvListState,
                        refreshing = currentRefreshing,
                        pullState = tvPull,
                        onRefresh = { viewModel.ensureTvLoaded(isRefresh = true) },
                        onRetry = { viewModel.ensureTvLoaded(isRefresh = false) },
                        onSelectGenre = viewModel::selectTvGenre,
                        onLoadMoreFiltered = viewModel::loadMoreFilteredTv,
                        onItemClick = viewModel::openDetail,
                        onHeroPlay = playMediaDirect,
                        onOpenCollection = viewModel::openCollection,
                        contentPadding = contentPadding,
                    )

                    TAB_ANIME -> StreamAnimeScreen(
                        state = animeState,
                        listState = animeListState,
                        refreshing = currentRefreshing,
                        pullState = animePull,
                        onRefresh = { viewModel.ensureAnimeLoaded(isRefresh = true) },
                        onRetry = { viewModel.ensureAnimeLoaded(isRefresh = false) },
                        onItemClick = viewModel::openDetail,
                        onHeroPlay = playMediaDirect,
                        onOpenCollection = viewModel::openCollection,
                        contentPadding = contentPadding,
                    )

                    else -> StreamCategoriesScreen(
                        listState = categoriesListState,
                        onCategoryClick = { card -> viewModel.openCollection(card.destination) },
                        contentPadding = contentPadding,
                    )
                }
            }
        }

        // Top glass gradient & progressive haze blur matching ONEFLIX
        if (reduceDynamicBlur || !glassActive || !progressiveBlur) {
            BottomFadeScrim(
                pageColor = pageColor,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .rotate(180f)
                    .graphicsLayer { alpha = topFadeAlpha },
            )
        } else {
            TopFadeBlur(
                hazeState = hazeState,
                pageColor = pageColor,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .graphicsLayer { alpha = topFadeAlpha },
            )
        }

        // Floating glass top bar with Search & Settings actions
        FrostedTopBar(
            title = activeTitle,
            scrolled = {
                overlay == StreamOverlay.SEARCH || topDetail != null || collectionState != null || scrolled
            },
            transparentBackdrop = true,
            artworkPageChrome = true,
            backButtonHazeState = hazeState,
            onBack = if (topDetail != null || collectionState != null || overlay != null) goBack else null,
            refreshing = currentRefreshing,
            pullFraction = { currentPull?.distanceFraction ?: 0f },
            modifier = Modifier.align(Alignment.TopCenter),
            accessory = if (overlay == StreamOverlay.SEARCH && topDetail == null && collectionState == null) {
                {
                    val keyboard = LocalSoftwareKeyboardController.current
                    LaunchedEffect(searchFocusRequested) {
                        if (searchFocusRequested) {
                            searchFieldFocus.requestFocus()
                            keyboard?.show()
                            searchFocusRequested = false
                        }
                    }
                    SearchField(
                        query = searchQuery,
                        onQueryChange = viewModel::onSearchQueryChange,
                        onSubmit = { viewModel.submitSearch(searchQuery) },
                        focusRequester = searchFieldFocus,
                        placeholder = "Movies, TV shows, actors...",
                    )
                }
            } else {
                null
            },
            actions = {
                val actionTint = if (glassActive && !reduceDynamicBlur) {
                    glassContentColor()
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
                if (overlay != StreamOverlay.SEARCH && topDetail == null && collectionState == null) {
                    IconButton(
                        onClick = {
                            haptics.play(Haptic.Tap)
                            viewModel.clearSearch()
                            overlay = StreamOverlay.SEARCH
                            searchFocusRequested = true
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = actionTint,
                        )
                    }
                }
                if (overlay != StreamOverlay.MY_LIST && overlay != StreamOverlay.SEARCH && topDetail == null && collectionState == null) {
                    IconButton(
                        onClick = {
                            haptics.play(Haptic.Tap)
                            overlay = StreamOverlay.MY_LIST
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bookmark,
                            contentDescription = "My List",
                            tint = actionTint,
                        )
                    }
                }
                if (updateAvailable != null && overlay != StreamOverlay.SEARCH && topDetail == null && collectionState == null) {
                    IconButton(
                        onClick = {
                            haptics.play(Haptic.Tap)
                            showUpdateDialog = true
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Upgrade,
                            contentDescription = "Update Available",
                            tint = actionTint,
                        )
                    }
                }
                if (overlay != StreamOverlay.SETTINGS && topDetail == null && collectionState == null) {
                    IconButton(
                        onClick = {
                            haptics.play(Haptic.Tap)
                            overlay = StreamOverlay.SETTINGS
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = actionTint,
                        )
                    }
                }
            },
        )

        if (topDetail == null && collectionState == null && overlay == null && personDetails == null) {
            Image(
                painter = painterResource(R.drawable.oneflix_logo),
                contentDescription = "ONEFLIX",
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .windowInsetsPadding(stableStatusBarInsets())
                    .padding(start = 16.dp, top = 8.dp)
                    .size(36.dp),
            )
        }

        // Bottom floating 5-tab glass dock (Home, Movies, TV Shows, Anime, Categories)
        if (showBottomDock) {
            BottomFadeScrim(
                withMiniPlayer = false,
                pageColor = pageColor,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
            FloatingBarsTapGuard(
                barsHeight = { floatingBarsHeight.intValue },
                modifier = Modifier.align(Alignment.BottomCenter),
            )

            val onTabSelected: (Int) -> Unit = { index ->
                haptics.play(Haptic.Select)
                selectedTab = index
            }
            val onActiveTabTap: () -> Unit = {
                haptics.play(Haptic.Tick)
                scope.launch {
                    val state = when (currentTab) {
                        TAB_HOME -> homeListState
                        TAB_MOVIES -> moviesListState
                        TAB_TV -> tvListState
                        TAB_ANIME -> animeListState
                        TAB_CATEGORIES -> categoriesListState
                        else -> categoriesListState
                    }
                    state.animateScrollToItem(0)
                }
            }

            if (glassActive) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .widthIn(max = FLOATING_BAR_MAX_WIDTH)
                        .fillMaxWidth()
                        .onSizeChanged { floatingBarsHeight.intValue = it.height },
                ) {
                    GlassNavBar(
                        tabs = tabs,
                        selectedIndex = currentTab,
                        onTabSelected = onTabSelected,
                        scrollConnection = navBarScroll,
                        song = null,
                        isPlaying = false,
                        isLoading = false,
                        onPlayPause = {},
                        onNext = {},
                        onPrevious = {},
                        onExpand = {},
                        modifier = Modifier.fillMaxWidth(),
                        onActiveTabTap = onActiveTabTap,
                    )
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .widthIn(max = FLOATING_BAR_MAX_WIDTH)
                        .fillMaxWidth()
                        .onSizeChanged { floatingBarsHeight.intValue = it.height },
                ) {
                    FloatingBottomBar(
                        tabs = tabs,
                        selectedIndex = currentTab,
                        hazeState = hazeState,
                        onTabSelected = onTabSelected,
                        onActiveTabTap = onActiveTabTap,
                    )
                }
            }
        }

        // In-app GitHub Release Update Dialog
        if (showUpdateDialog) {
            updateAvailable?.let { update ->
                UpdateAvailableDialog(
                    version = update.version,
                    notes = update.notes,
                    hazeState = hazeState,
                    onDismiss = { showUpdateDialog = false },
                    onDownload = {
                        if (update.apkUrl != null) {
                            autoInstallOnReady = true
                            scope.launch { AppUpdateChecker.downloadApk(context) }
                        } else {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(update.releaseUrl)))
                            }
                            showUpdateDialog = false
                        }
                    },
                    onCancelDownload = {
                        autoInstallOnReady = false
                        AppUpdateChecker.cancelDownload()
                    },
                    onInstall = {
                        autoInstallOnReady = false
                        val ready = AppUpdateChecker.download.value as? AppUpdateChecker.DownloadState.Ready
                        ready?.let { AppUpdateChecker.installApk(context, it.file) }
                    },
                    onOpenReleasePage = {
                        autoInstallOnReady = false
                        AppUpdateChecker.resetDownload()
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(update.releaseUrl)))
                        }
                        showUpdateDialog = false
                    },
                )
            }
        }

        // Person Bio Modal Bottom Sheet
        personDetails?.let { pState ->
            PersonBioSheet(
                state = pState,
                onDismiss = viewModel::closePerson,
                onCreditClick = { item ->
                    viewModel.closePerson()
                    viewModel.openDetail(item)
                },
            )
        }

        // Fullscreen Stream / Trailer WebView Player
        playerRequest?.let { req ->
            StreamPlayerScreen(
                request = req,
                onSelectServer = viewModel::updatePlayerServer,
                onSelectAnimeServer = viewModel::updatePlayerAnimeServer,
                onAnimeLanguageChange = viewModel::updatePlayerAnimeLanguage,
                onAnimeProviderFailure = viewModel::failoverAnimeServer,
                onEpisodeChange = viewModel::updatePlayerEpisode,
                onClose = viewModel::closePlayer,
            )
        }
    }
    }
}
