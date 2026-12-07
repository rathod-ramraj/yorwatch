package com.music.ONEFLIX.stream.data

import android.content.Context
import android.content.SharedPreferences
import com.music.ONEFLIX.BuildConfig
import com.music.ONEFLIX.widget.OneFlixWidgets
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.net.URLEncoder

enum class PosterCardSize(
    val label: String,
    val widthDp: Int,
    val top10WidthDp: Int,
) {
    COMPACT("Compact", 104, 110),
    STANDARD("Standard", 122, 128),
    LARGE("Large", 142, 148),
}

enum class PosterCornerStyle(
    val label: String,
    val radiusDp: Int,
) {
    SHARP("Sharp", 6),
    ROUNDED("Rounded", 14),
    SOFT("Soft", 20),
}

enum class PlayerAutoHideMode(
    val label: String,
    val timeoutMs: Long,
) {
    SEC_3("3s", 3000L),
    SEC_4("4s", 4000L),
    SEC_6("6s", 6000L),
    OFF("Off", 0L),
}

enum class PlayerOrientationMode(val label: String) {
    AUTO("Auto"),
    LANDSCAPE("Landscape"),
}

object WatchStore {
    private const val PREFS_NAME = "oneflix_stream_store"
    private const val KEY_CONTINUE = "continue_watching"
    private const val KEY_WATCHLIST = "watchlist"
    private const val KEY_FAVORITES = "favorites"
    private const val KEY_SEARCH_HISTORY = "search_history"
    private const val KEY_PREFERRED_SERVER = "preferred_server"
    private const val KEY_PREFERRED_ANIME_SERVER = "preferred_anime_server"
    private const val KEY_TMDB_API_KEY = "tmdb_api_key"
    private const val KEY_TMDB_BASE_URL = "tmdb_base_url"
    private const val KEY_HERO_FULLSCREEN = "hero_fullscreen"
    private const val KEY_HERO_AUTO_SLIDE = "hero_auto_slide"
    private const val KEY_HERO_SLIDE_SECONDS = "hero_slide_seconds"
    private const val KEY_HERO_SHOW_LOGOS = "hero_show_logos"
    private const val KEY_HERO_SHOW_OVERVIEW = "hero_show_overview"
    private const val KEY_POSTER_CARD_SIZE = "poster_card_size"
    private const val KEY_SHOW_RATING_BADGES = "show_rating_badges"
    private const val KEY_SHOW_POSTER_CAPTIONS = "show_poster_captions"
    private const val KEY_HERO_SLIDE_COUNT = "hero_slide_count"
    private const val KEY_SHOW_CONTINUE_WATCHING = "show_continue_watching"
    private const val KEY_SHOW_BECAUSE_YOU_WATCHED = "show_because_you_watched"
    private const val KEY_POSTER_CORNER_STYLE = "poster_corner_style"
    private const val KEY_DETAIL_MESH_BACKDROP = "detail_mesh_backdrop"
    private const val KEY_PLAYER_AUTO_HIDE = "player_auto_hide"
    private const val KEY_PLAYER_ORIENTATION = "player_orientation"
    private const val KEY_PLAYER_SWIPE_GESTURES = "player_swipe_gestures"
    private const val KEY_FEATURED_ITEMS = "featured_items_cache"
    private const val KEY_FEATURED_CACHED_AT = "featured_items_cached_at"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Volatile
    private var appContext: Context? = null

    private lateinit var prefs: SharedPreferences

    private val _servers = MutableStateFlow<List<StreamingServer>>(emptyList())
    val servers: StateFlow<List<StreamingServer>> = _servers.asStateFlow()

    private val _animeServers = MutableStateFlow<List<AnimeStreamingServer>>(emptyList())
    val animeServers: StateFlow<List<AnimeStreamingServer>> = _animeServers.asStateFlow()

    private val _continueWatching = MutableStateFlow<List<ContinueWatchingEntry>>(emptyList())
    val continueWatching: StateFlow<List<ContinueWatchingEntry>> = _continueWatching.asStateFlow()

    private val _watchlist = MutableStateFlow<List<MyListEntry>>(emptyList())
    val watchlist: StateFlow<List<MyListEntry>> = _watchlist.asStateFlow()

