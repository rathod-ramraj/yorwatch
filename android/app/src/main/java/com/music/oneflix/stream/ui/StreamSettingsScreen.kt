package com.music.ONEFLIX.stream.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.Recommend
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Subject
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SwipeVertical
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.material.icons.rounded.Upgrade
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.ONEFLIX.BuildConfig
import com.music.ONEFLIX.R
import com.music.ONEFLIX.data.AppUpdateChecker
import com.music.ONEFLIX.data.settings.AppFont
import com.music.ONEFLIX.data.settings.AppSettings
import com.music.ONEFLIX.data.settings.ThemeMode
import com.music.ONEFLIX.stream.data.PlayerAutoHideMode
import com.music.ONEFLIX.stream.data.PlayerOrientationMode
import com.music.ONEFLIX.stream.data.PosterCardSize
import com.music.ONEFLIX.stream.data.PosterCornerStyle
import com.music.ONEFLIX.stream.data.WatchStore
import com.music.ONEFLIX.ui.components.IosSwitch
import com.music.ONEFLIX.ui.components.PAGE_GUTTER
import com.music.ONEFLIX.ui.components.isGlassSupported
import com.music.ONEFLIX.ui.icons.SfIcons
import com.music.ONEFLIX.ui.performance.resolvePerformanceRefreshRate
import com.music.ONEFLIX.ui.performance.supportedPerformanceRefreshRates
import com.music.ONEFLIX.ui.screens.GROUP_INSET
import com.music.ONEFLIX.ui.screens.ROW_INSET
import com.music.ONEFLIX.ui.screens.RowDivider
import com.music.ONEFLIX.ui.screens.SegmentedControl
import com.music.ONEFLIX.ui.screens.SettingsGroup
import com.music.ONEFLIX.ui.screens.SettingsRow
import com.music.ONEFLIX.ui.screens.SettingsSubRow
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StreamSettingsScreen(
    listState: LazyListState,
    @Suppress("UNUSED_PARAMETER") onRefreshCatalog: () -> Unit = {},
    onOpenUpdateDialog: () -> Unit = {},
    contentPadding: PaddingValues,
) {
    val scope = rememberCoroutineScope()
    val themeMode by AppSettings.themeMode.collectAsStateWithLifecycle()
    val appFont by AppSettings.appFont.collectAsStateWithLifecycle()
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val disableBlendEffects by AppSettings.disableBlendEffects.collectAsStateWithLifecycle()
    val liquidGlass by AppSettings.liquidGlass.collectAsStateWithLifecycle()
    val glassPerformance by AppSettings.glassPerformance.collectAsStateWithLifecycle()
    val progressiveBlur by AppSettings.progressiveBlur.collectAsStateWithLifecycle()
    val highPerformanceMode by AppSettings.highPerformanceMode.collectAsStateWithLifecycle()
    val performanceRefreshRate by AppSettings.performanceRefreshRate.collectAsStateWithLifecycle()

    val currentDisplay = LocalView.current.display
    val supportedRefreshRates = remember(currentDisplay) {
        currentDisplay.supportedPerformanceRefreshRates()
    }
    val selectedPerformanceRefreshRate = remember(currentDisplay, performanceRefreshRate) {
        currentDisplay.resolvePerformanceRefreshRate(performanceRefreshRate)
    }

    LaunchedEffect(selectedPerformanceRefreshRate, performanceRefreshRate) {
        if (selectedPerformanceRefreshRate != performanceRefreshRate) {
            AppSettings.setPerformanceRefreshRate(selectedPerformanceRefreshRate)
        }
    }

    val servers by WatchStore.servers.collectAsStateWithLifecycle()
    val preferredServer by WatchStore.preferredServerName.collectAsStateWithLifecycle()
    val animeServers by WatchStore.animeServers.collectAsStateWithLifecycle()
    val preferredAnimeServer by WatchStore.preferredAnimeServerId.collectAsStateWithLifecycle()
    val activeAnimeServers = remember(animeServers) {
        animeServers.filter { it.canPlay }.sortedBy { it.priority }
    }
    val continueCount by WatchStore.continueWatching.collectAsStateWithLifecycle()
    val searchCount by WatchStore.searchHistory.collectAsStateWithLifecycle()
    val heroFullScreen by WatchStore.heroFullScreen.collectAsStateWithLifecycle()
    val heroAutoSlide by WatchStore.heroAutoSlide.collectAsStateWithLifecycle()
    val heroSlideSeconds by WatchStore.heroSlideSeconds.collectAsStateWithLifecycle()
    val heroShowLogos by WatchStore.heroShowLogos.collectAsStateWithLifecycle()
    val heroShowOverview by WatchStore.heroShowOverview.collectAsStateWithLifecycle()
    val posterCardSize by WatchStore.posterCardSize.collectAsStateWithLifecycle()
    val showRatingBadges by WatchStore.showRatingBadges.collectAsStateWithLifecycle()
    val showPosterCaptions by WatchStore.showPosterCaptions.collectAsStateWithLifecycle()
    val heroSlideCount by WatchStore.heroSlideCount.collectAsStateWithLifecycle()
    val showContinueWatching by WatchStore.showContinueWatching.collectAsStateWithLifecycle()
    val showBecauseYouWatched by WatchStore.showBecauseYouWatched.collectAsStateWithLifecycle()
    val posterCornerStyle by WatchStore.posterCornerStyle.collectAsStateWithLifecycle()
    val detailMeshBackdrop by WatchStore.detailMeshBackdrop.collectAsStateWithLifecycle()
    val playerAutoHideMode by WatchStore.playerAutoHideMode.collectAsStateWithLifecycle()
    val playerDefaultOrientation by WatchStore.playerDefaultOrientation.collectAsStateWithLifecycle()
    val playerSwipeGestures by WatchStore.playerSwipeGestures.collectAsStateWithLifecycle()
    val updateStatus by AppUpdateChecker.status.collectAsStateWithLifecycle()
    val updateAvailable by AppUpdateChecker.available.collectAsStateWithLifecycle()
    val updateDownload by AppUpdateChecker.download.collectAsStateWithLifecycle()

    var statusNotice by remember { mutableStateOf<String?>(null) }
    var showPerformanceConfirmation by remember { mutableStateOf(false) }

    val glassSupported = isGlassSupported()

    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "settings_title") {
            Column(
                modifier = Modifier.padding(horizontal = PAGE_GUTTER, vertical = 8.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings),
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }

        item(key = "settings_appearance") {
            SettingsGroup(header = stringResource(R.string.appearance)) {
                SettingsRow(
                    icon = Icons.Rounded.Brightness4,
                    title = stringResource(R.string.theme),
                )
                SegmentedControl(
                    options = listOf(
                        stringResource(R.string.system),
                        stringResource(R.string.light),
                        stringResource(R.string.dark),
                    ),
                    selectedIndex = ThemeMode.entries.indexOf(themeMode).coerceAtLeast(0),
                    onSelect = { AppSettings.setThemeMode(ThemeMode.entries[it]) },
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                )

                RowDivider()

                SettingsRow(
                    icon = SfIcons.Font,
                    title = stringResource(R.string.font),
                    subtitle = stringResource(
                        when (appFont) {
                            AppFont.DEFAULT -> R.string.font_default_subtitle
                            AppFont.LEGACY -> R.string.font_legacy_subtitle
                        },
                    ),
                )
                SegmentedControl(
                    options = listOf(
                        stringResource(R.string.font_default),
                        stringResource(R.string.font_legacy),
                    ),
                    selectedIndex = AppFont.entries.indexOf(appFont).coerceAtLeast(0),
                    onSelect = { AppSettings.setAppFont(AppFont.entries[it]) },
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                )

                RowDivider()

                SettingsRow(
                    icon = SfIcons.MotionPhotosOff,
                    title = stringResource(R.string.reduce_animation),
                    subtitle = stringResource(R.string.reduce_animation_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = reduceAnimation,
                            onCheckedChange = AppSettings::setReduceAnimation,
                        )
                    },
                    onClick = { AppSettings.setReduceAnimation(!reduceAnimation) },
                )

                RowDivider()

                SettingsRow(
                    icon = SfIcons.BlurOff,
                    title = stringResource(R.string.reduce_dynamic_blur),
                    subtitle = stringResource(R.string.reduce_dynamic_blur_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = reduceDynamicBlur,
                            onCheckedChange = AppSettings::setReduceDynamicBlur,
                        )
                    },
                    onClick = { AppSettings.setReduceDynamicBlur(!reduceDynamicBlur) },
                )

                RowDivider()

                SettingsRow(
                    icon = SfIcons.Gradient,
                    title = stringResource(R.string.disable_blend_effects),
                    subtitle = stringResource(R.string.disable_blend_effects_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = disableBlendEffects,
                            onCheckedChange = AppSettings::setDisableBlendEffects,
                        )
                    },
                    onClick = { AppSettings.setDisableBlendEffects(!disableBlendEffects) },
                )

                RowDivider()

                SettingsRow(
                    icon = SfIcons.AutoAwesome,
                    title = stringResource(R.string.liquid_glass),
                    subtitle = stringResource(
                        if (glassSupported) R.string.liquid_glass_subtitle else R.string.liquid_glass_unavailable,
                    ),
                    enabled = glassSupported,
                    trailing = {
                        IosSwitch(
                            checked = liquidGlass,
                            onCheckedChange = AppSettings::setLiquidGlass,
                            enabled = glassSupported,
                        )
                    },
                    onClick = { AppSettings.setLiquidGlass(!liquidGlass) },
                )

                if (liquidGlass && glassSupported) {
                    SettingsSubRow(
                        title = stringResource(R.string.glass_performance),
                        checked = glassPerformance,
                        onCheckedChange = AppSettings::setGlassPerformance,
                    )
                    SettingsSubRow(
                        title = stringResource(R.string.progressive_blur),
                        checked = progressiveBlur,
                        onCheckedChange = AppSettings::setProgressiveBlur,
                    )
                }
            }
        }

        item(key = "settings_performance") {
            SettingsGroup(header = stringResource(R.string.performance)) {
                SettingsRow(
                    icon = SfIcons.Performance,
                    title = stringResource(R.string.high_performance_mode),
                    subtitle = if (highPerformanceMode) {
                        stringResource(R.string.high_performance_active, selectedPerformanceRefreshRate)
                    } else {
                        stringResource(R.string.high_performance_subtitle)
                    },
                    trailing = {
                        IosSwitch(
                            checked = highPerformanceMode,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    showPerformanceConfirmation = true
                                } else {
                                    AppSettings.setHighPerformanceMode(false)
                                }
                            },
                        )
                    },
                    onClick = {
                        if (highPerformanceMode) {
                            AppSettings.setHighPerformanceMode(false)
                        } else {
                            showPerformanceConfirmation = true
                        }
                    },
                )
                if (highPerformanceMode) {
                    RowDivider()
                    SettingsRow(
                        icon = SfIcons.FrameRate,
                        title = stringResource(R.string.refresh_rate),
                    )
                    SegmentedControl(
                        options = supportedRefreshRates.map { "$it Hz" },
                        selectedIndex = supportedRefreshRates.indexOf(selectedPerformanceRefreshRate).coerceAtLeast(0),
                        onSelect = { index ->
                            AppSettings.setPerformanceRefreshRate(supportedRefreshRates[index])
                        },
                        modifier = Modifier.padding(
                            start = ROW_INSET,
                            end = ROW_INSET,
                            bottom = 14.dp,
                        ),
                    )
                }
            }
        }

        item(key = "settings_hero") {
            val slideIntervals = remember { listOf(4, 6, 10) }
            val slideCounts = remember { listOf(3, 5, 8) }
            SettingsGroup(
                header = "Hero Banner",
                footer = "Customize hero banner height, slide count, artwork logos, synopsis, and carousel timing.",
            ) {
                SettingsRow(
                    icon = Icons.Rounded.Fullscreen,
                    title = "Full-Screen Hero",
                    subtitle = "Fill the screen height on Home, Movies, and TV",
                    trailing = {
                        IosSwitch(
                            checked = heroFullScreen,
                            onCheckedChange = WatchStore::setHeroFullScreen,
                        )
                    },
                    onClick = { WatchStore.setHeroFullScreen(!heroFullScreen) },
                )

                RowDivider()

                SettingsRow(
                    icon = Icons.Rounded.ViewCarousel,
                    title = "Hero Slides",
                )
                SegmentedControl(
                    options = slideCounts.map { "$it titles" },
                    selectedIndex = slideCounts.indexOf(heroSlideCount).takeIf { it >= 0 } ?: 1,
                    onSelect = { idx -> WatchStore.setHeroSlideCount(slideCounts[idx]) },
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                )

                RowDivider()

                SettingsRow(
                    icon = Icons.Rounded.Slideshow,
                    title = "Auto-Slide Carousel",
                    subtitle = "Automatically advance featured hero banners",
                    trailing = {
                        IosSwitch(
                            checked = heroAutoSlide,
                            onCheckedChange = WatchStore::setHeroAutoSlide,
                        )
                    },
                    onClick = { WatchStore.setHeroAutoSlide(!heroAutoSlide) },
                )

                if (heroAutoSlide) {
                    RowDivider()
                    SettingsRow(
                        icon = Icons.Rounded.Timer,
                        title = "Slide Interval",
                    )
                    SegmentedControl(
                        options = slideIntervals.map { "${it}s" },
                        selectedIndex = slideIntervals.indexOf(heroSlideSeconds).takeIf { it >= 0 } ?: 1,
                        onSelect = { idx -> WatchStore.setHeroSlideSeconds(slideIntervals[idx]) },
                        modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                    )
                }

                RowDivider()

                SettingsRow(
                    icon = Icons.Rounded.Image,
                    title = "Hero Title Logos",
                    subtitle = "Show movie and series artwork logos instead of plain text",
                    trailing = {
                        IosSwitch(
                            checked = heroShowLogos,
                            onCheckedChange = WatchStore::setHeroShowLogos,
                        )
                    },
                    onClick = { WatchStore.setHeroShowLogos(!heroShowLogos) },
                )

                RowDivider()

                SettingsRow(
                    icon = Icons.Rounded.Subject,
                    title = "Hero Synopsis",
                    subtitle = "Display short overview text in the hero banner",
                    trailing = {
                        IosSwitch(
                            checked = heroShowOverview,
                            onCheckedChange = WatchStore::setHeroShowOverview,
                        )
                    },
                    onClick = { WatchStore.setHeroShowOverview(!heroShowOverview) },
                )
            }
        }

        item(key = "settings_home_layout") {
            SettingsGroup(
                header = "Home Layout",
                footer = "Choose which personalized shelves appear on the Home feed.",
            ) {
                SettingsRow(
                    icon = Icons.Rounded.BookmarkBorder,
                    title = "Continue Watching Shelf",
                    subtitle = "Show recently started titles near the top of Home",
                    trailing = {
                        IosSwitch(
                            checked = showContinueWatching,
                            onCheckedChange = WatchStore::setShowContinueWatching,
                        )
                    },
                    onClick = { WatchStore.setShowContinueWatching(!showContinueWatching) },
                )

                RowDivider()

                SettingsRow(
                    icon = Icons.Rounded.Recommend,
                    title = "Because You Watched",
                    subtitle = "Show tailored recommendations based on your watch history",
                    trailing = {
                        IosSwitch(
                            checked = showBecauseYouWatched,
                            onCheckedChange = WatchStore::setShowBecauseYouWatched,
                        )
                    },
                    onClick = { WatchStore.setShowBecauseYouWatched(!showBecauseYouWatched) },
                )
            }
        }

        item(key = "settings_display_cards") {
            SettingsGroup(
                header = "Cards & Detail Polish",
                footer = "Adjust poster shelf density, corner style, overlays, and detail backdrop wash.",
            ) {
                SettingsRow(
                    icon = Icons.Rounded.PhotoSizeSelectLarge,
                    title = "Poster Card Size",
                )
                SegmentedControl(
                    options = PosterCardSize.entries.map { it.label },
                    selectedIndex = PosterCardSize.entries.indexOf(posterCardSize).coerceAtLeast(0),
                    onSelect = { idx -> WatchStore.setPosterCardSize(PosterCardSize.entries[idx]) },
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                )

                RowDivider()

                SettingsRow(
                    icon = Icons.Rounded.RoundedCorner,
                    title = "Poster Corner Radius",
                )
                SegmentedControl(
                    options = PosterCornerStyle.entries.map { it.label },
                    selectedIndex = PosterCornerStyle.entries.indexOf(posterCornerStyle).coerceAtLeast(0),
                    onSelect = { idx -> WatchStore.setPosterCornerStyle(PosterCornerStyle.entries[idx]) },
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                )

                RowDivider()

                SettingsRow(
                    icon = Icons.Rounded.StarOutline,
                    title = "Rating Badges",
                    subtitle = "Show TMDB score rings on hero banners and posters",
                    trailing = {
                        IosSwitch(
                            checked = showRatingBadges,
                            onCheckedChange = WatchStore::setShowRatingBadges,
                        )
                    },
                    onClick = { WatchStore.setShowRatingBadges(!showRatingBadges) },
                )

                RowDivider()

                SettingsRow(
                    icon = Icons.Rounded.Subtitles,
                    title = "Poster Captions",
                    subtitle = "Show title and release year below poster cards",
                    trailing = {
                        IosSwitch(
                            checked = showPosterCaptions,
                            onCheckedChange = WatchStore::setShowPosterCaptions,
                        )
                    },
                    onClick = { WatchStore.setShowPosterCaptions(!showPosterCaptions) },
                )

                RowDivider()

                SettingsRow(
                    icon = Icons.Rounded.Gradient,
                    title = "Detail Mesh Backdrop",
                    subtitle = "Tint movie and TV detail pages with artwork colors",
                    trailing = {
                        IosSwitch(
                            checked = detailMeshBackdrop,
                            onCheckedChange = WatchStore::setDetailMeshBackdrop,
                        )
                    },
                    onClick = { WatchStore.setDetailMeshBackdrop(!detailMeshBackdrop) },
                )
            }
        }

        item(key = "settings_player") {
            SettingsGroup(
                header = "Player Customization",
                footer = "Swipe vertically along the left edge for brightness or right edge for volume while watching.",
            ) {
                SettingsRow(
                    icon = Icons.Rounded.TimerOff,
                    title = "Controls Auto-Hide",
                )
                SegmentedControl(
                    options = PlayerAutoHideMode.entries.map { it.label },
                    selectedIndex = PlayerAutoHideMode.entries.indexOf(playerAutoHideMode).coerceAtLeast(0),
                    onSelect = { idx -> WatchStore.setPlayerAutoHideMode(PlayerAutoHideMode.entries[idx]) },
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                )

                RowDivider()

                SettingsRow(
                    icon = Icons.Rounded.ScreenRotation,
                    title = "Default Orientation",
                )
                SegmentedControl(
                    options = PlayerOrientationMode.entries.map { it.label },
                    selectedIndex = PlayerOrientationMode.entries.indexOf(playerDefaultOrientation).coerceAtLeast(0),
                    onSelect = { idx -> WatchStore.setPlayerDefaultOrientation(PlayerOrientationMode.entries[idx]) },
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                )

                RowDivider()

                SettingsRow(
                    icon = Icons.Rounded.SwipeVertical,
                    title = "Brightness & Volume Gestures",
                    subtitle = "Edge vertical swipes adjust screen brightness and media volume",
                    trailing = {
                        IosSwitch(
                            checked = playerSwipeGestures,
                            onCheckedChange = WatchStore::setPlayerSwipeGestures,
                        )
                    },
                    onClick = { WatchStore.setPlayerSwipeGestures(!playerSwipeGestures) },
                )
            }
        }

        item(key = "settings_servers") {
            SettingsGroup(
                header = "Default Streaming Server",
                footer = "Selected server is used automatically when you tap Watch Now.",
            ) {
                Column(modifier = Modifier.padding(ROW_INSET)) {
                    ServerSourceSection(
                        title = "Movies & TV Embed Source",
                        options = servers.map { it.name to it.label },
                        selectedId = preferredServer,
                        onSelect = WatchStore::setPreferredServer,
                    )
                    if (activeAnimeServers.isNotEmpty()) {
                        Spacer(Modifier.height(16.dp))
                        RowDivider()
                        Spacer(Modifier.height(14.dp))
                        ServerSourceSection(
                            title = "Anime Provider (AniList)",
                            options = activeAnimeServers.map { it.id to it.label },
                            selectedId = preferredAnimeServer,
                            onSelect = WatchStore::setPreferredAnimeServer,
                        )
                    }
                }
            }
        }

        item(key = "settings_data") {
            SettingsGroup(
                header = "History & Cache",
                footer = statusNotice,
            ) {
                SettingsRow(
                    icon = Icons.Rounded.DeleteOutline,
                    title = "Clear Continue Watching",
                    subtitle = "${continueCount.size} saved title(s)",
                    enabled = continueCount.isNotEmpty(),
                    onClick = {
                        WatchStore.clearContinueWatching()
                        statusNotice = "Cleared Continue Watching history."
                    },
                )
                RowDivider()
                SettingsRow(
                    icon = Icons.Rounded.DeleteOutline,
                    title = "Clear Search History",
                    subtitle = "${searchCount.size} recent search(es)",
                    enabled = searchCount.isNotEmpty(),
                    onClick = {
                        WatchStore.clearSearchHistory()
                        statusNotice = "Cleared search history."
                    },
                )
            }
        }

        item(key = "settings_update") {
            val isChecking = updateStatus is AppUpdateChecker.CheckStatus.Checking
            val checkSubtitle = when (val st = updateStatus) {
                AppUpdateChecker.CheckStatus.Checking -> "Checking GitHub Releases…"
                is AppUpdateChecker.CheckStatus.UpToDate -> "Up to date (v${st.latestVersion})"
                is AppUpdateChecker.CheckStatus.UpdateAvailable -> "Update available: v${st.info.version}"
                is AppUpdateChecker.CheckStatus.Failed -> st.message
                AppUpdateChecker.CheckStatus.Idle -> "Check GitHub Releases for newer versions"
            }
            SettingsGroup(
                header = "Software Update",
                footer = "Installed: v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
            ) {
                SettingsRow(
                    icon = Icons.Rounded.Refresh,
                    title = "Check for Updates",
                    subtitle = checkSubtitle,
                    enabled = !isChecking,
                    onClick = { scope.launch { AppUpdateChecker.check(force = true) } },
                )
                updateAvailable?.let { info ->
                    RowDivider()
                    val actionTitle = when (val dl = updateDownload) {
                        is AppUpdateChecker.DownloadState.Downloading ->
                            "Downloading v${info.version} (${(dl.fraction * 100f).toInt().coerceIn(0, 100)}%)"
                        is AppUpdateChecker.DownloadState.Ready ->
                            "Install Update · v${info.version}"
                        else -> "Update Available · v${info.version}"
                    }
                    SettingsRow(
                        icon = Icons.Rounded.Upgrade,
                        title = actionTitle,
                        subtitle = "Tap to view release notes and update",
                        onClick = onOpenUpdateDialog,
                    )
                }
            }
        }

        item(key = "settings_about") {
            Text(
                text = "ONEFLIX • v${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = GROUP_INSET + 4.dp, vertical = 20.dp),
            )
        }
    }

    if (showPerformanceConfirmation) {
        AlertDialog(
            onDismissRequest = { showPerformanceConfirmation = false },
            title = { Text(stringResource(R.string.enable_high_performance_title)) },
            text = { Text(stringResource(R.string.enable_high_performance_confirmation)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPerformanceConfirmation = false
                        AppSettings.setHighPerformanceMode(true)
                    },
                ) {
                    Text(stringResource(R.string.enable))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPerformanceConfirmation = false }) {
                    Text(stringResource(R.string.not_yet))
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ServerSourceSection(
    title: String,
    options: List<Pair<String, String>>,
    selectedId: String?,
    onSelect: (String) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Movie,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
    Spacer(Modifier.height(12.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (id, label) ->
            val selected = id == selectedId
            val pillShape = RoundedCornerShape(percent = 50)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(pillShape)
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                    )
                    .border(
                        0.7.dp,
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        pillShape,
                    )
                    .clickable { onSelect(id) }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(14.dp),
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}
