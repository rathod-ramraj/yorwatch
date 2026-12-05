package com.music.ONEFLIX.stream.ui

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.ONEFLIX.stream.data.WatchStore
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.music.ONEFLIX.data.model.UiState
import com.music.ONEFLIX.stream.data.CategoryCardData
import com.music.ONEFLIX.stream.data.CollectionDestination
import com.music.ONEFLIX.stream.data.ContinueWatchingEntry
import com.music.ONEFLIX.stream.data.FeedKind
import com.music.ONEFLIX.stream.data.MediaItem
import com.music.ONEFLIX.stream.data.MyListEntry
import com.music.ONEFLIX.stream.data.SearchMultiItem
import com.music.ONEFLIX.stream.data.StreamCatalog
import com.music.ONEFLIX.stream.data.TmdbClient
import com.music.ONEFLIX.ui.components.MessageState
import com.music.ONEFLIX.ui.components.PAGE_GUTTER
import com.music.ONEFLIX.ui.components.PillSegmentedControl
import com.music.ONEFLIX.ui.components.PullToRefresh
import com.music.ONEFLIX.ui.components.ShimmerBox
import com.music.ONEFLIX.ui.components.lightweightLiquidGlass
import com.music.ONEFLIX.ui.components.thumbnailBorder
import kotlinx.coroutines.flow.distinctUntilChanged

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StreamHomeScreen(
    state: UiState<HomeFeedData>,
    continueWatching: List<ContinueWatchingEntry>,
    listState: LazyListState,
    refreshing: Boolean,
    pullState: PullToRefreshState,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onItemClick: (MediaItem) -> Unit,
    onHeroPlay: (MediaItem) -> Unit,
    onContinuePlay: (ContinueWatchingEntry) -> Unit,
    onContinueDetail: (ContinueWatchingEntry) -> Unit,
    onContinueRemove: (ContinueWatchingEntry) -> Unit,
    onOpenCollection: (CollectionDestination) -> Unit,
    contentPadding: PaddingValues,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val viewportHeight = maxHeight
        val showContinueWatching by WatchStore.showContinueWatching.collectAsStateWithLifecycle()
        val showBecauseYouWatched by WatchStore.showBecauseYouWatched.collectAsStateWithLifecycle()
        PullToRefresh(
            refreshing = refreshing,
            onRefresh = onRefresh,
            state = pullState,
        ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                top = 0.dp,
                bottom = contentPadding.calculateBottomPadding(),
            ),
            modifier = Modifier.fillMaxSize(),
        ) {
            when (state) {
                UiState.Loading -> item { StreamHomeSkeleton() }
                is UiState.Error -> item {
                    Box(Modifier.padding(top = contentPadding.calculateTopPadding())) {
                        MessageState(
                            message = state.message,
                            actionLabel = "Retry",
                            onAction = onRetry,
                        )
                    }
                }
                is UiState.Success -> {
                    val data = state.data
                    val newOnOneFlix = (data.popularMovies + data.popularTv)
                        .distinctBy { it.resolvedMediaType to it.id }
                        .sortedByDescending { it.displayDate.orEmpty() }
                        .take(20)
                    item(key = "home_hero") {
                        HomeFeaturedCarousel(
                            items = data.heroItems,
                            onPlayClick = onHeroPlay,
                            onInfoClick = onItemClick,
                            modifier = Modifier.padding(top = contentPadding.calculateTopPadding()),
                            fullScreenHeight = viewportHeight,
                            homePosterOverlay = true,
                        )
                    }
                    if (showContinueWatching && continueWatching.isNotEmpty()) {
                        item(key = "home_continue") {
                            ContinueWatchingShelf(
                                items = continueWatching,
                                onPlayClick = onContinuePlay,
                                onDetailClick = onContinueDetail,
                                onRemoveClick = onContinueRemove,
                            )
                        }
                    }
                    if (showBecauseYouWatched && data.personalized.isNotEmpty()) {
                        item(key = "home_personalized") {
                            MediaPosterShelf(
                                title = "Because You Watched",
                                items = data.personalized,
                                onItemClick = onItemClick,
                            )
                        }
                    }
                    item(key = "home_new_on_oneflix") {
                        MediaPosterShelf(
                            title = "New on OneFlix",
                            items = newOnOneFlix,
                            onItemClick = onItemClick,
                        )
                    }
                    item(key = "home_trending") {
                        MediaPosterShelf(
                            title = "Trending Now",
                            items = data.trendingNow,
                            onItemClick = onItemClick,
                            onSeeAll = {
                                onOpenCollection(CollectionDestination.Feed(FeedKind.TRENDING_ALL, "Trending Now"))
                            },
                        )
                    }
                    item(key = "home_pop_movies") {
                        MediaPosterShelf(
                            title = "Popular Movies",
                            items = data.popularMovies,
                            onItemClick = onItemClick,
                            onSeeAll = {
                                onOpenCollection(CollectionDestination.Feed(FeedKind.POPULAR_MOVIES, "Popular Movies"))
                            },
                        )
                    }
                    item(key = "home_top10_movies") {
                        Top10PosterShelf(
                            title = "Top 10 Movies Today",
                            items = data.popularMovies,
                            onItemClick = onItemClick,
                        )
                    }
                    item(key = "home_top_movies") {
                        MediaPosterShelf(
                            title = "Top Rated Movies",
                            items = data.topRatedMovies,
                            onItemClick = onItemClick,
                            onSeeAll = {
                                onOpenCollection(CollectionDestination.Feed(FeedKind.TOP_RATED_MOVIES, "Top Rated Movies"))
                            },
                        )
                    }
                    item(key = "home_pop_tv") {
                        MediaPosterShelf(
                            title = "Popular TV Shows",
                            items = data.popularTv,
                            onItemClick = onItemClick,
                            onSeeAll = {
                                onOpenCollection(CollectionDestination.Feed(FeedKind.POPULAR_TV, "Popular TV Shows"))
                            },
                        )
                    }
                    item(key = "home_top10_tv") {
                        Top10PosterShelf(
                            title = "Top 10 TV Shows Today",
                            items = data.popularTv,
                            onItemClick = onItemClick,
                        )
                    }
                    item(key = "home_top_tv") {
                        MediaPosterShelf(
                            title = "Top Rated TV Shows",
                            items = data.topRatedTv,
                            onItemClick = onItemClick,
                            onSeeAll = {
                                onOpenCollection(CollectionDestination.Feed(FeedKind.TOP_RATED_TV, "Top Rated TV Shows"))
                            },
                        )
                    }
                    item(key = "home_studios") {
                        StudioShelfRow(
                            title = "Movie Studios",
                            studios = StreamCatalog.movieStudios,
                            onStudioClick = { studio ->
                                onOpenCollection(CollectionDestination.StudioOrNetwork(studio.id, studio.name))
                            },
                        )
                    }
                    item(key = "home_networks") {
                        StudioShelfRow(
                            title = "TV Networks",
                            studios = StreamCatalog.tvNetworks,
                            onStudioClick = { net ->
                                onOpenCollection(CollectionDestination.StudioOrNetwork(net.id, net.name))
                            },
                        )
                    }
                    item(key = "home_action") {
                        MediaPosterShelf(
                            title = "Action & Adventure",
                            items = data.actionMovies,
                            onItemClick = onItemClick,
                            onSeeAll = {
                                onOpenCollection(CollectionDestination.Genre(28, "Action", "movie"))
                            },
                        )
                    }
                    item(key = "home_comedy") {
                        MediaPosterShelf(
                            title = "Comedy",
                            items = data.comedyMovies,
                            onItemClick = onItemClick,
                            onSeeAll = {
                                onOpenCollection(CollectionDestination.Genre(35, "Comedy", "movie"))
                            },
                        )
                    }
                    item(key = "home_drama") {
                        MediaPosterShelf(
                            title = "Drama",
                            items = data.dramaMovies,
                            onItemClick = onItemClick,
                            onSeeAll = {
                                onOpenCollection(CollectionDestination.Genre(18, "Drama", "movie"))
                            },
                        )
                    }
                    item(key = "home_scifi") {
                        MediaPosterShelf(
                            title = "Sci-Fi",
                            items = data.sciFiMovies,
                            onItemClick = onItemClick,
                            onSeeAll = {
                                onOpenCollection(CollectionDestination.Genre(878, "Sci-Fi", "movie"))
                            },
                        )
                    }
                    item(key = "home_horror") {
                        MediaPosterShelf(
                            title = "Horror",
                            items = data.horrorMovies,
                            onItemClick = onItemClick,
                            onSeeAll = {
                                onOpenCollection(CollectionDestination.Genre(27, "Horror", "movie"))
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
@OptIn(ExperimentalMaterial3Api::class)
fun StreamMoviesScreen(
    state: UiState<MoviesFeedData>,
    selectedGenreId: Int?,
    filteredItems: List<MediaItem>,
    loadingFiltered: Boolean,
    listState: LazyListState,
    refreshing: Boolean,
    pullState: PullToRefreshState,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onSelectGenre: (Int?) -> Unit,
    onLoadMoreFiltered: () -> Unit,
    onItemClick: (MediaItem) -> Unit,
    onHeroPlay: (MediaItem) -> Unit,
    onOpenCollection: (CollectionDestination) -> Unit,
    contentPadding: PaddingValues,
) {
    LaunchedEffect(listState, selectedGenreId, filteredItems.size) {
        if (selectedGenreId == null) return@LaunchedEffect
        snapshotFlow {
            val layout = listState.layoutInfo
            (layout.visibleItemsInfo.lastOrNull()?.index ?: 0) >= (layout.totalItemsCount - 2)
        }.distinctUntilChanged().collect { nearEnd ->
            if (nearEnd) onLoadMoreFiltered()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val viewportHeight = maxHeight
        val showContinueWatching by WatchStore.showContinueWatching.collectAsStateWithLifecycle()
        val showBecauseYouWatched by WatchStore.showBecauseYouWatched.collectAsStateWithLifecycle()
        PullToRefresh(refreshing = refreshing, onRefresh = onRefresh, state = pullState) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = 0.dp, bottom = contentPadding.calculateBottomPadding()),
            modifier = Modifier.fillMaxSize(),
        ) {
            when (state) {
                UiState.Loading -> item { StreamHomeSkeleton() }
                is UiState.Error -> item {
                    Box(Modifier.padding(top = contentPadding.calculateTopPadding())) {
                        MessageState(state.message, actionLabel = "Retry", onAction = onRetry)
                    }
                }
                is UiState.Success -> {
                    val data = state.data
                    item(key = "movies_hero") {
                        HomeFeaturedCarousel(
                            items = data.heroItems,
                            onPlayClick = onHeroPlay,
                            onInfoClick = onItemClick,
                            modifier = Modifier.padding(top = contentPadding.calculateTopPadding()),
                            fullScreenHeight = viewportHeight,
                        )
                    }
                    item(key = "movies_genre_bar") {
                        GenreFilterBar(
                            genres = StreamCatalog.movieGenres,
                            selectedGenreId = selectedGenreId,
                            onSelect = onSelectGenre,
                        )
                    }
                    if (selectedGenreId != null) {
                        val genreName = StreamCatalog.genreNameFor(selectedGenreId) ?: "Movies"
                        item(key = "movies_filtered_header") {
                            StreamSectionHeader(title = "$genreName Movies")
                        }
                        if (loadingFiltered && filteredItems.isEmpty()) {
                            item {
                                Box(Modifier.padding(PAGE_GUTTER)) {
                                    ShimmerBox(Modifier.fillMaxWidth().height(220.dp))
                                }
                            }
                        } else {
                            item(key = "movies_filtered_grid") {
                                MediaGridChunkedRows(
                                    items = filteredItems,
                                    onItemClick = onItemClick,
                                )
                            }
                        }
                    } else {
                        item(key = "movies_top10") {
                            Top10PosterShelf("Top 10 Movies Today", data.popular, onItemClick)
                        }
                        item(key = "movies_now_playing") {
                            MediaPosterShelf(
                                title = "Now Playing",
                                items = data.nowPlaying,
                                onItemClick = onItemClick,
                                onSeeAll = {
                                    onOpenCollection(CollectionDestination.Feed(FeedKind.NOW_PLAYING_MOVIES, "Now Playing"))
                                },
                            )
                        }
                        item(key = "movies_popular") {
                            MediaPosterShelf(
                                title = "Popular Movies",
                                items = data.popular,
                                onItemClick = onItemClick,
                                onSeeAll = {
                                    onOpenCollection(CollectionDestination.Feed(FeedKind.POPULAR_MOVIES, "Popular Movies"))
                                },
                            )
                        }
                        item(key = "movies_top_rated") {
                            MediaPosterShelf(
                                title = "Top Rated Movies",
                                items = data.topRated,
                                onItemClick = onItemClick,
                                onSeeAll = {
                                    onOpenCollection(CollectionDestination.Feed(FeedKind.TOP_RATED_MOVIES, "Top Rated Movies"))
                                },
                            )
                        }
                        item(key = "movies_upcoming") {
                            MediaPosterShelf(
                                title = "Upcoming",
                                items = data.upcoming,
                                onItemClick = onItemClick,
                                onSeeAll = {
                                    onOpenCollection(CollectionDestination.Feed(FeedKind.UPCOMING_MOVIES, "Upcoming Movies"))
                                },
                            )
                        }
                        item(key = "movies_studios") {
                            StudioShelfRow(
                                title = "Studios",
                                studios = StreamCatalog.movieStudios,
                                onStudioClick = { studio ->
                                    onOpenCollection(CollectionDestination.StudioOrNetwork(studio.id, studio.name))
                                },
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StreamTvScreen(
    state: UiState<TvFeedData>,
    selectedGenreId: Int?,
    filteredItems: List<MediaItem>,
    loadingFiltered: Boolean,
    listState: LazyListState,
    refreshing: Boolean,
    pullState: PullToRefreshState,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onSelectGenre: (Int?) -> Unit,
    onLoadMoreFiltered: () -> Unit,
    onItemClick: (MediaItem) -> Unit,
    onHeroPlay: (MediaItem) -> Unit,
    onOpenCollection: (CollectionDestination) -> Unit,
    contentPadding: PaddingValues,
) {
    LaunchedEffect(listState, selectedGenreId, filteredItems.size) {
        if (selectedGenreId == null) return@LaunchedEffect
        snapshotFlow {
            val layout = listState.layoutInfo
            (layout.visibleItemsInfo.lastOrNull()?.index ?: 0) >= (layout.totalItemsCount - 2)
        }.distinctUntilChanged().collect { nearEnd ->
            if (nearEnd) onLoadMoreFiltered()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val viewportHeight = maxHeight
        val showContinueWatching by WatchStore.showContinueWatching.collectAsStateWithLifecycle()
        val showBecauseYouWatched by WatchStore.showBecauseYouWatched.collectAsStateWithLifecycle()
        PullToRefresh(refreshing = refreshing, onRefresh = onRefresh, state = pullState) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = 0.dp, bottom = contentPadding.calculateBottomPadding()),
            modifier = Modifier.fillMaxSize(),
        ) {
            when (state) {
                UiState.Loading -> item { StreamHomeSkeleton() }
                is UiState.Error -> item {
                    Box(Modifier.padding(top = contentPadding.calculateTopPadding())) {
                        MessageState(state.message, actionLabel = "Retry", onAction = onRetry)
                    }
                }
                is UiState.Success -> {
                    val data = state.data
                    item(key = "tv_hero") {
                        HomeFeaturedCarousel(
                            items = data.heroItems,
                            onPlayClick = onHeroPlay,
                            onInfoClick = onItemClick,
                            modifier = Modifier.padding(top = contentPadding.calculateTopPadding()),
                            fullScreenHeight = viewportHeight,
                        )
                    }
                    item(key = "tv_genre_bar") {
                        GenreFilterBar(
                            genres = StreamCatalog.tvGenres,
                            selectedGenreId = selectedGenreId,
                            onSelect = onSelectGenre,
                        )
                    }
                    if (selectedGenreId != null) {
                        val genreName = StreamCatalog.genreNameFor(selectedGenreId) ?: "TV Shows"
                        item(key = "tv_filtered_header") {
                            StreamSectionHeader(title = "$genreName Series")
                        }
                        if (loadingFiltered && filteredItems.isEmpty()) {
                            item {
                                Box(Modifier.padding(PAGE_GUTTER)) {
                                    ShimmerBox(Modifier.fillMaxWidth().height(220.dp))
                                }
                            }
                        } else {
                            item(key = "tv_filtered_grid") {
                                MediaGridChunkedRows(
                                    items = filteredItems,
                                    onItemClick = onItemClick,
                                )
                            }
                        }
                    } else {
                        item(key = "tv_top10") {
                            Top10PosterShelf("Top 10 TV Shows Today", data.popular, onItemClick)
                        }
                        item(key = "tv_airing_today") {
                            MediaPosterShelf(
                                title = "Airing Today",
                                items = data.airingToday,
                                onItemClick = onItemClick,
                                onSeeAll = {
                                    onOpenCollection(CollectionDestination.Feed(FeedKind.AIRING_TODAY_TV, "Airing Today"))
                                },
                            )
                        }
                        item(key = "tv_on_air") {
                            MediaPosterShelf(
                                title = "On The Air",
                                items = data.onTheAir,
                                onItemClick = onItemClick,
                                onSeeAll = {
                                    onOpenCollection(CollectionDestination.Feed(FeedKind.ON_THE_AIR_TV, "On The Air"))
                                },
                            )
                        }
                        item(key = "tv_popular") {
                            MediaPosterShelf(
                                title = "Popular TV Shows",
                                items = data.popular,
                                onItemClick = onItemClick,
                                onSeeAll = {
                                    onOpenCollection(CollectionDestination.Feed(FeedKind.POPULAR_TV, "Popular TV Shows"))
                                },
                            )
                        }
                        item(key = "tv_top_rated") {
                            MediaPosterShelf(
                                title = "Top Rated TV Shows",
                                items = data.topRated,
                                onItemClick = onItemClick,
                                onSeeAll = {
                                    onOpenCollection(CollectionDestination.Feed(FeedKind.TOP_RATED_TV, "Top Rated TV Shows"))
                                },
                            )
                        }
                        item(key = "tv_networks") {
                            StudioShelfRow(
                                title = "TV Networks",
                                studios = StreamCatalog.tvNetworks,
                                onStudioClick = { net ->
                                    onOpenCollection(CollectionDestination.StudioOrNetwork(net.id, net.name))
                                },
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StreamAnimeScreen(
    state: UiState<AnimeFeedData>,
    listState: LazyListState,
    refreshing: Boolean,
    pullState: PullToRefreshState,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onItemClick: (MediaItem) -> Unit,
    onHeroPlay: (MediaItem) -> Unit,
    onOpenCollection: (CollectionDestination) -> Unit,
    contentPadding: PaddingValues,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val viewportHeight = maxHeight
        PullToRefresh(refreshing = refreshing, onRefresh = onRefresh, state = pullState) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding()),
                modifier = Modifier.fillMaxSize(),
            ) {
                when (state) {
                    UiState.Loading -> item {
                        Box(Modifier.padding(top = contentPadding.calculateTopPadding())) {
                            StreamHomeSkeleton()
                        }
                    }

                    is UiState.Error -> item {
                        Box(Modifier.padding(top = contentPadding.calculateTopPadding())) {
                            MessageState(state.message, actionLabel = "Retry", onAction = onRetry)
                        }
                    }

                    is UiState.Success -> {
                        val data = state.data
                        item(key = "anime_hero") {
                            HomeFeaturedCarousel(
                                items = data.heroItems,
                                onPlayClick = onHeroPlay,
                                onInfoClick = onItemClick,
                                modifier = Modifier.padding(top = contentPadding.calculateTopPadding()),
                                fullScreenHeight = viewportHeight,
                            )
                        }
                        item(key = "anime_top10") {
                            Top10PosterShelf(
                                "Top Anime Today",
                                (data.series + data.movies)
                                    .distinctBy { it.id to it.resolvedMediaType }
                                    .sortedByDescending { it.popularity },
                                onItemClick,
                            )
                        }
                        item(key = "anime_series") {
                            MediaPosterShelf(
                                title = "Popular Anime Series",
                                items = data.series,
                                onItemClick = onItemClick,
                                onSeeAll = {
                                    onOpenCollection(CollectionDestination.Genre(16, "Anime Series", "tv"))
                                },
                            )
                        }
                        item(key = "anime_movies") {
                            MediaPosterShelf(
                                title = "Anime Movies",
                                items = data.movies,
                                onItemClick = onItemClick,
                                onSeeAll = {
                                    onOpenCollection(CollectionDestination.Genre(16, "Anime Movies", "movie"))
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
fun StreamCategoriesScreen(
    listState: LazyListState,
    onCategoryClick: (CategoryCardData) -> Unit,
    contentPadding: PaddingValues,
) {
    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "cat_title") {
            Column(
                modifier = Modifier.padding(horizontal = PAGE_GUTTER, vertical = 8.dp),
            ) {
                Text(
                    text = "Categories",
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Studios, languages, genres and curated lanes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
            }
        }
        item(key = "cat_browse") {
            CategoryShelfRow("Browse", StreamCatalog.browseCategories, onCategoryClick)
        }
        item(key = "cat_studios") {
            CategoryShelfRow("Studios & Networks", StreamCatalog.studioCategories, onCategoryClick)
        }
        item(key = "cat_languages") {
            CategoryShelfRow("Popular Languages", StreamCatalog.languageCategories, onCategoryClick)
        }
        item(key = "cat_genres") {
            CategoryShelfRow("Popular Genres", StreamCatalog.genreCategories, onCategoryClick)
        }
    }
}

@Composable
fun StreamMyListScreen(
    watchlist: List<MyListEntry>,
    favorites: List<MyListEntry>,
    continueWatching: List<ContinueWatchingEntry>,
    listState: LazyListState,
    onItemClick: (MediaItem) -> Unit,
    onContinuePlay: (ContinueWatchingEntry) -> Unit,
    onContinueDetail: (ContinueWatchingEntry) -> Unit,
    onContinueRemove: (ContinueWatchingEntry) -> Unit,
    contentPadding: PaddingValues,
) {
    var segment by rememberSaveable { mutableIntStateOf(0) }
    val options = remember { listOf("All", "Watchlist", "Favorites") }

    val displayedItems = remember(segment, watchlist, favorites) {
        when (segment) {
            1 -> watchlist.map { it.toMediaItem() }
            2 -> favorites.map { it.toMediaItem() }
            else -> (watchlist + favorites)
                .distinctBy { it.mediaType to it.id }
                .map { it.toMediaItem() }
        }
    }

    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "mylist_header") {
            Column(
                modifier = Modifier.padding(horizontal = PAGE_GUTTER, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "My List",
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                PillSegmentedControl(
                    options = options,
                    selectedIndex = segment,
                    onSelect = { segment = it },
                )
            }
        }
        if (continueWatching.isNotEmpty() && segment == 0) {
            item(key = "mylist_cw") {
                ContinueWatchingShelf(
                    items = continueWatching,
                    onPlayClick = onContinuePlay,
                    onDetailClick = onContinueDetail,
                    onRemoveClick = onContinueRemove,
                )
            }
        }
        if (displayedItems.isEmpty()) {
            item(key = "mylist_empty") {
                MessageState(
                    message = when (segment) {
                        1 -> "Your Watchlist is empty. Tap + on any movie or TV show to save it here."
                        2 -> "No Favorites yet. Tap the heart on titles you love."
                        else -> "Nothing saved yet. Add movies and TV shows to Watchlist or Favorites."
                    },
                )
            }
        } else {
            item(key = "mylist_count") {
                StreamSectionHeader(
                    title = options[segment],
                    subtitle = "${displayedItems.size} title${if (displayedItems.size == 1) "" else "s"}",
                )
            }
            item(key = "mylist_grid") {
                MediaGridChunkedRows(
                    items = displayedItems,
                    onItemClick = onItemClick,
                )
            }
        }
    }
}

@Composable
fun StreamSearchScreen(
    query: String,
    results: UiState<List<SearchMultiItem>>?,
    history: List<String>,
    listState: LazyListState,
    onHistoryClick: (String) -> Unit,
    onHistoryRemove: (String) -> Unit,
    onHistoryClear: () -> Unit,
    onMediaClick: (MediaItem) -> Unit,
    onPersonClick: (Int) -> Unit,
    contentPadding: PaddingValues,
) {
    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        modifier = Modifier.fillMaxSize(),
    ) {
        if (query.isBlank() && results == null) {
            if (history.isNotEmpty()) {
                item(key = "search_hist_hdr") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = PAGE_GUTTER, vertical = 10.dp),
                    ) {
                        Text(
                            text = "Recent Searches",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "Clear",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onHistoryClear)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
                items(history, key = { "hist_$it" }) { term ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onHistoryClick(term) }
                            .padding(horizontal = PAGE_GUTTER, vertical = 10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = term,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = { onHistoryRemove(term) },
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            } else {
                item(key = "search_empty_prompt") {
                    MessageState("Search movies, TV shows, anime, or actors.")
                }
            }
        } else {
            when (results) {
                null, UiState.Loading -> item {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(PAGE_GUTTER),
                    ) {
                        repeat(4) {
                            ShimmerBox(Modifier.fillMaxWidth().height(92.dp), RoundedCornerShape(14.dp))
                        }
                    }
                }
                is UiState.Error -> item {
                    MessageState(results.message)
                }
                is UiState.Success -> {
                    val items = results.data
                    val media = items.filter { it.mediaType == "movie" || it.mediaType == "tv" }
                    val people = items.filter { it.mediaType == "person" }
                    if (media.isEmpty() && people.isEmpty()) {
                        item { MessageState("No results found for \"$query\"") }
                    } else {
                        if (people.isNotEmpty()) {
                            item(key = "search_people_hdr") {
                                StreamSectionHeader(title = "Cast & Crew")
                            }
                            item(key = "search_people_row") {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    items(people, key = { "person_${it.id}" }) { person ->
                                        val cardShape = RoundedCornerShape(12.dp)
                                        Column(
                                            horizontalAlignment = Alignment.Start,
                                            modifier = Modifier
                                                .width(86.dp)
                                                .clickable { onPersonClick(person.id) },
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
                                                if (!person.profilePath.isNullOrBlank()) {
                                                    AsyncImage(
                                                        model = TmdbClient.imageUrl(person.profilePath, "w185"),
                                                        contentDescription = person.displayTitle,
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
                                                text = person.displayTitle,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onBackground,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (media.isNotEmpty()) {
                            item(key = "search_media_hdr") {
                                StreamSectionHeader(title = "Movies, TV Shows & Anime")
                            }
                            item(key = "search_media_grid") {
                                MediaGridChunkedRows(
                                    items = media.map { it.toMediaItem() },
                                    onItemClick = onMediaClick,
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
fun StreamCollectionScreen(
    state: CollectionState,
    gridState: LazyGridState,
    onLoadMore: () -> Unit,
    onItemClick: (MediaItem) -> Unit,
    contentPadding: PaddingValues,
) {
    LaunchedEffect(gridState, state.items.size, state.isLoading) {
        snapshotFlow {
            val layout = gridState.layoutInfo
            (layout.visibleItemsInfo.lastOrNull()?.index ?: 0) >= (layout.totalItemsCount - 4)
        }.distinctUntilChanged().collect { nearEnd ->
            if (nearEnd) onLoadMore()
        }
    }

    val title = when (val d = state.destination) {
        is CollectionDestination.Genre -> d.name
        is CollectionDestination.StudioOrNetwork -> d.name
        is CollectionDestination.Language -> d.name
        is CollectionDestination.Feed -> d.name
        is CollectionDestination.SearchQuery -> d.name
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val cols = if (maxWidth >= 600.dp) 4 else 3
        LazyVerticalGrid(
            columns = GridCells.Fixed(cols),
            state = gridState,
            contentPadding = PaddingValues(
                start = PAGE_GUTTER,
                end = PAGE_GUTTER,
                top = contentPadding.calculateTopPadding(),
                bottom = contentPadding.calculateBottomPadding(),
            ),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(span = { GridItemSpan(cols) }) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            when {
                state.isLoading -> {
                    items(9) {
                        ShimmerBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(2f / 3f),
                            shape = RoundedCornerShape(14.dp),
                        )
                    }
                }
                state.error != null && state.items.isEmpty() -> {
                    item(span = { GridItemSpan(cols) }) {
                        MessageState(state.error)
                    }
                }
                state.items.isEmpty() -> {
                    item(span = { GridItemSpan(cols) }) {
                        MessageState("No titles available.")
                    }
                }
                else -> {
                    items(state.items, key = { "${it.resolvedMediaType}_${it.id}" }) { item ->
                        PosterCard(
                            item = item,
                            onClick = { onItemClick(item) },
                        )
                    }
                    if (state.isLoadingMore) {
                        items(3, key = { "shimmer_$it" }) {
                            ShimmerBox(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(2f / 3f),
                                shape = RoundedCornerShape(14.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