    private val _favorites = MutableStateFlow<List<MyListEntry>>(emptyList())
    val favorites: StateFlow<List<MyListEntry>> = _favorites.asStateFlow()

    private val _searchHistory = MutableStateFlow<List<String>>(emptyList())
    val searchHistory: StateFlow<List<String>> = _searchHistory.asStateFlow()

    private val _preferredServerName = MutableStateFlow("vidrift")
    val preferredServerName: StateFlow<String> = _preferredServerName.asStateFlow()

    private val _preferredAnimeServerId = MutableStateFlow<String?>(null)
    val preferredAnimeServerId: StateFlow<String?> = _preferredAnimeServerId.asStateFlow()

    private val _tmdbApiKey = MutableStateFlow(BuildConfig.TMDB_API_KEY)
    val tmdbApiKey: StateFlow<String> = _tmdbApiKey.asStateFlow()

    private val _tmdbBaseUrl = MutableStateFlow(BuildConfig.TMDB_BASE_URL)
    val tmdbBaseUrl: StateFlow<String> = _tmdbBaseUrl.asStateFlow()

    private val _heroFullScreen = MutableStateFlow(false)
    val heroFullScreen: StateFlow<Boolean> = _heroFullScreen.asStateFlow()

    private val _heroAutoSlide = MutableStateFlow(true)
    val heroAutoSlide: StateFlow<Boolean> = _heroAutoSlide.asStateFlow()

    private val _heroSlideSeconds = MutableStateFlow(6)
    val heroSlideSeconds: StateFlow<Int> = _heroSlideSeconds.asStateFlow()

    private val _heroShowLogos = MutableStateFlow(true)
    val heroShowLogos: StateFlow<Boolean> = _heroShowLogos.asStateFlow()

    private val _heroShowOverview = MutableStateFlow(true)
    val heroShowOverview: StateFlow<Boolean> = _heroShowOverview.asStateFlow()

    private val _posterCardSize = MutableStateFlow(PosterCardSize.STANDARD)
    val posterCardSize: StateFlow<PosterCardSize> = _posterCardSize.asStateFlow()

    private val _showRatingBadges = MutableStateFlow(true)
    val showRatingBadges: StateFlow<Boolean> = _showRatingBadges.asStateFlow()

    private val _showPosterCaptions = MutableStateFlow(true)
    val showPosterCaptions: StateFlow<Boolean> = _showPosterCaptions.asStateFlow()

    private val _heroSlideCount = MutableStateFlow(5)
    val heroSlideCount: StateFlow<Int> = _heroSlideCount.asStateFlow()

    private val _showContinueWatching = MutableStateFlow(true)
    val showContinueWatching: StateFlow<Boolean> = _showContinueWatching.asStateFlow()

    private val _showBecauseYouWatched = MutableStateFlow(true)
    val showBecauseYouWatched: StateFlow<Boolean> = _showBecauseYouWatched.asStateFlow()

    private val _posterCornerStyle = MutableStateFlow(PosterCornerStyle.ROUNDED)
    val posterCornerStyle: StateFlow<PosterCornerStyle> = _posterCornerStyle.asStateFlow()

    private val _detailMeshBackdrop = MutableStateFlow(true)
    val detailMeshBackdrop: StateFlow<Boolean> = _detailMeshBackdrop.asStateFlow()

    private val _playerAutoHideMode = MutableStateFlow(PlayerAutoHideMode.SEC_4)
    val playerAutoHideMode: StateFlow<PlayerAutoHideMode> = _playerAutoHideMode.asStateFlow()

    private val _playerDefaultOrientation = MutableStateFlow(PlayerOrientationMode.LANDSCAPE)
    val playerDefaultOrientation: StateFlow<PlayerOrientationMode> = _playerDefaultOrientation.asStateFlow()

    private val _playerSwipeGestures = MutableStateFlow(true)
    val playerSwipeGestures: StateFlow<Boolean> = _playerSwipeGestures.asStateFlow()

    private val _featuredItems = MutableStateFlow<List<MediaItem>>(emptyList())
    val featuredItems: StateFlow<List<MediaItem>> = _featuredItems.asStateFlow()

