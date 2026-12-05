package com.music.ONEFLIX.stream.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val TMDB_DATE_PARSER: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
private val DISPLAY_RELEASE_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)
private val UNRELEASED_STATUSES = setOf("Planned", "In Production", "Post Production", "Rumored")

/**
 * Formats [releaseDate] (expected `yyyy-MM-dd`) as `"MMM d, yyyy"` only when it is strictly
 * after [today], returning `null` for already-released, missing, or unparseable dates.
 */
fun formatUpcomingReleaseDate(
    releaseDate: String?,
    today: LocalDate = LocalDate.now(),
): String? {
    val raw = releaseDate?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val parsed = runCatching { LocalDate.parse(raw, TMDB_DATE_PARSER) }.getOrNull() ?: return null
    if (!parsed.isAfter(today)) return null
    return parsed.format(DISPLAY_RELEASE_DATE_FORMATTER)
}

/**
 * Returns `true` when [releaseDate] is strictly in the future or when no parsed release date
 * exists yet and [status] explicitly indicates an unreleased title.
 */
fun isMediaUnreleased(
    releaseDate: String?,
    status: String? = null,
    today: LocalDate = LocalDate.now(),
): Boolean {
    if (formatUpcomingReleaseDate(releaseDate, today) != null) return true
    val parsed = releaseDate?.trim()?.takeIf { it.isNotEmpty() }
        ?.let { runCatching { LocalDate.parse(it, TMDB_DATE_PARSER) }.getOrNull() }
    return parsed == null && !status.isNullOrBlank() && status in UNRELEASED_STATUSES
}

/**
 * Identifies Japanese animation titles (TMDB genre 16 with Japanese original language or origin
 * country), or items already tagged explicitly from an Anime feed.
 */
fun isAnimeEntry(
    explicitFlag: Boolean,
    genreIds: List<Int>,
    originalLanguage: String?,
    originCountries: List<String> = emptyList(),
): Boolean = explicitFlag || (
    16 in genreIds && (
        originalLanguage.equals("ja", ignoreCase = true) ||
            originCountries.any { it.equals("JP", ignoreCase = true) }
        )
    )

@Serializable
data class TmdbResponse<T>(
    val page: Int = 1,
    val results: List<T> = emptyList(),
    @SerialName("total_pages") val totalPages: Int = 0,
    @SerialName("total_results") val totalResults: Int = 0,
)

@Serializable
data class MediaItem(
    val id: Int,
    val title: String? = null,
    val name: String? = null,
    val overview: String = "",
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Int = 0,
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("first_air_date") val firstAirDate: String? = null,
    @SerialName("media_type") val mediaType: String? = null,
    @SerialName("genre_ids") val genreIds: List<Int> = emptyList(),
    val popularity: Double = 0.0,
    @SerialName("original_language") val originalLanguage: String? = null,
    val status: String? = null,
    @SerialName("logo_path") val logoPath: String? = null,
    val isAnime: Boolean = false,
    val aniListId: Int? = null,
) {
    val displayTitle: String
        get() = title?.takeIf { it.isNotBlank() } ?: name.orEmpty()

    val displayDate: String?
        get() = releaseDate?.takeIf { it.isNotBlank() } ?: firstAirDate?.takeIf { it.isNotBlank() }

    val displayYear: String
        get() = displayDate?.take(4).orEmpty()

    fun upcomingReleaseDateText(today: LocalDate = LocalDate.now()): String? =
        formatUpcomingReleaseDate(displayDate, today)

    fun isUnreleased(today: LocalDate = LocalDate.now()): Boolean =
        isMediaUnreleased(displayDate, status, today)

    val isDetectedAnime: Boolean
        get() = isAnimeEntry(isAnime, genreIds, originalLanguage)

    val resolvedMediaType: String
        get() = when {
            mediaType == "movie" || mediaType == "tv" -> mediaType
            !title.isNullOrBlank() -> "movie"
            else -> "tv"
        }
}

