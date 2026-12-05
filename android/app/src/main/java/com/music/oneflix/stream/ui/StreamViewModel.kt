package com.music.ONEFLIX.stream.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.music.ONEFLIX.data.model.UiState
import com.music.ONEFLIX.stream.data.AniListClient
import com.music.ONEFLIX.stream.data.AnimeStreamingServer
import com.music.ONEFLIX.stream.data.CollectionDestination
import com.music.ONEFLIX.stream.data.ContinueWatchingEntry
import com.music.ONEFLIX.stream.data.EpisodeItem
import com.music.ONEFLIX.stream.data.FeedKind
import com.music.ONEFLIX.stream.data.MediaItem
import com.music.ONEFLIX.stream.data.MovieDetails
import com.music.ONEFLIX.stream.data.PersonDetails
import com.music.ONEFLIX.stream.data.SearchMultiItem
import com.music.ONEFLIX.stream.data.StreamingServer
import com.music.ONEFLIX.stream.data.TmdbClient
import com.music.ONEFLIX.stream.data.TvShowDetails
import com.music.ONEFLIX.stream.data.WatchProviderCountry
import com.music.ONEFLIX.stream.data.WatchStore
import com.music.ONEFLIX.stream.data.isAnimeEntry
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@Immutable
data class HomeFeedData(
    val heroItems: List<MediaItem> = emptyList(),
    val trendingNow: List<MediaItem> = emptyList(),
    val popularMovies: List<MediaItem> = emptyList(),
    val topRatedMovies: List<MediaItem> = emptyList(),
    val popularTv: List<MediaItem> = emptyList(),
    val topRatedTv: List<MediaItem> = emptyList(),
    val actionMovies: List<MediaItem> = emptyList(),
    val comedyMovies: List<MediaItem> = emptyList(),
    val dramaMovies: List<MediaItem> = emptyList(),
    val sciFiMovies: List<MediaItem> = emptyList(),
    val horrorMovies: List<MediaItem> = emptyList(),
    val personalized: List<MediaItem> = emptyList(),
)

@Immutable
data class MoviesFeedData(
    val heroItems: List<MediaItem> = emptyList(),
    val nowPlaying: List<MediaItem> = emptyList(),
    val popular: List<MediaItem> = emptyList(),
    val topRated: List<MediaItem> = emptyList(),
    val upcoming: List<MediaItem> = emptyList(),
)

@Immutable
data class TvFeedData(
    val heroItems: List<MediaItem> = emptyList(),
    val airingToday: List<MediaItem> = emptyList(),
    val onTheAir: List<MediaItem> = emptyList(),
    val popular: List<MediaItem> = emptyList(),
    val topRated: List<MediaItem> = emptyList(),
)

@Immutable
data class AnimeFeedData(
    val heroItems: List<MediaItem> = emptyList(),
    val series: List<MediaItem> = emptyList(),
    val movies: List<MediaItem> = emptyList(),
)

@Immutable
data class MediaDetailData(
    val mediaId: Int,
    val mediaType: String,
    val title: String,
    val tagline: String?,
    val overview: String,
    val posterPath: String?,
    val backdropPath: String?,
    val logoPath: String?,
    val voteAverage: Double,
    val voteCount: Int,
    val releaseDate: String?,
    val status: String,
    val runtime: Int?,
    val imdbId: String?,
    val genres: List<com.music.ONEFLIX.stream.data.Genre>,
    val movieDetails: MovieDetails? = null,
    val tvDetails: TvShowDetails? = null,
    val watchProviders: WatchProviderCountry? = null,
    val recommendations: List<MediaItem> = emptyList(),
    val isAnime: Boolean = false,
    val aniListId: Int? = null,
    val animeEpisodeOffsets: Map<Int, Int> = emptyMap(),
)

@Immutable
data class DetailStackEntry(
    val mediaId: Int,
    val mediaType: String,
    val initialTitle: String,
    val initialPosterPath: String?,
    val initialBackdropPath: String?,
    val state: UiState<MediaDetailData> = UiState.Loading,
    val isAnime: Boolean = false,
    val selectedSeason: Int = 1,
    val episodes: List<EpisodeItem> = emptyList(),
    val loadingEpisodes: Boolean = false,
)

@Immutable
data class CollectionState(
    val destination: CollectionDestination,
    val items: List<MediaItem> = emptyList(),
    val page: Int = 1,
    val totalPages: Int = 1,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val error: String? = null,
)

@Immutable
data class StreamPlayerRequest(
    val mediaId: Int,
    val mediaType: String,
    val title: String,
    val posterPath: String?,
    val backdropPath: String?,
    val imdbId: String?,
    val overview: String = "",
    val releaseDate: String? = null,
    val runtime: Int? = null,
    val voteAverage: Double = 0.0,
    val viewCount: Int? = null,
    val season: Int = 1,
    val episode: Int = 1,
    val server: StreamingServer? = null,
    val episodes: List<EpisodeItem> = emptyList(),
    val totalSeasons: Int = 1,
    val isTrailerOnly: Boolean = false,
    val trailerKey: String? = null,
    val isAnime: Boolean = false,
    val aniListId: Int? = null,
    val animeLanguage: String = "sub",
    val animeServer: AnimeStreamingServer? = null,
    val animeEpisodeOffsets: Map<Int, Int> = emptyMap(),
    val failedAnimeServerIds: Set<String> = emptySet(),
    val animeProviderError: String? = null,
)

class StreamViewModel : ViewModel() {

    private val _homeState = MutableStateFlow<UiState<HomeFeedData>>(UiState.Loading)
    val homeState: StateFlow<UiState<HomeFeedData>> = _homeState.asStateFlow()

    private val _moviesState = MutableStateFlow<UiState<MoviesFeedData>>(UiState.Loading)
    val moviesState: StateFlow<UiState<MoviesFeedData>> = _moviesState.asStateFlow()