    fun init(context: Context) {
        appContext = context.applicationContext
        if (::prefs.isInitialized) return
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        loadServers(context.applicationContext)
        loadAnimeServers(context.applicationContext)
        _continueWatching.value = decodeList(KEY_CONTINUE)
        _watchlist.value = decodeList(KEY_WATCHLIST)
        _favorites.value = decodeList(KEY_FAVORITES)
        _searchHistory.value = decodeList(KEY_SEARCH_HISTORY)
        _featuredItems.value = decodeList(KEY_FEATURED_ITEMS)
        _preferredServerName.value = prefs.getString(KEY_PREFERRED_SERVER, null)
            ?: _servers.value.firstOrNull { it.label == "Main 1" }?.name
            ?: _servers.value.firstOrNull()?.name
            ?: "vidrift"
        _tmdbApiKey.value = prefs.getString(KEY_TMDB_API_KEY, null)?.takeIf { it.isNotBlank() }
            ?: BuildConfig.TMDB_API_KEY
        _tmdbBaseUrl.value = prefs.getString(KEY_TMDB_BASE_URL, null)?.takeIf { it.isNotBlank() }
            ?: BuildConfig.TMDB_BASE_URL
        _heroFullScreen.value = prefs.getBoolean(KEY_HERO_FULLSCREEN, false)
        _heroAutoSlide.value = prefs.getBoolean(KEY_HERO_AUTO_SLIDE, true)
        _heroSlideSeconds.value = prefs.getInt(KEY_HERO_SLIDE_SECONDS, 6).coerceIn(3, 15)
        _heroShowLogos.value = prefs.getBoolean(KEY_HERO_SHOW_LOGOS, true)
        _heroShowOverview.value = prefs.getBoolean(KEY_HERO_SHOW_OVERVIEW, true)
        _posterCardSize.value = prefs.getString(KEY_POSTER_CARD_SIZE, null)
            ?.let { raw -> runCatching { PosterCardSize.valueOf(raw) }.getOrNull() }
            ?: PosterCardSize.STANDARD
        _showRatingBadges.value = prefs.getBoolean(KEY_SHOW_RATING_BADGES, true)
        _showPosterCaptions.value = prefs.getBoolean(KEY_SHOW_POSTER_CAPTIONS, true)
        _heroSlideCount.value = prefs.getInt(KEY_HERO_SLIDE_COUNT, 5).coerceIn(3, 8)
        _showContinueWatching.value = prefs.getBoolean(KEY_SHOW_CONTINUE_WATCHING, true)
        _showBecauseYouWatched.value = prefs.getBoolean(KEY_SHOW_BECAUSE_YOU_WATCHED, true)
        _posterCornerStyle.value = prefs.getString(KEY_POSTER_CORNER_STYLE, null)
            ?.let { raw -> runCatching { PosterCornerStyle.valueOf(raw) }.getOrNull() }
            ?: PosterCornerStyle.ROUNDED
        _detailMeshBackdrop.value = prefs.getBoolean(KEY_DETAIL_MESH_BACKDROP, true)
        _playerAutoHideMode.value = prefs.getString(KEY_PLAYER_AUTO_HIDE, null)
            ?.let { raw -> runCatching { PlayerAutoHideMode.valueOf(raw) }.getOrNull() }
            ?: PlayerAutoHideMode.SEC_4
        _playerDefaultOrientation.value = prefs.getString(KEY_PLAYER_ORIENTATION, null)
            ?.let { raw -> runCatching { PlayerOrientationMode.valueOf(raw) }.getOrNull() }
            ?: PlayerOrientationMode.LANDSCAPE
        _playerSwipeGestures.value = prefs.getBoolean(KEY_PLAYER_SWIPE_GESTURES, true)
    }

    fun setHeroFullScreen(enabled: Boolean) {
        _heroFullScreen.value = enabled
        if (::prefs.isInitialized) prefs.edit().putBoolean(KEY_HERO_FULLSCREEN, enabled).apply()
    }

    fun setHeroAutoSlide(enabled: Boolean) {
        _heroAutoSlide.value = enabled
        if (::prefs.isInitialized) prefs.edit().putBoolean(KEY_HERO_AUTO_SLIDE, enabled).apply()
    }

