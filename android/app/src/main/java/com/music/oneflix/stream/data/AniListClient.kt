package com.music.ONEFLIX.stream.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

object AniListClient {
    private const val ENDPOINT = "https://graphql.anilist.co"
    private val json = Json { ignoreUnknownKeys = true }
    private val idCache = ConcurrentHashMap<String, Int>()
    private val searchCache = ConcurrentHashMap<String, List<AniListAnimeResult>>()
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) { json(json) }
        install(HttpTimeout) {
            requestTimeoutMillis = 12_000
            connectTimeoutMillis = 8_000
        }
    }

    suspend fun resolveAnimeId(
        title: String,
        year: Int?,
        isTv: Boolean,
        alternateTitle: String? = null,
    ): Int? {
        val cleanTitle = title.trim()
        val cleanAlt = alternateTitle?.trim()?.takeIf { it.isNotEmpty() && !it.equals(cleanTitle, ignoreCase = true) }
        if (cleanTitle.isBlank()) return null
        val cacheKey = "${cleanTitle.lowercase(Locale.ROOT)}|${cleanAlt?.lowercase(Locale.ROOT).orEmpty()}|$year|$isTv"
        idCache[cacheKey]?.let { return it }
        return runCatching {
            withContext(Dispatchers.IO) {
                val candidateNorms = listOfNotNull(cleanTitle, cleanAlt).map(::normalize).toSet()
                suspend fun queryAndMatch(searchTerm: String): Int? {
                    val response: AniListResponse = client.post(ENDPOINT) {
                        contentType(ContentType.Application.Json)
                        setBody(
                            AniListRequest(
                                query = """
                                    query (${ '$' }search: String!) {
                                      Page(page: 1, perPage: 10) {
                                        media(search: ${ '$' }search, type: ANIME, isAdult: false) {
                                          id
                                          format
                                          startDate { year }
                                          title { romaji english native }
                                        }
                                      }
                                    }
                                """.trimIndent(),
                                variables = mapOf("search" to searchTerm),
                            ),
                        )
                    }.body()

                    val exactMatches = response.data?.page?.media.orEmpty().filter { media ->
                        val formatMatches = if (isTv) media.format != "MOVIE" else media.format == "MOVIE"
                        formatMatches && listOfNotNull(
                            media.title.english,
                            media.title.romaji,
                            media.title.native,
                        ).any { normalize(it) in candidateNorms }
                    }
                    val yearMatches = exactMatches.filter { it.startDate.year == year }
                    return when {
                        year != null && yearMatches.size == 1 -> yearMatches.single().id
                        exactMatches.size == 1 -> exactMatches.single().id
                        else -> null
                    }
                }

                (queryAndMatch(cleanTitle) ?: cleanAlt?.let { queryAndMatch(it) })
                    ?.also { idCache[cacheKey] = it }
            }
        }.getOrElse { error ->
            if (error is CancellationException) throw error
            null
        }
    }

    suspend fun searchAnime(query: String): List<AniListAnimeResult> {
        val cleanQuery = query.trim()
        if (cleanQuery.length < 2) return emptyList()
        val cacheKey = cleanQuery.lowercase(Locale.ROOT)
        searchCache[cacheKey]?.let { return it }
        return runCatching {
            withContext(Dispatchers.IO) {
                val response: AniListResponse = client.post(ENDPOINT) {
                    contentType(ContentType.Application.Json)
                    setBody(
                        AniListRequest(
                            query = """
                                query (${ '$' }search: String!) {
                                  Page(page: 1, perPage: 10) {
                                    media(search: ${ '$' }search, type: ANIME, isAdult: false) {
                                      id
                                      format
                                      startDate { year }
                                      seasonYear
                                      averageScore
                                      episodes
                                      description(asHtml: false)
                                      genres
                                      title { romaji english native }
                                      coverImage { large extraLarge }
                                    }
                                  }
                                }
                            """.trimIndent(),
                            variables = mapOf("search" to cleanQuery),
                        ),
                    )
                }.body()
                response.data?.page?.media.orEmpty().map { media ->
                    AniListAnimeResult(
                        id = media.id,
                        title = media.title.english ?: media.title.romaji ?: media.title.native.orEmpty(),
                        alternateTitles = listOfNotNull(media.title.english, media.title.romaji, media.title.native).distinct(),
                        format = media.format,
                        year = media.seasonYear ?: media.startDate.year,
                        episodes = media.episodes,
                        score = media.averageScore,
                        description = media.description,
                        genres = media.genres,
                        coverUrl = media.coverImage.extraLarge ?: media.coverImage.large,
                    )
                }.also { searchCache[cacheKey] = it }
            }
        }.getOrElse { error ->
            if (error is CancellationException) throw error
            emptyList()
        }
    }

    private fun normalize(value: String): String = Normalizer
        .normalize(value, Normalizer.Form.NFKD)
        .lowercase(Locale.ROOT)
        .filter(Char::isLetterOrDigit)

    @Serializable
    private data class AniListRequest(
        val query: String,
        val variables: Map<String, String>,
    )

    @Serializable
    private data class AniListResponse(
        val data: AniListData? = null,
    )

    @Serializable
    private data class AniListData(
        @SerialName("Page") val page: AniListPage? = null,
    )

    @Serializable
    private data class AniListPage(
        val media: List<AniListMedia> = emptyList(),
    )

    @Serializable
    private data class AniListMedia(
        val id: Int,
        val format: String? = null,
        val startDate: AniListFuzzyDate = AniListFuzzyDate(),
        val seasonYear: Int? = null,
        val averageScore: Int? = null,
        val episodes: Int? = null,
        val description: String? = null,
        val genres: List<String> = emptyList(),
        val title: AniListTitle = AniListTitle(),
        val coverImage: AniListCoverImage = AniListCoverImage(),
    )

    @Serializable
    private data class AniListCoverImage(
        val large: String? = null,
        val extraLarge: String? = null,
    )

    @Serializable
    private data class AniListFuzzyDate(
        val year: Int? = null,
    )

    @Serializable
    private data class AniListTitle(
        val romaji: String? = null,
        val english: String? = null,
        val native: String? = null,
    )
}

data class AniListAnimeResult(
    val id: Int,
    val title: String,
    val alternateTitles: List<String>,
    val format: String?,
    val year: Int?,
    val episodes: Int?,
    val score: Int?,
    val description: String?,
    val genres: List<String>,
    val coverUrl: String?,
)