    private val _tvState = MutableStateFlow<UiState<TvFeedData>>(UiState.Loading)
    val tvState: StateFlow<UiState<TvFeedData>> = _tvState.asStateFlow()

    private val _animeState = MutableStateFlow<UiState<AnimeFeedData>>(UiState.Loading)
    val animeState: StateFlow<UiState<AnimeFeedData>> = _animeState.asStateFlow()

    private val _refreshing = MutableStateFlow<Set<String>>(emptySet())
    val refreshing: StateFlow<Set<String>> = _refreshing.asStateFlow()

    // Genre filter states for Movies and TV Shows tabs
    private val _selectedMovieGenreId = MutableStateFlow<Int?>(null)
    val selectedMovieGenreId: StateFlow<Int?> = _selectedMovieGenreId.asStateFlow()

    private val _filteredMovies = MutableStateFlow<List<MediaItem>>(emptyList())
    val filteredMovies: StateFlow<List<MediaItem>> = _filteredMovies.asStateFlow()

    private val _loadingFilteredMovies = MutableStateFlow(false)
    val loadingFilteredMovies: StateFlow<Boolean> = _loadingFilteredMovies.asStateFlow()

    private var movieFilterPage = 1
    private var movieFilterTotalPages = 1

    private val _selectedTvGenreId = MutableStateFlow<Int?>(null)
    val selectedTvGenreId: StateFlow<Int?> = _selectedTvGenreId.asStateFlow()

    private val _filteredTv = MutableStateFlow<List<MediaItem>>(emptyList())
    val filteredTv: StateFlow<List<MediaItem>> = _filteredTv.asStateFlow()

    private val _loadingFilteredTv = MutableStateFlow(false)
    val loadingFilteredTv: StateFlow<Boolean> = _loadingFilteredTv.asStateFlow()

    private var tvFilterPage = 1
    private var tvFilterTotalPages = 1

    // Search
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<UiState<List<SearchMultiItem>>?>(null)
    val searchResults: StateFlow<UiState<List<SearchMultiItem>>?> = _searchResults.asStateFlow()

    private var searchJob: Job? = null
    private var searchRequestId = 0L

    // Detail stack
    private val _detailStack = MutableStateFlow<List<DetailStackEntry>>(emptyList())
    val detailStack: StateFlow<List<DetailStackEntry>> = _detailStack.asStateFlow()

    // Collection grid stack
    private val _collectionState = MutableStateFlow<CollectionState?>(null)
    val collectionState: StateFlow<CollectionState?> = _collectionState.asStateFlow()

    // Person bio modal
    private val _personDetails = MutableStateFlow<UiState<PersonDetails>?>(null)
    val personDetails: StateFlow<UiState<PersonDetails>?> = _personDetails.asStateFlow()

    // Fullscreen player
    private val _playerRequest = MutableStateFlow<StreamPlayerRequest?>(null)
    val playerRequest: StateFlow<StreamPlayerRequest?> = _playerRequest.asStateFlow()

    init {
        loadHome()
    }

    fun loadHome(isRefresh: Boolean = false) {
        viewModelScope.launch {
            if (isRefresh) _refreshing.value = _refreshing.value + "home"
            else if (_homeState.value !is UiState.Success) _homeState.value = UiState.Loading

            try {
                val data = coroutineScope {
                    val trendingAll = async { TmdbClient.getTrending("all", "day") }
                    val popMovies = async { TmdbClient.getPopularMovies() }
                    val topMovies = async { TmdbClient.getTopRatedMovies() }
                    val popTv = async { TmdbClient.getPopularTv() }
                    val topTv = async { TmdbClient.getTopRatedTv() }
                    val action = async { TmdbClient.discoverMovies(genreId = 28) }
                    val comedy = async { TmdbClient.discoverMovies(genreId = 35) }
                    val drama = async { TmdbClient.discoverMovies(genreId = 18) }
                    val scifi = async { TmdbClient.discoverMovies(genreId = 878) }
                    val horror = async { TmdbClient.discoverMovies(genreId = 27) }
                    val personalDeferred = async { loadPersonalized() }

                    val trending = trendingAll.await().results
                    val heroDeferred = async { enrichHeroLogos(trending.take(8)) }
                    HomeFeedData(
                        heroItems = heroDeferred.await(),
                        trendingNow = trending,
                        popularMovies = popMovies.await().results.map { it.copy(mediaType = "movie") },
                        topRatedMovies = topMovies.await().results.map { it.copy(mediaType = "movie") },
                        popularTv = popTv.await().results.map { it.copy(mediaType = "tv") },
                        topRatedTv = topTv.await().results.map { it.copy(mediaType = "tv") },
                        actionMovies = action.await().results,
                        comedyMovies = comedy.await().results,
                        dramaMovies = drama.await().results,
                        sciFiMovies = scifi.await().results,
                        horrorMovies = horror.await().results,
                        personalized = personalDeferred.await(),
                    )
                }
                _homeState.value = UiState.Success(data)
            } catch (e: Exception) {
                if (_homeState.value !is UiState.Success) {
                    _homeState.value = UiState.Error(e.message ?: "Failed to load Home")
                }
            } finally {
                _refreshing.value = _refreshing.value - "home"
            }
        }
    }

    private suspend fun enrichHeroLogos(items: List<MediaItem>): List<MediaItem> = coroutineScope {
        items.map { item ->
            async {
                if (!item.logoPath.isNullOrBlank()) {
                    item
                } else {
                    val logo = TmdbClient.getMediaLogoPath(item.resolvedMediaType, item.id)
                    if (logo != null) item.copy(logoPath = logo) else item
                }
            }
        }.map { it.await() }
    }

    private suspend fun loadPersonalized(): List<MediaItem> {
        val recent = WatchStore.continueWatching.value.take(3)
        if (recent.isEmpty()) return emptyList()
        val watchedIds = WatchStore.continueWatching.value.map { it.id }.toSet()
        return coroutineScope {
            recent.map { item ->
                async { TmdbClient.getRecommendations(item.mediaType, item.id) }
            }.flatMap { it.await() }
                .filter { it.id !in watchedIds && !it.posterPath.isNullOrBlank() }
                .distinctBy { it.id to it.resolvedMediaType }
                .take(20)
        }
    }