    fun setHeroSlideSeconds(seconds: Int) {
        val clamped = seconds.coerceIn(3, 15)
        _heroSlideSeconds.value = clamped
        if (::prefs.isInitialized) prefs.edit().putInt(KEY_HERO_SLIDE_SECONDS, clamped).apply()
    }

    fun setHeroShowLogos(enabled: Boolean) {
        _heroShowLogos.value = enabled
        if (::prefs.isInitialized) prefs.edit().putBoolean(KEY_HERO_SHOW_LOGOS, enabled).apply()
    }

    fun setHeroShowOverview(enabled: Boolean) {
        _heroShowOverview.value = enabled
        if (::prefs.isInitialized) prefs.edit().putBoolean(KEY_HERO_SHOW_OVERVIEW, enabled).apply()
    }

    fun setPosterCardSize(size: PosterCardSize) {
        _posterCardSize.value = size
        if (::prefs.isInitialized) prefs.edit().putString(KEY_POSTER_CARD_SIZE, size.name).apply()
    }

    fun setShowRatingBadges(enabled: Boolean) {
        _showRatingBadges.value = enabled
        if (::prefs.isInitialized) prefs.edit().putBoolean(KEY_SHOW_RATING_BADGES, enabled).apply()
    }

    fun setShowPosterCaptions(enabled: Boolean) {
        _showPosterCaptions.value = enabled
        if (::prefs.isInitialized) prefs.edit().putBoolean(KEY_SHOW_POSTER_CAPTIONS, enabled).apply()
    }

    fun setHeroSlideCount(count: Int) {
        val clamped = count.coerceIn(3, 8)
        _heroSlideCount.value = clamped
        if (::prefs.isInitialized) prefs.edit().putInt(KEY_HERO_SLIDE_COUNT, clamped).apply()
    }

    fun setShowContinueWatching(enabled: Boolean) {
        _showContinueWatching.value = enabled
        if (::prefs.isInitialized) prefs.edit().putBoolean(KEY_SHOW_CONTINUE_WATCHING, enabled).apply()
    }

    fun setShowBecauseYouWatched(enabled: Boolean) {
        _showBecauseYouWatched.value = enabled
        if (::prefs.isInitialized) prefs.edit().putBoolean(KEY_SHOW_BECAUSE_YOU_WATCHED, enabled).apply()
    }

    fun setPosterCornerStyle(style: PosterCornerStyle) {
        _posterCornerStyle.value = style
        if (::prefs.isInitialized) prefs.edit().putString(KEY_POSTER_CORNER_STYLE, style.name).apply()
    }

    fun setDetailMeshBackdrop(enabled: Boolean) {
        _detailMeshBackdrop.value = enabled
        if (::prefs.isInitialized) prefs.edit().putBoolean(KEY_DETAIL_MESH_BACKDROP, enabled).apply()
    }

    fun setPlayerAutoHideMode(mode: PlayerAutoHideMode) {
        _playerAutoHideMode.value = mode
        if (::prefs.isInitialized) prefs.edit().putString(KEY_PLAYER_AUTO_HIDE, mode.name).apply()
    }

    fun setPlayerDefaultOrientation(mode: PlayerOrientationMode) {
        _playerDefaultOrientation.value = mode
        if (::prefs.isInitialized) prefs.edit().putString(KEY_PLAYER_ORIENTATION, mode.name).apply()
    }

    fun setPlayerSwipeGestures(enabled: Boolean) {
        _playerSwipeGestures.value = enabled
        if (::prefs.isInitialized) prefs.edit().putBoolean(KEY_PLAYER_SWIPE_GESTURES, enabled).apply()
    }

    private fun loadServers(context: Context) {
        val parsed = runCatching {
            val raw = context.assets.open("servers.json").bufferedReader().use { it.readText() }
            json.decodeFromString<ServersFile>(raw).servers.filter { it.active }
        }.getOrDefault(emptyList())
        _servers.value = parsed
    }

    private fun loadAnimeServers(context: Context) {
        val parsed = runCatching {
            val raw = context.assets.open("animeServers.json").bufferedReader().use { it.readText() }
            json.decodeFromString<AnimeServersFile>(raw).providers.sortedBy { it.priority }
        }.getOrDefault(emptyList())
        _animeServers.value = parsed
        val active = parsed.filter { it.canPlay }
        val saved = prefs.getString(KEY_PREFERRED_ANIME_SERVER, null)
        _preferredAnimeServerId.value = saved?.takeIf { id -> active.any { it.id == id } }
            ?: active.firstOrNull()?.id
    }

