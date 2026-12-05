package com.music.ONEFLIX

import com.music.ONEFLIX.stream.data.MediaItem
import com.music.ONEFLIX.stream.data.MyListEntry
import com.music.ONEFLIX.stream.data.SearchMultiItem
import com.music.ONEFLIX.stream.data.isAnimeEntry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnimeDetectionTest {

    @Test
    fun `detects Japanese animation movies and shows regardless of entry point`() {
        val animeMovieFromHome = MediaItem(
            id = 10,
            title = "Suzume",
            mediaType = "movie",
            genreIds = listOf(16, 12),
            originalLanguage = "ja",
            isAnime = false,
        )
        assertTrue(animeMovieFromHome.isDetectedAnime)

        val animeMovieFromSearch = SearchMultiItem(
            id = 11,
            mediaType = "movie",
            title = "Your Name.",
            genreIds = listOf(16, 18),
            originalLanguage = "ja",
            isAnime = false,
        ).toMediaItem()
        assertTrue(animeMovieFromSearch.isAnime)
        assertTrue(animeMovieFromSearch.isDetectedAnime)

        assertTrue(isAnimeEntry(explicitFlag = false, genreIds = listOf(16), originalLanguage = "en", originCountries = listOf("JP")))
        assertTrue(MyListEntry(id = 12, mediaType = "movie", title = "Spirited Away", isAnime = true).toMediaItem().isAnime)
    }

    @Test
    fun `does not flag non-Japanese animated movies as anime`() {
        val pixarMovie = MediaItem(
            id = 20,
            title = "Inside Out 2",
            mediaType = "movie",
            genreIds = listOf(16, 10751),
            originalLanguage = "en",
            isAnime = false,
        )
        assertFalse(pixarMovie.isDetectedAnime)
        assertFalse(isAnimeEntry(explicitFlag = false, genreIds = listOf(16), originalLanguage = "en", originCountries = listOf("US")))
    }
}