@Serializable
data class Genre(
    val id: Int,
    val name: String,
)

@Serializable
data class ProductionCompany(
    val id: Int,
    val name: String,
    @SerialName("logo_path") val logoPath: String? = null,
)

@Serializable
data class Network(
    val id: Int,
    val name: String,
    @SerialName("logo_path") val logoPath: String? = null,
)

@Serializable
data class CastMember(
    val id: Int,
    val name: String,
    val character: String = "",
    @SerialName("profile_path") val profilePath: String? = null,
    val order: Int = 0,
)

@Serializable
data class CreditsWrapper(
    val cast: List<CastMember> = emptyList(),
)

@Serializable
data class LogoImage(
    @SerialName("file_path") val filePath: String,
    @SerialName("iso_639_1") val iso6391: String? = null,
)

@Serializable
data class ImagesWrapper(
    val logos: List<LogoImage> = emptyList(),
    val profiles: List<LogoImage> = emptyList(),
)

@Serializable
data class ExternalIds(
    @SerialName("imdb_id") val imdbId: String? = null,
)

@Serializable
data class MovieDetails(
    val id: Int,
    val title: String = "",
    @SerialName("original_title") val originalTitle: String? = null,
    @SerialName("original_language") val originalLanguage: String? = null,
    @SerialName("origin_country") val originCountry: List<String> = emptyList(),
    val tagline: String? = null,
    val overview: String = "",
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Int = 0,
    @SerialName("release_date") val releaseDate: String? = null,
    val runtime: Int? = null,
    val budget: Long = 0L,
    val revenue: Long = 0L,
    val status: String = "",
    @SerialName("imdb_id") val imdbId: String? = null,
    val genres: List<Genre> = emptyList(),
    @SerialName("production_companies") val productionCompanies: List<ProductionCompany> = emptyList(),
    val credits: CreditsWrapper? = null,
    val similar: TmdbResponse<MediaItem>? = null,
    val recommendations: TmdbResponse<MediaItem>? = null,
    val images: ImagesWrapper? = null,
)

@Serializable
data class SeasonSummary(
    val id: Int = 0,
    val name: String = "",
    @SerialName("season_number") val seasonNumber: Int = 1,
    @SerialName("episode_count") val episodeCount: Int = 0,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("air_date") val airDate: String? = null,
    val overview: String = "",
)

@Serializable
data class EpisodeItem(
    val id: Int = 0,
    val name: String = "",
    val overview: String = "",
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("air_date") val airDate: String? = null,
    @SerialName("episode_number") val episodeNumber: Int = 1,
    @SerialName("season_number") val seasonNumber: Int = 1,
    @SerialName("still_path") val stillPath: String? = null,
    val runtime: Int? = null,
)

@Serializable
data class SeasonDetails(
    val id: Int = 0,
    val name: String = "",
    @SerialName("season_number") val seasonNumber: Int = 1,
    val episodes: List<EpisodeItem> = emptyList(),
)

@Serializable
data class TvShowDetails(
    val id: Int,
    val name: String = "",
    @SerialName("original_name") val originalName: String? = null,
    @SerialName("original_language") val originalLanguage: String? = null,
    @SerialName("origin_country") val originCountry: List<String> = emptyList(),
    val tagline: String? = null,
    val overview: String = "",
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Int = 0,
    @SerialName("first_air_date") val firstAirDate: String? = null,
    @SerialName("episode_run_time") val episodeRunTime: List<Int> = emptyList(),
    @SerialName("number_of_seasons") val numberOfSeasons: Int = 0,
    @SerialName("number_of_episodes") val numberOfEpisodes: Int = 0,
    val status: String = "",
    val genres: List<Genre> = emptyList(),
    val seasons: List<SeasonSummary> = emptyList(),
    val networks: List<Network> = emptyList(),
    @SerialName("created_by") val createdBy: List<Creator> = emptyList(),
    val credits: CreditsWrapper? = null,
    val similar: TmdbResponse<MediaItem>? = null,
    val recommendations: TmdbResponse<MediaItem>? = null,
    val images: ImagesWrapper? = null,
    @SerialName("external_ids") val externalIds: ExternalIds? = null,
)