    fun currentApiKey(): String = _tmdbApiKey.value.ifBlank { BuildConfig.TMDB_API_KEY }
    fun currentBaseUrl(): String = _tmdbBaseUrl.value.ifBlank { BuildConfig.TMDB_BASE_URL }

    fun setTmdbConfig(apiKey: String, baseUrl: String) {
        val cleanKey = apiKey.trim()
        val cleanUrl = baseUrl.trim().trimEnd('/').ifBlank { BuildConfig.TMDB_BASE_URL }
        _tmdbApiKey.value = cleanKey.ifBlank { BuildConfig.TMDB_API_KEY }
        _tmdbBaseUrl.value = cleanUrl
        if (::prefs.isInitialized) {
            prefs.edit()
                .putString(KEY_TMDB_API_KEY, cleanKey)
                .putString(KEY_TMDB_BASE_URL, cleanUrl)
                .apply()
        }
    }

    fun serversFor(mediaType: String): List<StreamingServer> = _servers.value.filter {
        if (mediaType == "movie") it.moviePattern.isNotBlank() else it.tvPattern.isNotBlank()
    }

    fun defaultServerFor(mediaType: String): StreamingServer? {
        val list = serversFor(mediaType)
        return list.firstOrNull { it.name == _preferredServerName.value }
            ?: list.firstOrNull { it.label == "Main 1" }
            ?: list.firstOrNull()
    }

    fun setPreferredServer(serverName: String) {
        _preferredServerName.value = serverName
        if (::prefs.isInitialized) {
            prefs.edit().putString(KEY_PREFERRED_SERVER, serverName).apply()
        }
    }

    fun availableAnimeServers(): List<AnimeStreamingServer> = _animeServers.value.filter { it.canPlay }

    fun defaultAnimeServer(): AnimeStreamingServer? {
        val enabled = availableAnimeServers()
        return enabled.firstOrNull { it.id == _preferredAnimeServerId.value } ?: enabled.firstOrNull()
    }

    fun setPreferredAnimeServer(serverId: String) {
        _preferredAnimeServerId.value = serverId
        if (::prefs.isInitialized) prefs.edit().putString(KEY_PREFERRED_ANIME_SERVER, serverId).apply()
    }

    fun buildAnimeEmbedUrl(
        server: AnimeStreamingServer,
        aniListId: Int,
        episode: Int,
        language: String,
    ): String? {
        if (!server.canPlay || aniListId <= 0 || episode <= 0) return null
        val selectedLanguage = language.lowercase().takeIf { it in server.supportedLanguages } ?: return null
        val url = server.urlTemplate
            .replace("{anilistId}", aniListId.toString())
            .replace("{episode}", episode.toString())
            .replace("{language}", selectedLanguage)
        if ("{anilistId}" in url || "{episode}" in url || "{language}" in url) return null
        return url.takeIf { it.startsWith("https://") }
    }

    fun buildEmbedUrl(
        server: StreamingServer,
        mediaId: Int,
        mediaType: String,
        season: Int = 1,
        episode: Int = 1,
        imdbId: String? = null,
    ): String {
        val pattern = if (mediaType == "movie") server.moviePattern else server.tvPattern
        return pattern
            .replace("{tmdbId}", mediaId.toString())
            .replace("{imdbId}", imdbId.orEmpty())
            .replace("{season}", season.coerceAtLeast(1).toString())
            .replace("{episode}", episode.coerceAtLeast(1).toString())
            .replace("{hex}", "dc2626")
            .replace("{logo}", URLEncoder.encode("", "UTF-8"))
            .replace("{backbutton}", URLEncoder.encode("", "UTF-8"))
    }

    fun recordContinueWatching(entry: ContinueWatchingEntry) {
        val updated = (_continueWatching.value.filterNot {
            it.id == entry.id && it.mediaType == entry.mediaType
        }).toMutableList()
        updated.add(0, entry.copy(timestamp = System.currentTimeMillis()))
        val trimmed = updated.take(30)
        _continueWatching.value = trimmed
        saveList(KEY_CONTINUE, trimmed)
        appContext?.let(OneFlixWidgets::refreshContinueWatching)
    }

