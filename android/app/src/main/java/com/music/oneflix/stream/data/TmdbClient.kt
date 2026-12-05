package com.music.ONEFLIX.stream.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.time.Instant

object TmdbClient {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(json)
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 15_000
            connectTimeoutMillis = 10_000
        }
    }

    fun imageUrl(path: String?, @Suppress("UNUSED_PARAMETER") size: String = "original"): String? {
        if (path.isNullOrBlank()) return null
        if (path.startsWith("http://") || path.startsWith("https://")) return path
        val clean = if (path.startsWith("/")) path else "/$path"
        return "https://image.tmdb.org/t/p/original$clean"
    }

    fun backdropUrl(path: String?, size: String = "original"): String? = imageUrl(path, size)

    fun preferredLogoPath(images: ImagesWrapper?): String? {
        val logos = images?.logos.orEmpty()
        if (logos.isEmpty()) return null
        return logos.firstOrNull { it.iso6391 == "en" }?.filePath ?: logos.first().filePath
    }

    private fun baseUrl(): String = WatchStore.currentBaseUrl().trimEnd('/')
    private fun apiKey(): String = WatchStore.currentApiKey().trim()

    private suspend inline fun <reified T> get(
        endpoint: String,
        params: Map<String, String> = emptyMap(),
    ): T = withContext(Dispatchers.IO) {
        val key = apiKey()
        require(key.isNotBlank()) { "TMDB API key is missing. Set it in Settings." }
        client.get("${baseUrl()}$endpoint") {
            parameter("api_key", key)
            params.forEach { (k, v) -> parameter(k, v) }
        }.body()
    }

    suspend fun getTrending(
        mediaType: String = "all",
        timeWindow: String = "day",
        page: Int = 1,
    ): TmdbResponse<MediaItem> = get(
        "/trending/$mediaType/$timeWindow",
        mapOf("page" to page.toString()),
    )

    suspend fun getPopularMovies(page: Int = 1): TmdbResponse<MediaItem> =
        get("/movie/popular", mapOf("page" to page.toString()))

    suspend fun getTopRatedMovies(page: Int = 1): TmdbResponse<MediaItem> =
        get("/movie/top_rated", mapOf("page" to page.toString()))

    suspend fun getNowPlayingMovies(page: Int = 1): TmdbResponse<MediaItem> =
        get("/movie/now_playing", mapOf("page" to page.toString()))

    suspend fun getUpcomingMovies(page: Int = 1): TmdbResponse<MediaItem> =
        get("/movie/upcoming", mapOf("page" to page.toString()))

    suspend fun getPopularTv(page: Int = 1): TmdbResponse<MediaItem> =
        get("/tv/popular", mapOf("page" to page.toString()))

    suspend fun getTopRatedTv(page: Int = 1): TmdbResponse<MediaItem> =
        get("/tv/top_rated", mapOf("page" to page.toString()))

    suspend fun getAiringTodayTv(page: Int = 1): TmdbResponse<MediaItem> =
        get("/tv/airing_today", mapOf("page" to page.toString()))

    suspend fun getOnTheAirTv(page: Int = 1): TmdbResponse<MediaItem> =
        get("/tv/on_the_air", mapOf("page" to page.toString()))

    suspend fun discoverMovies(
        genreId: Int? = null,
        language: String? = null,
        companyId: Int? = null,
        sortBy: String = "popularity.desc",
        page: Int = 1,
    ): TmdbResponse<MediaItem> {
        val params = buildMap {
            put("page", page.toString())
            put("sort_by", sortBy)
            genreId?.let { put("with_genres", it.toString()) }
            language?.let { put("with_original_language", it) }
            companyId?.let { put("with_companies", it.toString()) }
        }
        val res: TmdbResponse<MediaItem> = get("/discover/movie", params)
        return res.copy(results = res.results.map { it.copy(mediaType = "movie") })
    }

    suspend fun discoverTv(
        genreId: Int? = null,
        language: String? = null,
        networkId: Int? = null,
        sortBy: String = "popularity.desc",
        page: Int = 1,
    ): TmdbResponse<MediaItem> {
        val params = buildMap {
            put("page", page.toString())
            put("sort_by", sortBy)
            genreId?.let { put("with_genres", it.toString()) }
            language?.let { put("with_original_language", it) }
            networkId?.let { put("with_networks", it.toString()) }
        }
        val res: TmdbResponse<MediaItem> = get("/discover/tv", params)
        return res.copy(results = res.results.map { it.copy(mediaType = "tv") })
    }

    suspend fun getNetworkOrCompanyMedia(id: Int, page: Int = 1): TmdbResponse<MediaItem> =
        coroutineScope {
            val moviesDeferred = async {
                runCatching { discoverMovies(companyId = id, page = page) }.getOrDefault(TmdbResponse())
            }
            val tvDeferred = async {
                runCatching { discoverTv(networkId = id, page = page) }.getOrDefault(TmdbResponse())
            }
            val movies = moviesDeferred.await()
            val tv = tvDeferred.await()
            val combined = (movies.results + tv.results).sortedByDescending { it.popularity }
            TmdbResponse(
                page = page,
                results = combined,
                totalPages = maxOf(movies.totalPages, tv.totalPages),
                totalResults = movies.totalResults + tv.totalResults,
            )
        }

    suspend fun getMediaByLanguage(code: String, page: Int = 1): TmdbResponse<MediaItem> =
        coroutineScope {
            val moviesDeferred = async {
                runCatching { discoverMovies(language = code, page = page) }.getOrDefault(TmdbResponse())
            }
            val tvDeferred = async {
                runCatching { discoverTv(language = code, page = page) }.getOrDefault(TmdbResponse())
            }
            val movies = moviesDeferred.await()
            val tv = tvDeferred.await()
            val combined = (movies.results + tv.results).sortedByDescending { it.popularity }
            TmdbResponse(
                page = page,
                results = combined,
                totalPages = maxOf(movies.totalPages, tv.totalPages),
                totalResults = movies.totalResults + tv.totalResults,
            )
        }

    suspend fun getFeedPage(kind: FeedKind, page: Int): TmdbResponse<MediaItem> = when (kind) {
        FeedKind.TRENDING_ALL -> getTrending("all", "day", page)
        FeedKind.POPULAR_MOVIES -> getPopularMovies(page).let { r ->
            r.copy(results = r.results.map { it.copy(mediaType = "movie") })
        }
        FeedKind.TOP_RATED_MOVIES -> getTopRatedMovies(page).let { r ->
            r.copy(results = r.results.map { it.copy(mediaType = "movie") })
        }
        FeedKind.NOW_PLAYING_MOVIES -> getNowPlayingMovies(page).let { r ->
            r.copy(results = r.results.map { it.copy(mediaType = "movie") })
        }
        FeedKind.UPCOMING_MOVIES -> getUpcomingMovies(page).let { r ->
            r.copy(results = r.results.map { it.copy(mediaType = "movie") })
        }
        FeedKind.POPULAR_TV -> getPopularTv(page).let { r ->
            r.copy(results = r.results.map { it.copy(mediaType = "tv") })
        }
        FeedKind.TOP_RATED_TV -> getTopRatedTv(page).let { r ->
            r.copy(results = r.results.map { it.copy(mediaType = "tv") })
        }
        FeedKind.AIRING_TODAY_TV -> getAiringTodayTv(page).let { r ->
            r.copy(results = r.results.map { it.copy(mediaType = "tv") })
        }
        FeedKind.ON_THE_AIR_TV -> getOnTheAirTv(page).let { r ->
            r.copy(results = r.results.map { it.copy(mediaType = "tv") })
        }
    }

    suspend fun getMovieDetails(id: Int): MovieDetails = get(
        "/movie/$id",
        mapOf("append_to_response" to "credits,similar,recommendations,images"),
    )

    suspend fun getTvDetails(id: Int): TvShowDetails = get(
        "/tv/$id",
        mapOf("append_to_response" to "credits,similar,recommendations,images,external_ids"),
    )

    suspend fun getMediaLogoPath(mediaType: String, id: Int): String? = runCatching {
        val type = if (mediaType == "tv") "tv" else "movie"
        val images: ImagesWrapper = get(
            "/$type/$id/images",
            mapOf("include_image_language" to "en,null"),
        )
        preferredLogoPath(images)
    }.getOrNull()

    suspend fun getTvSeasonDetails(id: Int, seasonNumber: Int): SeasonDetails =
        get("/tv/$id/season/$seasonNumber")

    suspend fun getWatchProviders(mediaType: String, id: Int): WatchProviderCountry? {
        val response: WatchProvidersResponse = get("/$mediaType/$id/watch/providers")
        val results = response.results
        return results["IN"] ?: results["US"] ?: results.values.firstOrNull()
    }

    suspend fun getTrailerKey(mediaType: String, id: Int): String? {
        val videos: VideosResponse = runCatching {
            get<VideosResponse>(
                "/$mediaType/$id/videos",
                mapOf("include_video_language" to "en,ja,null"),
            )
        }.getOrNull() ?: return null

        val yt = videos.results.filter { it.site.equals("YouTube", ignoreCase = true) && it.key.isNotBlank() }
        if (yt.isEmpty()) return null

        return yt.maxByOrNull { v ->
            var score = v.size
            if (v.official) score += 2000
            when (v.type) {
                "Trailer" -> score += 1500
                "Teaser" -> score += 600
                "Clip" -> score += 200
            }
            val lower = v.name.lowercase()
            when {
                lower.contains("official trailer") || lower.contains("main trailer") -> score += 800
                lower.contains("final trailer") -> score += 600
                lower.contains("trailer") -> score += 400
            }
            if (lower.contains("4k") || lower.contains("uhd") || lower.contains("imax")) score += 500
            if (v.iso6391 == "en") score += 150
            v.publishedAt?.let {
                runCatching { Instant.parse(it).epochSecond / 86400 }.getOrNull()?.toInt()?.let { days ->
                    score += (days / 365).coerceIn(0, 100)
                }
            }
            score
        }?.key
    }

    suspend fun searchMulti(query: String, page: Int = 1): TmdbResponse<SearchMultiItem> =
        get("/search/multi", mapOf("query" to query, "page" to page.toString()))

    suspend fun getPersonDetails(id: Int): PersonDetails = get(
        "/person/$id",
        mapOf("append_to_response" to "combined_credits,images"),
    )

    suspend fun getRecommendations(mediaType: String, id: Int): List<MediaItem> = runCatching {
        get<TmdbResponse<MediaItem>>("/$mediaType/$id/recommendations").results
            .map { it.copy(mediaType = it.mediaType ?: mediaType) }
    }.getOrDefault(emptyList())
}