@Serializable
data class Creator(
    val id: Int,
    val name: String,
)

@Serializable
data class WatchProviderEntry(
    @SerialName("provider_id") val providerId: Int,
    @SerialName("provider_name") val providerName: String,
    @SerialName("logo_path") val logoPath: String? = null,
)

@Serializable
data class WatchProviderCountry(
    val link: String? = null,
    val flatrate: List<WatchProviderEntry> = emptyList(),
    val rent: List<WatchProviderEntry> = emptyList(),
    val buy: List<WatchProviderEntry> = emptyList(),
    val free: List<WatchProviderEntry> = emptyList(),
)

@Serializable
data class WatchProvidersResponse(
    val id: Int = 0,
    val results: Map<String, WatchProviderCountry> = emptyMap(),
)

@Serializable
data class VideoItem(
    val key: String = "",
    val name: String = "",
    val site: String = "",
    val type: String = "",
    val size: Int = 0,
    val official: Boolean = false,
    @SerialName("iso_639_1") val iso6391: String? = null,
    @SerialName("published_at") val publishedAt: String? = null,
)

@Serializable
data class VideosResponse(
    val results: List<VideoItem> = emptyList(),
)

@Serializable
data class SearchMultiItem(
    val id: Int,
    @SerialName("media_type") val mediaType: String = "movie",
    val title: String? = null,
    val name: String? = null,
    val overview: String = "",
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("profile_path") val profilePath: String? = null,
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("first_air_date") val firstAirDate: String? = null,
    @SerialName("known_for_department") val knownForDepartment: String? = null,
    @SerialName("genre_ids") val genreIds: List<Int> = emptyList(),
    @SerialName("original_language") val originalLanguage: String? = null,
    val isAnime: Boolean = false,
    val aniListId: Int? = null,
) {
    val displayTitle: String
        get() = title?.takeIf { it.isNotBlank() } ?: name.orEmpty()

    val displayYear: String
        get() = (releaseDate ?: firstAirDate)?.take(4).orEmpty()

    fun toMediaItem(): MediaItem = MediaItem(
        id = id,
        title = title,
        name = name,
        overview = overview,
        posterPath = posterPath,
        backdropPath = backdropPath,
        voteAverage = voteAverage,
        releaseDate = releaseDate,
        firstAirDate = firstAirDate,
        mediaType = mediaType,
        genreIds = genreIds,
        originalLanguage = originalLanguage,
        isAnime = isAnimeEntry(isAnime, genreIds, originalLanguage),
        aniListId = aniListId,
    )
}

@Serializable
data class PersonCreditItem(
    val id: Int,
    val title: String? = null,
    val name: String? = null,
    val character: String = "",
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("media_type") val mediaType: String = "movie",
) {
    val displayTitle: String
        get() = title?.takeIf { it.isNotBlank() } ?: name.orEmpty()
}

@Serializable
data class PersonCreditsWrapper(
    val cast: List<PersonCreditItem> = emptyList(),
)

@Serializable
data class PersonDetails(
    val id: Int,
    val name: String = "",
    val biography: String = "",
    val birthday: String? = null,
    @SerialName("place_of_birth") val placeOfBirth: String? = null,
    @SerialName("known_for_department") val knownForDepartment: String = "",
    @SerialName("profile_path") val profilePath: String? = null,
    @SerialName("combined_credits") val combinedCredits: PersonCreditsWrapper? = null,
    val images: ImagesWrapper? = null,
)

@Serializable
data class StreamingServer(
    val name: String,
    val label: String,
    val imdbSupported: Boolean = false,
    val tmdbSupported: Boolean = true,
    val moviePattern: String = "",
    val tvPattern: String = "",
    val active: Boolean = false,
)