    fun removeContinueWatching(id: Int, mediaType: String) {
        val updated = _continueWatching.value.filterNot { it.id == id && it.mediaType == mediaType }
        _continueWatching.value = updated
        saveList(KEY_CONTINUE, updated)
        appContext?.let(OneFlixWidgets::refreshContinueWatching)
    }

    fun clearContinueWatching() {
        _continueWatching.value = emptyList()
        saveList(KEY_CONTINUE, emptyList<ContinueWatchingEntry>())
        appContext?.let(OneFlixWidgets::refreshContinueWatching)
    }

    fun isInWatchlist(id: Int, mediaType: String): Boolean =
        _watchlist.value.any { it.id == id && it.mediaType == mediaType }

    fun toggleWatchlist(item: MyListEntry): Boolean {
        val exists = isInWatchlist(item.id, item.mediaType)
        val updated = if (exists) {
            _watchlist.value.filterNot { it.id == item.id && it.mediaType == item.mediaType }
        } else {
            listOf(item.copy(addedAt = System.currentTimeMillis())) + _watchlist.value
        }
        _watchlist.value = updated
        saveList(KEY_WATCHLIST, updated)
        appContext?.let(OneFlixWidgets::refreshMyList)
        return !exists
    }

    fun isFavorite(id: Int, mediaType: String): Boolean =
        _favorites.value.any { it.id == id && it.mediaType == mediaType }

    fun toggleFavorite(item: MyListEntry): Boolean {
        val exists = isFavorite(item.id, item.mediaType)
        val updated = if (exists) {
            _favorites.value.filterNot { it.id == item.id && it.mediaType == item.mediaType }
        } else {
            listOf(item.copy(addedAt = System.currentTimeMillis())) + _favorites.value
        }
        _favorites.value = updated
        saveList(KEY_FAVORITES, updated)
        appContext?.let(OneFlixWidgets::refreshMyList)
        return !exists
    }

    fun cacheFeaturedItems(items: List<MediaItem>) {
        if (items.isEmpty()) return
        val capped = items.take(8)
        _featuredItems.value = capped
        saveList(KEY_FEATURED_ITEMS, capped)
        if (::prefs.isInitialized) {
            prefs.edit().putLong(KEY_FEATURED_CACHED_AT, System.currentTimeMillis()).apply()
        }
        appContext?.let(OneFlixWidgets::refreshFeatured)
    }

    fun featuredCacheAgeMs(): Long {
        if (!::prefs.isInitialized) return Long.MAX_VALUE
        val cachedAt = prefs.getLong(KEY_FEATURED_CACHED_AT, 0L)
        if (cachedAt <= 0L) return Long.MAX_VALUE
        return (System.currentTimeMillis() - cachedAt).coerceAtLeast(0L)
    }

    fun recordSearch(query: String) {
        val q = query.trim()
        if (q.isBlank()) return
        val updated = (listOf(q) + _searchHistory.value.filterNot { it.equals(q, ignoreCase = true) }).take(15)
        _searchHistory.value = updated
        saveList(KEY_SEARCH_HISTORY, updated)
    }

    fun removeSearch(query: String) {
        val updated = _searchHistory.value.filterNot { it == query }
        _searchHistory.value = updated
        saveList(KEY_SEARCH_HISTORY, updated)
    }

    fun clearSearchHistory() {
        _searchHistory.value = emptyList()
        saveList(KEY_SEARCH_HISTORY, emptyList<String>())
    }

    private inline fun <reified T> decodeList(key: String): List<T> {
        val raw = getRawPref(key) ?: return emptyList()
        return runCatching { json.decodeFromString<List<T>>(raw) }.getOrDefault(emptyList())
    }

    private inline fun <reified T> saveList(key: String, list: List<T>) {
        putRawPref(key, json.encodeToString(list))
    }

    private fun getRawPref(key: String): String? =
        if (::prefs.isInitialized) prefs.getString(key, null) else null

    private fun putRawPref(key: String, value: String) {
        if (::prefs.isInitialized) prefs.edit().putString(key, value).apply()
    }
}