    fun ensureMoviesLoaded(isRefresh: Boolean = false) {
        if (!isRefresh && _moviesState.value is UiState.Success) return
        viewModelScope.launch {
            if (isRefresh) _refreshing.value = _refreshing.value + "movies"
            else if (_moviesState.value !is UiState.Success) _moviesState.value = UiState.Loading
            try {
                val data = coroutineScope {
                    val trending = async { TmdbClient.getTrending("movie", "day") }
                    val nowPlaying = async { TmdbClient.getNowPlayingMovies() }
                    val popular = async { TmdbClient.getPopularMovies() }
                    val topRated = async { TmdbClient.getTopRatedMovies() }
                    val upcoming = async { TmdbClient.getUpcomingMovies() }
                    val trendingMovies = trending.await().results.take(8).map { it.copy(mediaType = "movie") }
                    val heroDeferred = async { enrichHeroLogos(trendingMovies) }
                    MoviesFeedData(
                        heroItems = heroDeferred.await(),
                        nowPlaying = nowPlaying.await().results.map { it.copy(mediaType = "movie") },
                        popular = popular.await().results.map { it.copy(mediaType = "movie") },
                        topRated = topRated.await().results.map { it.copy(mediaType = "movie") },
                        upcoming = upcoming.await().results.map { it.copy(mediaType = "movie") },
                    )
                }
                _moviesState.value = UiState.Success(data)
            } catch (e: Exception) {
                if (_moviesState.value !is UiState.Success) {
                    _moviesState.value = UiState.Error(e.message ?: "Failed to load Movies")
                }
            } finally {
                _refreshing.value = _refreshing.value - "movies"
            }
        }
    }

    fun selectMovieGenre(genreId: Int?) {
        _selectedMovieGenreId.value = genreId
        if (genreId == null) {
            _filteredMovies.value = emptyList()
            return
        }
        viewModelScope.launch {
            _loadingFilteredMovies.value = true
            movieFilterPage = 1
            try {
                val res = TmdbClient.discoverMovies(genreId = genreId, page = 1)
                _filteredMovies.value = res.results
                movieFilterTotalPages = res.totalPages
            } finally {
                _loadingFilteredMovies.value = false
            }
        }
    }

    fun loadMoreFilteredMovies() {
        val genreId = _selectedMovieGenreId.value ?: return
        if (_loadingFilteredMovies.value || movieFilterPage >= movieFilterTotalPages) return
        viewModelScope.launch {
            _loadingFilteredMovies.value = true
            try {
                val nextPage = movieFilterPage + 1
                val res = TmdbClient.discoverMovies(genreId = genreId, page = nextPage)
                movieFilterPage = nextPage
                _filteredMovies.value = (_filteredMovies.value + res.results).distinctBy { it.id }
            } finally {
                _loadingFilteredMovies.value = false
            }
        }
    }

    fun ensureTvLoaded(isRefresh: Boolean = false) {
        if (!isRefresh && _tvState.value is UiState.Success) return
        viewModelScope.launch {
            if (isRefresh) _refreshing.value = _refreshing.value + "tv"
            else if (_tvState.value !is UiState.Success) _tvState.value = UiState.Loading
            try {
                val data = coroutineScope {
                    val trending = async { TmdbClient.getTrending("tv", "day") }
                    val airingToday = async { TmdbClient.getAiringTodayTv() }
                    val onTheAir = async { TmdbClient.getOnTheAirTv() }
                    val popular = async { TmdbClient.getPopularTv() }
                    val topRated = async { TmdbClient.getTopRatedTv() }
                    val trendingTv = trending.await().results.take(8).map { it.copy(mediaType = "tv") }
                    val heroDeferred = async { enrichHeroLogos(trendingTv) }
                    TvFeedData(
                        heroItems = heroDeferred.await(),
                        airingToday = airingToday.await().results.map { it.copy(mediaType = "tv") },
                        onTheAir = onTheAir.await().results.map { it.copy(mediaType = "tv") },
                        popular = popular.await().results.map { it.copy(mediaType = "tv") },
                        topRated = topRated.await().results.map { it.copy(mediaType = "tv") },
                    )
                }
                _tvState.value = UiState.Success(data)
            } catch (e: Exception) {
                if (_tvState.value !is UiState.Success) {
                    _tvState.value = UiState.Error(e.message ?: "Failed to load TV Shows")
                }
            } finally {
                _refreshing.value = _refreshing.value - "tv"
            }
        }
    }

    fun ensureAnimeLoaded(isRefresh: Boolean = false) {
        if (!isRefresh && _animeState.value is UiState.Success) return
        viewModelScope.launch {
            if (isRefresh) _refreshing.value = _refreshing.value + "anime"
            else if (_animeState.value !is UiState.Success) _animeState.value = UiState.Loading
            try {
                val data = coroutineScope {
                    val series = async { TmdbClient.discoverTv(genreId = 16, language = "ja") }
                    val movies = async { TmdbClient.discoverMovies(genreId = 16, language = "ja") }
                    val trendingSeries = async { TmdbClient.getTrending("tv", "day") }
                    val trendingMovies = async { TmdbClient.getTrending("movie", "day") }
                    val animeSeries = series.await().results.map { it.copy(mediaType = "tv", isAnime = true) }
                    val animeMovies = movies.await().results.map { it.copy(mediaType = "movie", isAnime = true) }
                    val trendingAnime = (trendingSeries.await().results.map { it.copy(mediaType = "tv") } +
                        trendingMovies.await().results.map { it.copy(mediaType = "movie") })
                        .filter { 16 in it.genreIds && it.originalLanguage == "ja" }
                        .map { it.copy(isAnime = true) }
                        .sortedByDescending { it.popularity }
                    val fallbackAnime = (animeSeries + animeMovies)
                        .filter { !it.posterPath.isNullOrBlank() || !it.backdropPath.isNullOrBlank() }
                        .sortedByDescending { it.popularity }
                    val heroItems = (trendingAnime + fallbackAnime)
                        .distinctBy { it.id to it.resolvedMediaType }
                        .take(8)
                    AnimeFeedData(
                        heroItems = enrichHeroLogos(heroItems),
                        series = animeSeries,
                        movies = animeMovies,
                    )
                }
                _animeState.value = UiState.Success(data)
            } catch (e: Exception) {
                if (_animeState.value !is UiState.Success) {
                    _animeState.value = UiState.Error(e.message ?: "Failed to load Anime")
                }
            } finally {
                _refreshing.value = _refreshing.value - "anime"
            }
        }
    }