@Serializable
data class ServersFile(
    val servers: List<StreamingServer> = emptyList(),
)

@Serializable
data class AnimeProviderVerification(
    val documentation: String = "unverified",
    val playbackTested: Boolean = false,
)

@Serializable
data class AnimeEmbeddingRequirements(
    val mode: String = "iframe",
    val directNavigationAllowed: Boolean = false,
    val requiresParentSite: Boolean? = null,
    val allowAttributes: List<String> = listOf("autoplay", "fullscreen", "picture-in-picture"),
    val notes: String = "",
)

@Serializable
data class AnimeStreamingServer(
    val id: String,
    val label: String,
    val priority: Int,
    val urlTemplate: String,
    val supportedLanguages: List<String> = listOf("sub", "dub"),
    val parameters: Map<String, String> = emptyMap(),
    val embedding: AnimeEmbeddingRequirements = AnimeEmbeddingRequirements(),
    val verification: AnimeProviderVerification = AnimeProviderVerification(),
    val active: Boolean = false,
) {
    val canPlay: Boolean
        get() = active && supportedLanguages.isNotEmpty()
}

@Serializable
data class AnimeServersFile(
    val schemaVersion: Int = 1,
    val providers: List<AnimeStreamingServer> = emptyList(),
)

@Serializable
data class ContinueWatchingEntry(
    val id: Int,
    val mediaType: String,
    val title: String,
    val posterPath: String? = null,
    val backdropPath: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val season: Int? = null,
    val episode: Int? = null,
    val serverName: String? = null,
    val serverLabel: String? = null,
    val progressPercent: Int = 15,
    val isAnime: Boolean = false,
    val aniListId: Int? = null,
    val animeLanguage: String? = null,
    val overview: String = "",
    val releaseDate: String? = null,
    val runtime: Int? = null,
    val voteAverage: Double = 0.0,
)

@Serializable
data class MyListEntry(
    val id: Int,
    val mediaType: String,
    val title: String,
    val posterPath: String? = null,
    val backdropPath: String? = null,
    val voteAverage: Double = 0.0,
    val releaseDate: String? = null,
    val addedAt: Long = System.currentTimeMillis(),
    val isAnime: Boolean = false,
    val aniListId: Int? = null,
) {
    fun toMediaItem(): MediaItem = MediaItem(
        id = id,
        title = if (mediaType == "movie") title else null,
        name = if (mediaType == "tv") title else null,
        posterPath = posterPath,
        backdropPath = backdropPath,
        voteAverage = voteAverage,
        releaseDate = if (mediaType == "movie") releaseDate else null,
        firstAirDate = if (mediaType == "tv") releaseDate else null,
        mediaType = mediaType,
        isAnime = isAnime,
        aniListId = aniListId,
    )
}

data class StudioItem(
    val id: Int,
    val name: String,
    val logoPath: String,
    val mediaType: String,
    val preserveColor: Boolean = false,
)

data class CategoryCardData(
    val id: String,
    val name: String,
    val subtitle: String = "",
    val badge: String? = null,
    val backdropPath: String,
    val logoPath: String? = null,
    val preserveColor: Boolean = false,
    val destination: CollectionDestination,
)

sealed interface CollectionDestination {
    data class Genre(val genreId: Int, val name: String, val mediaType: String) : CollectionDestination
    data class StudioOrNetwork(val id: Int, val name: String) : CollectionDestination
    data class Language(val code: String, val name: String) : CollectionDestination
    data class Feed(val kind: FeedKind, val name: String) : CollectionDestination
    data class SearchQuery(val query: String, val name: String) : CollectionDestination
}

enum class FeedKind {
    TRENDING_ALL,
    POPULAR_MOVIES,
    TOP_RATED_MOVIES,
    NOW_PLAYING_MOVIES,
    UPCOMING_MOVIES,
    POPULAR_TV,
    TOP_RATED_TV,
    AIRING_TODAY_TV,
    ON_THE_AIR_TV,
}
