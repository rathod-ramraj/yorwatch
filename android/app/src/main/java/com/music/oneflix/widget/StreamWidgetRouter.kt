package com.music.ONEFLIX.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.music.ONEFLIX.MainActivity
import com.music.ONEFLIX.stream.data.ContinueWatchingEntry
import com.music.ONEFLIX.stream.data.MediaItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

sealed interface StreamDeepAction {
    data class OpenTab(
        val tabIndex: Int,
        val openSearch: Boolean = false,
        val openMyList: Boolean = false,
    ) : StreamDeepAction

    data class OpenDetail(
        val mediaId: Int,
        val mediaType: String,
        val title: String,
        val posterPath: String? = null,
        val backdropPath: String? = null,
        val isAnime: Boolean = false,
        val aniListId: Int? = null,
    ) : StreamDeepAction

    data class ResumePlayback(val entry: ContinueWatchingEntry) : StreamDeepAction

    data class PlayFeatured(val item: MediaItem) : StreamDeepAction
}

object StreamDeepLink {
    const val TAB_HOME = 0
    const val TAB_MOVIES = 1
    const val TAB_TV = 2
    const val TAB_ANIME = 3

    private const val ACTION_OPEN = "com.music.ONEFLIX.action.STREAM_WIDGET_LINK"
    private const val EXTRA_KIND = "stream_link_kind"
    private const val EXTRA_TAB = "stream_link_tab"
    private const val EXTRA_SEARCH = "stream_link_search"
    private const val EXTRA_MY_LIST = "stream_link_my_list"
    private const val EXTRA_MEDIA_ID = "stream_link_media_id"
    private const val EXTRA_MEDIA_TYPE = "stream_link_media_type"
    private const val EXTRA_TITLE = "stream_link_title"
    private const val EXTRA_POSTER = "stream_link_poster"
    private const val EXTRA_BACKDROP = "stream_link_backdrop"
    private const val EXTRA_ANIME = "stream_link_anime"
    private const val EXTRA_ANILIST_ID = "stream_link_anilist_id"
    private const val EXTRA_JSON = "stream_link_json"

    private const val KIND_TAB = "tab"
    private const val KIND_DETAIL = "detail"
    private const val KIND_RESUME = "resume"
    private const val KIND_PLAY_FEATURED = "play_featured"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _pending = MutableStateFlow<StreamDeepAction?>(null)
    val pending: StateFlow<StreamDeepAction?> = _pending.asStateFlow()

    fun consume(intent: Intent?) {
        if (intent?.action != ACTION_OPEN) return
        val parsed = when (intent.getStringExtra(EXTRA_KIND)) {
            KIND_TAB -> StreamDeepAction.OpenTab(
                tabIndex = intent.getIntExtra(EXTRA_TAB, TAB_HOME),
                openSearch = intent.getBooleanExtra(EXTRA_SEARCH, false),
                openMyList = intent.getBooleanExtra(EXTRA_MY_LIST, false),
            )
            KIND_DETAIL -> {
                val id = intent.getIntExtra(EXTRA_MEDIA_ID, -1)
                val type = intent.getStringExtra(EXTRA_MEDIA_TYPE)
                val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
                if (id <= 0 || type.isNullOrBlank()) null
                else StreamDeepAction.OpenDetail(
                    mediaId = id,
                    mediaType = type,
                    title = title,
                    posterPath = intent.getStringExtra(EXTRA_POSTER),
                    backdropPath = intent.getStringExtra(EXTRA_BACKDROP),
                    isAnime = intent.getBooleanExtra(EXTRA_ANIME, false),
                    aniListId = intent.getIntExtra(EXTRA_ANILIST_ID, -1).takeIf { it > 0 },
                )
            }
            KIND_RESUME -> intent.getStringExtra(EXTRA_JSON)
                ?.let { raw -> runCatching { json.decodeFromString<ContinueWatchingEntry>(raw) }.getOrNull() }
                ?.let { StreamDeepAction.ResumePlayback(it) }
            KIND_PLAY_FEATURED -> intent.getStringExtra(EXTRA_JSON)
                ?.let { raw -> runCatching { json.decodeFromString<MediaItem>(raw) }.getOrNull() }
                ?.let { StreamDeepAction.PlayFeatured(it) }
            else -> null
        }
        if (parsed != null) {
            _pending.value = parsed
            intent.removeExtra(EXTRA_KIND)
        }
    }

    fun clear() {
        _pending.value = null
    }

    fun openTabPendingIntent(
        context: Context,
        requestCode: Int,
        tabIndex: Int = TAB_HOME,
        openSearch: Boolean = false,
        openMyList: Boolean = false,
    ): PendingIntent = buildPendingIntent(
        context = context,
        requestCode = requestCode,
        uri = "oneflix://widget/tab/$tabIndex?search=$openSearch&mylist=$openMyList",
    ) {
        putExtra(EXTRA_KIND, KIND_TAB)
        putExtra(EXTRA_TAB, tabIndex)
        putExtra(EXTRA_SEARCH, openSearch)
        putExtra(EXTRA_MY_LIST, openMyList)
    }

    fun openDetailPendingIntent(
        context: Context,
        requestCode: Int,
        mediaId: Int,
        mediaType: String,
        title: String,
        posterPath: String? = null,
        backdropPath: String? = null,
        isAnime: Boolean = false,
        aniListId: Int? = null,
    ): PendingIntent = buildPendingIntent(
        context = context,
        requestCode = requestCode,
        uri = "oneflix://widget/detail/$mediaType/$mediaId",
    ) {
        putExtra(EXTRA_KIND, KIND_DETAIL)
        putExtra(EXTRA_MEDIA_ID, mediaId)
        putExtra(EXTRA_MEDIA_TYPE, mediaType)
        putExtra(EXTRA_TITLE, title)
        posterPath?.let { putExtra(EXTRA_POSTER, it) }
        backdropPath?.let { putExtra(EXTRA_BACKDROP, it) }
        putExtra(EXTRA_ANIME, isAnime)
        aniListId?.let { putExtra(EXTRA_ANILIST_ID, it) }
    }

    fun resumePendingIntent(
        context: Context,
        requestCode: Int,
        entry: ContinueWatchingEntry,
    ): PendingIntent = buildPendingIntent(
        context = context,
        requestCode = requestCode,
        uri = "oneflix://widget/resume/${entry.mediaType}/${entry.id}",
    ) {
        putExtra(EXTRA_KIND, KIND_RESUME)
        putExtra(EXTRA_JSON, json.encodeToString(entry))
    }

    fun playFeaturedPendingIntent(
        context: Context,
        requestCode: Int,
        item: MediaItem,
    ): PendingIntent = buildPendingIntent(
        context = context,
        requestCode = requestCode,
        uri = "oneflix://widget/play/${item.resolvedMediaType}/${item.id}",
    ) {
        putExtra(EXTRA_KIND, KIND_PLAY_FEATURED)
        putExtra(EXTRA_JSON, json.encodeToString(item))
    }

    private inline fun buildPendingIntent(
        context: Context,
        requestCode: Int,
        uri: String,
        configure: Intent.() -> Unit,
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_OPEN
            data = Uri.parse(uri)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            configure()
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