    fun selectTvGenre(genreId: Int?) {
        _selectedTvGenreId.value = genreId
        if (genreId == null) {
            _filteredTv.value = emptyList()
            return
        }
        viewModelScope.launch {
            _loadingFilteredTv.value = true
            tvFilterPage = 1
            try {
                val res = TmdbClient.discoverTv(genreId = genreId, page = 1)
                _filteredTv.value = res.results
                tvFilterTotalPages = res.totalPages
            } finally {
                _loadingFilteredTv.value = false
            }
        }
    }

    fun loadMoreFilteredTv() {
        val genreId = _selectedTvGenreId.value ?: return
        if (_loadingFilteredTv.value || tvFilterPage >= tvFilterTotalPages) return
        viewModelScope.launch {
            _loadingFilteredTv.value = true
            try {
                val nextPage = tvFilterPage + 1
                val res = TmdbClient.discoverTv(genreId = genreId, page = nextPage)
                tvFilterPage = nextPage
                _filteredTv.value = (_filteredTv.value + res.results).distinctBy { it.id }
            } finally {
                _loadingFilteredTv.value = false
            }
        }
    }

    fun clearSearch() {
        searchRequestId++
        searchJob?.cancel()
        _searchQuery.value = ""
        _searchResults.value = null
    }

    fun onSearchQueryChange(newQuery: String) {
        _searchQuery.value = newQuery
        val token = ++searchRequestId
        searchJob?.cancel()
        val cleanQuery = newQuery.trim()
        if (cleanQuery.isEmpty()) {
            _searchResults.value = null
            return
        }
        _searchResults.value = UiState.Loading
        searchJob = viewModelScope.launch {
            delay(320)
            executeSearch(cleanQuery, token, recordHistory = false)
        }
    }

    fun submitSearch(query: String = _searchQuery.value) {
        val q = query.trim()
        val token = ++searchRequestId
        searchJob?.cancel()
        if (q.isEmpty()) {
            _searchQuery.value = ""
            _searchResults.value = null
            return
        }
        _searchQuery.value = q
        _searchResults.value = UiState.Loading
        searchJob = viewModelScope.launch {
            executeSearch(q, token, recordHistory = true)
        }
    }

    private suspend fun executeSearch(query: String, token: Long, recordHistory: Boolean) {
        try {
            val (res, animeResults) = coroutineScope {
                val tmdb = async { TmdbClient.searchMulti(query, page = 1) }
                val anime = async { AniListClient.searchAnime(query) }
                tmdb.await() to anime.await()
            }
            if (token != searchRequestId || !_searchQuery.value.trim().equals(query, ignoreCase = true)) return
            val normalizedAnime = animeResults.flatMap { anime ->
                anime.alternateTitles.map { normalizeSearchTitle(it) to anime }
            }.toMap()
            val results = res.results.map { item ->
                if (item.mediaType != "movie" && item.mediaType != "tv") return@map item
                val title = item.title?.takeIf { it.isNotBlank() } ?: item.name.orEmpty()
                val anime = normalizedAnime[normalizeSearchTitle(title)]
                    ?.takeIf { candidate -> (candidate.format == "MOVIE") == (item.mediaType == "movie") }
                when {
                    anime != null -> item.copy(
                        overview = item.overview.ifBlank { anime.description.orEmpty() },
                        posterPath = anime.coverUrl ?: item.posterPath,
                        voteAverage = anime.score?.div(10.0) ?: item.voteAverage,
                        isAnime = true,
                        aniListId = anime.id,
                    )
                    isAnimeEntry(false, item.genreIds, item.originalLanguage) -> item.copy(isAnime = true)
                    else -> item
                }
            }
            if (token != searchRequestId || !_searchQuery.value.trim().equals(query, ignoreCase = true)) return
            if (recordHistory) WatchStore.recordSearch(query)
            _searchResults.value = UiState.Success(results)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (token == searchRequestId) {
                _searchResults.value = UiState.Error(e.message ?: "Search failed")
            }
        }
    }

    private fun normalizeSearchTitle(value: String): String = value
        .lowercase()
        .filter(Char::isLetterOrDigit)

