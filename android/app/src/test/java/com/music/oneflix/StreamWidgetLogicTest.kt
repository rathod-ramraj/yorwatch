package com.music.ONEFLIX

import com.music.ONEFLIX.stream.data.MyListEntry
import com.music.ONEFLIX.widget.OneFlixWidgets
import com.music.ONEFLIX.widget.WidgetDimsDp
import com.music.ONEFLIX.widget.WidgetSizeTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamWidgetLogicTest {

    @Test
    fun `classifySize distinguishes 2x2 small, 4x2 medium, and 4x4 large layouts`() {
        assertEquals(WidgetSizeTier.SMALL, OneFlixWidgets.classifySize(WidgetDimsDp(140, 120)))
        assertEquals(WidgetSizeTier.SMALL, OneFlixWidgets.classifySize(WidgetDimsDp(180, 150)))
        assertEquals(WidgetSizeTier.MEDIUM, OneFlixWidgets.classifySize(WidgetDimsDp(250, 120)))
        assertEquals(WidgetSizeTier.MEDIUM, OneFlixWidgets.classifySize(WidgetDimsDp(320, 170)))
        assertEquals(WidgetSizeTier.LARGE, OneFlixWidgets.classifySize(WidgetDimsDp(280, 240)))
        assertEquals(WidgetSizeTier.LARGE, OneFlixWidgets.classifySize(WidgetDimsDp(180, 220)))
    }

    @Test
    fun `saved list entry preserves anime and media metadata for widget deep links`() {
        val anime = MyListEntry(
            id = 12345,
            mediaType = "tv",
            title = "Solo Leveling",
            posterPath = "/poster.jpg",
            backdropPath = "/backdrop.jpg",
            voteAverage = 8.6,
            releaseDate = "2024-01-07",
            isAnime = true,
            aniListId = 151807,
        )
        val media = anime.toMediaItem()
        assertEquals("Solo Leveling", media.displayTitle)
        assertEquals("tv", media.resolvedMediaType)
        assertTrue(media.isDetectedAnime)
        assertEquals(151807, media.aniListId)

        val movie = MyListEntry(
            id = 999,
            mediaType = "movie",
            title = "Inception",
            posterPath = "/inc.jpg",
            releaseDate = "2010-07-16",
            isAnime = false,
        )
        assertFalse(movie.toMediaItem().isDetectedAnime)
        assertEquals("movie", movie.toMediaItem().resolvedMediaType)
    }
}