    fun openCollection(destination: CollectionDestination) {
        _collectionState.value = CollectionState(destination = destination, isLoading = true)
        viewModelScope.launch {
            try {
                val res = fetchCollectionPage(destination, 1)
                _collectionState.value = _collectionState.value?.copy(
                    items = res.results.distinctBy { it.id to it.resolvedMediaType },
                    page = 1,
                    totalPages = res.totalPages.coerceAtLeast(1),
                    isLoading = false,
                )
            } catch (e: Exception) {
                _collectionState.value = _collectionState.value?.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to load collection",
                )
            }
        }
    }

    fun loadMoreCollection() {
        val current = _collectionState.value ?: return
        if (current.isLoading || current.isLoadingMore || current.page >= current.totalPages) return
        viewModelScope.launch {
            _collectionState.value = current.copy(isLoadingMore = true)
            try {
                val nextPage = current.page + 1
                val res = fetchCollectionPage(current.destination, nextPage)
                _collectionState.value = _collectionState.value?.copy(
                    items = (current.items + res.results).distinctBy { it.id to it.resolvedMediaType },
                    page = nextPage,
                    isLoadingMore = false,
                )
            } catch (_: Exception) {
                _collectionState.value = _collectionState.value?.copy(isLoadingMore = false)
            }
        }
    }

    fun closeCollection() {
        _collectionState.value = null
    }

    private suspend fun fetchCollectionPage(dest: CollectionDestination, page: Int) = when (dest) {
        is CollectionDestination.Genre -> {
            val language = if (dest.genreId == 16 && dest.name.startsWith("Anime", ignoreCase = true)) "ja" else null
            if (dest.mediaType == "tv") {
                TmdbClient.discoverTv(genreId = dest.genreId, page = page, language = language).let { response ->
                    if (dest.genreId == 16 && language == "ja") {
                        response.copy(results = response.results.map { it.copy(isAnime = true) })
                    } else {
                        response
                    }
                }
            } else {
                TmdbClient.discoverMovies(genreId = dest.genreId, page = page, language = language).let { response ->
                    if (dest.genreId == 16 && language == "ja") {
                        response.copy(results = response.results.map { it.copy(isAnime = true) })
                    } else {
                        response
                    }
                }
            }
        }
        is CollectionDestination.StudioOrNetwork -> TmdbClient.getNetworkOrCompanyMedia(dest.id, page)
        is CollectionDestination.Language -> TmdbClient.getMediaByLanguage(dest.code, page)
        is CollectionDestination.Feed -> TmdbClient.getFeedPage(dest.kind, page)
        is CollectionDestination.SearchQuery -> {
            val res = TmdbClient.searchMulti(dest.query, page)
            com.music.ONEFLIX.stream.data.TmdbResponse(
                page = res.page,
                results = res.results.filter { it.mediaType == "movie" || it.mediaType == "tv" }.map { it.toMediaItem() },
                totalPages = res.totalPages,
                totalResults = res.totalResults,
            )
        }
    }

    fun openDetail(item: MediaItem) {
        openDetail(
            mediaId = item.id,
            mediaType = item.resolvedMediaType,
            title = item.displayTitle,
            posterPath = item.posterPath,
            backdropPath = item.backdropPath,
            isAnime = item.isDetectedAnime,
            aniListId = item.aniListId,
        )
    }

    fun openDetail(
        mediaId: Int,
        mediaType: String,
        title: String,
        posterPath: String? = null,
        backdropPath: String? = null,
        isAnime: Boolean = false,
        aniListId: Int? = null,
    ) {
        val entry = DetailStackEntry(
            mediaId = mediaId,
            mediaType = mediaType,
            initialTitle = title,
            initialPosterPath = posterPath,
            initialBackdropPath = backdropPath,
            isAnime = isAnime,
        )
        _detailStack.value = _detailStack.value + entry
        loadDetailAt(_detailStack.value.lastIndex, mediaId, mediaType, isAnime, aniListId)
    }

    fun popDetail(): Boolean {
        val stack = _detailStack.value
        if (stack.isEmpty()) return false
        _detailStack.value = stack.dropLast(1)
        return true
    }

    fun clearDetails() {
        _detailStack.value = emptyList()
    }

    private fun loadDetailAt(index: Int, mediaId: Int, mediaType: String, isAnime: Boolean, aniListIdOverride: Int?) {
        viewModelScope.launch {
            try {
                val data = coroutineScope {
                    val providersDeferred = async {
                        runCatching { TmdbClient.getWatchProviders(mediaType, mediaId) }.getOrNull()
                    }
                    if (mediaType == "movie") {
                        val movie = TmdbClient.getMovieDetails(mediaId)
                        val resolvedIsAnime = isAnimeEntry(
                            explicitFlag = isAnime,
                            genreIds = movie.genres.map { it.id },
                            originalLanguage = movie.originalLanguage,
                            originCountries = movie.originCountry,
                        )
                        val aniListId = aniListIdOverride ?: if (resolvedIsAnime) {
                            AniListClient.resolveAnimeId(
                                title = movie.title,
                                year = movie.releaseDate?.take(4)?.toIntOrNull(),
                                isTv = false,
                                alternateTitle = movie.originalTitle,
                            )
                        } else {
                            null
                        }
                        val recs = ((movie.recommendations?.results.orEmpty()) + (movie.similar?.results.orEmpty()))
                            .map { it.copy(mediaType = it.mediaType ?: "movie", isAnime = it.isDetectedAnime) }
                            .distinctBy { it.id }
                            .take(18)
                        MediaDetailData(
                            mediaId = movie.id,
                            mediaType = "movie",
                            title = movie.title,
                            tagline = movie.tagline,
                            overview = movie.overview,
                            posterPath = movie.posterPath,
                            backdropPath = movie.backdropPath,
                            logoPath = TmdbClient.preferredLogoPath(movie.images),
                            voteAverage = movie.voteAverage,
                            voteCount = movie.voteCount,
                            releaseDate = movie.releaseDate,
                            status = movie.status,
                            runtime = movie.runtime,
                            imdbId = movie.imdbId,
                            genres = movie.genres,
                            movieDetails = movie,
                            watchProviders = providersDeferred.await(),
                            recommendations = recs,
                            isAnime = resolvedIsAnime,
                            aniListId = aniListId,
                        )
                    } else {
                        val tv = TmdbClient.getTvDetails(mediaId)
                        val resolvedIsAnime = isAnimeEntry(
                            explicitFlag = isAnime,
                            genreIds = tv.genres.map { it.id },
                            originalLanguage = tv.originalLanguage,
                            originCountries = tv.originCountry,
                        )
                        val validSeasons = tv.seasons.filter { it.seasonNumber > 0 }
                        val saved = WatchStore.continueWatching.value.firstOrNull {
                            it.id == mediaId && it.mediaType == "tv"
                        }
                        val initialSeason = saved?.season?.takeIf { s -> validSeasons.any { it.seasonNumber == s } }
                            ?: validSeasons.firstOrNull()?.seasonNumber
                            ?: 1
                        val seasonDeferred = async {
                            runCatching { TmdbClient.getTvSeasonDetails(mediaId, initialSeason) }.getOrNull()
                        }
                        val aniListIdDeferred = async {
                            if (resolvedIsAnime && aniListIdOverride == null) {
                                AniListClient.resolveAnimeId(
                                    title = tv.name,
                                    year = tv.firstAirDate?.take(4)?.toIntOrNull(),
                                    isTv = true,
                                    alternateTitle = tv.originalName,
                                )
                            } else {
                                aniListIdOverride
                            }
                        }
                        val recs = ((tv.recommendations?.results.orEmpty()) + (tv.similar?.results.orEmpty()))
                            .map { it.copy(mediaType = it.mediaType ?: "tv", isAnime = it.isDetectedAnime) }
                            .distinctBy { it.id }
                            .take(18)
                        val seasonDetails = seasonDeferred.await()
                        val aniListId = aniListIdDeferred.await()
                        val animeEpisodeOffsets = buildAnimeEpisodeOffsets(tv.seasons)
                        updateEntryAt(index, mediaId) { current ->
                            current.copy(
                                isAnime = resolvedIsAnime,
                                selectedSeason = initialSeason,
                                episodes = seasonDetails?.episodes.orEmpty(),
                            )
                        }
                        MediaDetailData(
                            mediaId = tv.id,
                            mediaType = "tv",
                            title = tv.name,
                            tagline = tv.tagline,
                            overview = tv.overview,
                            posterPath = tv.posterPath,
                            backdropPath = tv.backdropPath,
                            logoPath = TmdbClient.preferredLogoPath(tv.images),
                            voteAverage = tv.voteAverage,
                            voteCount = tv.voteCount,
                            releaseDate = tv.firstAirDate?.takeIf { it.isNotBlank() } ?: validSeasons.firstOrNull()?.airDate,
                            status = tv.status,
                            runtime = tv.episodeRunTime.firstOrNull(),
                            imdbId = tv.externalIds?.imdbId,
                            genres = tv.genres,
                            tvDetails = tv,
                            watchProviders = providersDeferred.await(),
                            recommendations = recs,
                            isAnime = resolvedIsAnime,
                            aniListId = aniListId,
                            animeEpisodeOffsets = animeEpisodeOffsets,
                        )
                    }
                }
                updateEntryAt(index, mediaId) { it.copy(isAnime = data.isAnime, state = UiState.Success(data)) }
            } catch (e: Exception) {
                updateEntryAt(index, mediaId) {
                    it.copy(state = UiState.Error(e.message ?: "Failed to load details"))
                }
            }
        }
    }

    private fun buildAnimeEpisodeOffsets(seasons: List<com.music.ONEFLIX.stream.data.SeasonSummary>): Map<Int, Int> {
        var previousEpisodeCount = 0
        return buildMap {
            seasons.asSequence()
                .filter { it.seasonNumber > 0 }
                .sortedBy { it.seasonNumber }
                .forEach { season ->
                    put(season.seasonNumber, previousEpisodeCount)
                    previousEpisodeCount += season.episodeCount
                }
        }
    }

    fun selectSeason(mediaId: Int, seasonNumber: Int) {
        val stack = _detailStack.value
        val index = stack.indexOfLast { it.mediaId == mediaId && it.mediaType == "tv" }
        if (index < 0) return
        updateEntryAt(index, mediaId) { it.copy(selectedSeason = seasonNumber, loadingEpisodes = true) }
        viewModelScope.launch {
            val seasonDetails = runCatching { TmdbClient.getTvSeasonDetails(mediaId, seasonNumber) }.getOrNull()
            updateEntryAt(index, mediaId) {
                it.copy(
                    episodes = seasonDetails?.episodes.orEmpty(),
                    loadingEpisodes = false,
                )
            }
        }
    }

    private fun updateEntryAt(index: Int, mediaId: Int, transform: (DetailStackEntry) -> DetailStackEntry) {
        val stack = _detailStack.value.toMutableList()
        val entry = stack.getOrNull(index) ?: return
        if (entry.mediaId != mediaId) return
        stack[index] = transform(entry)
        _detailStack.value = stack
    }

    fun openPerson(personId: Int) {
        _personDetails.value = UiState.Loading
        viewModelScope.launch {
            try {
                _personDetails.value = UiState.Success(TmdbClient.getPersonDetails(personId))
            } catch (e: Exception) {
                _personDetails.value = UiState.Error(e.message ?: "Failed to load person")
            }
        }
    }

    fun closePerson() {
        _personDetails.value = null
    }

    fun startPlayback(
        detail: MediaDetailData,
        season: Int = 1,
        episode: Int = 1,
        server: StreamingServer? = null,
        episodes: List<EpisodeItem> = emptyList(),
    ) {
        val isAnime = detail.isAnime
        val chosenServer = if (isAnime) null else server ?: WatchStore.defaultServerFor(detail.mediaType)
        val animeServer = if (isAnime) WatchStore.defaultAnimeServer() else null
        val animeLanguage = animeServer?.supportedLanguages?.firstOrNull { it == "sub" }
            ?: animeServer?.supportedLanguages?.firstOrNull()
            ?: "sub"
        val episodeRuntime = if (detail.mediaType == "tv") {
            episodes.firstOrNull { it.episodeNumber == episode }?.runtime?.takeIf { it > 0 } ?: detail.runtime
        } else {
            detail.runtime
        }
        WatchStore.recordContinueWatching(
            ContinueWatchingEntry(
                id = detail.mediaId,
                mediaType = detail.mediaType,
                title = detail.title,
                posterPath = detail.posterPath,
                backdropPath = detail.backdropPath,
                season = if (detail.mediaType == "tv") season else null,
                episode = if (detail.mediaType == "tv") episode else null,
                serverName = animeServer?.id ?: chosenServer?.name,
                serverLabel = animeServer?.label ?: chosenServer?.label,
                progressPercent = 18,
                isAnime = isAnime,
                aniListId = detail.aniListId,
                animeLanguage = if (isAnime) animeLanguage else null,
                overview = detail.overview,
                releaseDate = detail.releaseDate,
                runtime = episodeRuntime,
                voteAverage = detail.voteAverage,
            ),
        )
        _playerRequest.value = StreamPlayerRequest(
            mediaId = detail.mediaId,
            mediaType = detail.mediaType,
            title = detail.title,
            posterPath = detail.posterPath,
            backdropPath = detail.backdropPath,
            imdbId = detail.imdbId,
            overview = detail.overview,
            releaseDate = detail.releaseDate,
            runtime = episodeRuntime,
            voteAverage = detail.voteAverage,
            season = season,
            episode = episode,
            server = chosenServer,
            episodes = episodes,
            totalSeasons = detail.tvDetails?.seasons?.count { it.seasonNumber > 0 } ?: 1,
            isAnime = isAnime,
            aniListId = detail.aniListId,
            animeLanguage = animeLanguage,
            animeServer = animeServer,
            animeEpisodeOffsets = detail.animeEpisodeOffsets,
            animeProviderError = when {
                !isAnime -> null
                detail.aniListId == null -> "Could not match this title to AniList."
                else -> null
            },
        )
    }

    fun playFromContinueWatching(entry: ContinueWatchingEntry) {
        val animeServer = if (entry.isAnime) WatchStore.defaultAnimeServer() else null
        val server = if (entry.isAnime) null else WatchStore.defaultServerFor(entry.mediaType)
        val animeLanguage = entry.animeLanguage?.takeIf { it in animeServer?.supportedLanguages.orEmpty() }
            ?: animeServer?.supportedLanguages?.firstOrNull { it == "sub" }
            ?: animeServer?.supportedLanguages?.firstOrNull()
            ?: "sub"
        WatchStore.recordContinueWatching(
            entry.copy(
                serverName = animeServer?.id ?: server?.name,
                serverLabel = animeServer?.label ?: server?.label,
                isAnime = entry.isAnime,
                aniListId = entry.aniListId,
                animeLanguage = if (entry.isAnime) animeLanguage else null,
            ),
        )
        _playerRequest.value = StreamPlayerRequest(
            mediaId = entry.id,
            mediaType = entry.mediaType,
            title = entry.title,
            posterPath = entry.posterPath,
            backdropPath = entry.backdropPath,
            imdbId = null,
            overview = entry.overview,
            releaseDate = entry.releaseDate,
            runtime = entry.runtime,
            voteAverage = entry.voteAverage,
            season = entry.season ?: 1,
            episode = entry.episode ?: 1,
            server = server,
            isAnime = entry.isAnime,
            aniListId = entry.aniListId,
            animeLanguage = animeLanguage,
            animeServer = animeServer,
            animeProviderError = null,
        )
        val needsMetadata = entry.overview.isBlank() ||
            entry.releaseDate.isNullOrBlank() ||
            entry.runtime == null ||
            entry.voteAverage <= 0.0
        if (entry.isAnime || needsMetadata) {
            viewModelScope.launch {
                var overview = entry.overview
                var releaseDate = entry.releaseDate
                var runtime = entry.runtime
                var voteAverage = entry.voteAverage
                var backdropPath = entry.backdropPath
                var posterPath = entry.posterPath
                var episodes: List<EpisodeItem> = emptyList()
                var totalSeasons = 1
                var offsets: Map<Int, Int> = emptyMap()
                var movieTitleAlt: String? = null
                var tvNameAlt: String? = null

                if (entry.mediaType == "tv") {
                    runCatching {
                        val details = TmdbClient.getTvDetails(entry.id)
                        tvNameAlt = details.originalName
                        if (overview.isBlank()) overview = details.overview
                        if (releaseDate.isNullOrBlank()) releaseDate = details.firstAirDate
                        if (voteAverage <= 0.0) voteAverage = details.voteAverage
                        if (backdropPath.isNullOrBlank()) backdropPath = details.backdropPath
                        if (posterPath.isNullOrBlank()) posterPath = details.posterPath
                        if (runtime == null) runtime = details.episodeRunTime.firstOrNull()
                        totalSeasons = details.seasons.count { it.seasonNumber > 0 }.coerceAtLeast(1)
                        offsets = buildAnimeEpisodeOffsets(details.seasons)
                        if (entry.isAnime) {
                            episodes = TmdbClient.getTvSeasonDetails(entry.id, entry.season ?: 1).episodes
                        }
                    }
                } else if (needsMetadata || entry.isAnime) {
                    runCatching {
                        val details = TmdbClient.getMovieDetails(entry.id)
                        movieTitleAlt = details.originalTitle
                        if (overview.isBlank()) overview = details.overview
                        if (releaseDate.isNullOrBlank()) releaseDate = details.releaseDate
                        if (voteAverage <= 0.0) voteAverage = details.voteAverage
                        if (backdropPath.isNullOrBlank()) backdropPath = details.backdropPath
                        if (posterPath.isNullOrBlank()) posterPath = details.posterPath
                        if (runtime == null) runtime = details.runtime
                    }
                }

                val resolvedAniListId = if (entry.isAnime) {
                    entry.aniListId ?: AniListClient.resolveAnimeId(
                        title = entry.title,
                        year = releaseDate?.take(4)?.toIntOrNull(),
                        isTv = entry.mediaType == "tv",
                        alternateTitle = tvNameAlt ?: movieTitleAlt,
                    )
                } else {
                    null
                }

                val current = _playerRequest.value
                if (current?.mediaId == entry.id && current.mediaType == entry.mediaType && !current.isTrailerOnly) {
                    _playerRequest.value = current.copy(
                        posterPath = posterPath,
                        backdropPath = backdropPath,
                        overview = overview,
                        releaseDate = releaseDate,
                        runtime = runtime,
                        voteAverage = voteAverage,
                        aniListId = resolvedAniListId ?: current.aniListId,
                        episodes = if (episodes.isNotEmpty()) episodes else current.episodes,
                        totalSeasons = if (entry.mediaType == "tv") totalSeasons else current.totalSeasons,
                        animeEpisodeOffsets = if (offsets.isNotEmpty()) offsets else current.animeEpisodeOffsets,
                        animeProviderError = when {
                            !current.isAnime -> null
                            (resolvedAniListId ?: current.aniListId) == null -> "Could not match this title to AniList."
                            else -> null
                        },
                    )
                }
            }
        }
    }

    fun playTrailer(detail: MediaDetailData) {
        viewModelScope.launch {
            val key = TmdbClient.getTrailerKey(detail.mediaType, detail.mediaId)
            _playerRequest.value = StreamPlayerRequest(
                mediaId = detail.mediaId,
                mediaType = detail.mediaType,
                title = "${detail.title} • Trailer",
                posterPath = detail.posterPath,
                backdropPath = detail.backdropPath,
                imdbId = detail.imdbId,
                isTrailerOnly = true,
                trailerKey = key,
            )
        }
    }

    fun updatePlayerEpisode(season: Int, episode: Int) {
        val req = _playerRequest.value ?: return
        _playerRequest.value = req.copy(season = season, episode = episode)
        WatchStore.recordContinueWatching(
            ContinueWatchingEntry(
                id = req.mediaId,
                mediaType = req.mediaType,
                title = req.title,
                posterPath = req.posterPath,
                backdropPath = req.backdropPath,
                season = season,
                episode = episode,
                serverName = if (req.isAnime) req.animeServer?.id else req.server?.name,
                serverLabel = if (req.isAnime) req.animeServer?.label else req.server?.label,
                progressPercent = 18,
                isAnime = req.isAnime,
                aniListId = req.aniListId,
                animeLanguage = req.animeLanguage.takeIf { req.isAnime },
            ),
        )
        if (req.mediaType == "tv" && season != req.season) {
            viewModelScope.launch {
                val episodes = runCatching { TmdbClient.getTvSeasonDetails(req.mediaId, season).episodes }.getOrNull()
                val current = _playerRequest.value
                if (episodes != null && current?.mediaId == req.mediaId && current.season == season) {
                    _playerRequest.value = current.copy(episodes = episodes)
                }
            }
        }
    }

    fun updatePlayerServer(server: StreamingServer) {
        val req = _playerRequest.value ?: return
        WatchStore.setPreferredServer(server.name)
        if (!req.isTrailerOnly) {
            WatchStore.recordContinueWatching(
                ContinueWatchingEntry(
                    id = req.mediaId,
                    mediaType = req.mediaType,
                    title = req.title,
                    posterPath = req.posterPath,
                    backdropPath = req.backdropPath,
                    season = if (req.mediaType == "tv") req.season else null,
                    episode = if (req.mediaType == "tv") req.episode else null,
                    serverName = server.name,
                    serverLabel = server.label,
                    progressPercent = 18,
                ),
            )
        }
        _playerRequest.value = req.copy(server = server)
    }

    fun updatePlayerAnimeServer(server: AnimeStreamingServer) {
        val req = _playerRequest.value?.takeIf { it.isAnime } ?: return
        if (server !in WatchStore.availableAnimeServers()) return
        WatchStore.setPreferredAnimeServer(server.id)
        val language = req.animeLanguage.takeIf { it in server.supportedLanguages }
            ?: server.supportedLanguages.firstOrNull()
            ?: return
        _playerRequest.value = req.copy(
            animeServer = server,
            animeLanguage = language,
            failedAnimeServerIds = emptySet(),
            animeProviderError = null,
        )
        WatchStore.recordContinueWatching(
            ContinueWatchingEntry(
                id = req.mediaId,
                mediaType = req.mediaType,
                title = req.title,
                posterPath = req.posterPath,
                backdropPath = req.backdropPath,
                season = req.season,
                episode = req.episode,
                serverName = server.id,
                serverLabel = server.label,
                progressPercent = 18,
                isAnime = true,
                aniListId = req.aniListId,
                animeLanguage = language,
            ),
        )
    }

    fun updatePlayerAnimeLanguage(language: String) {
        val req = _playerRequest.value?.takeIf { it.isAnime } ?: return
        if (req.animeServer?.supportedLanguages?.contains(language) != true) return
        _playerRequest.value = req.copy(animeLanguage = language, failedAnimeServerIds = emptySet())
        WatchStore.recordContinueWatching(
            ContinueWatchingEntry(
                id = req.mediaId,
                mediaType = req.mediaType,
                title = req.title,
                posterPath = req.posterPath,
                backdropPath = req.backdropPath,
                season = req.season,
                episode = req.episode,
                serverName = req.animeServer.id,
                serverLabel = req.animeServer.label,
                progressPercent = 18,
                isAnime = true,
                aniListId = req.aniListId,
                animeLanguage = language,
            ),
        )
    }

    fun failoverAnimeServer(failedId: String) {
        val req = _playerRequest.value?.takeIf { it.isAnime } ?: return
        val failed = req.failedAnimeServerIds + failedId
        val enabled = WatchStore.availableAnimeServers()
        val next = enabled.firstOrNull { it.id !in failed && req.animeLanguage in it.supportedLanguages }
            ?: enabled.firstOrNull { it.id !in failed }
        _playerRequest.value = if (next == null) {
            req.copy(
                failedAnimeServerIds = failed,
                animeProviderError = "This provider failed to load. Please switch servers.",
            )
        } else {
            val nextLanguage = req.animeLanguage.takeIf { it in next.supportedLanguages }
                ?: next.supportedLanguages.firstOrNull { it == "sub" }
                ?: next.supportedLanguages.firstOrNull()
                ?: req.animeLanguage
            req.copy(
                animeServer = next,
                animeLanguage = nextLanguage,
                failedAnimeServerIds = failed,
                animeProviderError = null,
            )
        }
    }

    fun closePlayer() {
        _playerRequest.value = null
    }
}
