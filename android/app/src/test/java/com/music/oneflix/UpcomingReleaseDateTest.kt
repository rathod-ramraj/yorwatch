package com.music.ONEFLIX

import com.music.ONEFLIX.stream.data.MediaItem
import com.music.ONEFLIX.stream.data.formatUpcomingReleaseDate
import com.music.ONEFLIX.stream.data.isMediaUnreleased
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class UpcomingReleaseDateTest {

    private val today = LocalDate.of(2026, 12, 5)

    @Test
    fun `returns formatted date for unreleased future movie and tv show`() {
        assertEquals("Dec 25, 2026", formatUpcomingReleaseDate("2026-12-25", today))
        assertEquals("Feb 14, 2027", formatUpcomingReleaseDate("2027-02-14", today))

        val futureMovie = MediaItem(id = 1, title = "Future Movie", releaseDate = "2026-12-25")
        val futureTv = MediaItem(id = 2, name = "Future Show", firstAirDate = "2027-01-08")
        assertEquals("Dec 25, 2026", futureMovie.upcomingReleaseDateText(today))
        assertEquals("Jan 8, 2027", futureTv.upcomingReleaseDateText(today))
    }

    @Test
    fun `returns null for already released, today, blank, or invalid dates`() {
        assertNull(formatUpcomingReleaseDate("2026-12-05", today))
        assertNull(formatUpcomingReleaseDate("2025-07-10", today))
        assertNull(formatUpcomingReleaseDate("", today))
        assertNull(formatUpcomingReleaseDate(null, today))
        assertNull(formatUpcomingReleaseDate("2027", today))

        val releasedMovie = MediaItem(id = 3, title = "Released", releaseDate = "2024-05-01")
        assertNull(releasedMovie.upcomingReleaseDateText(today))
    }

    @Test
    fun `detects unreleased status for future dates and unscheduled production statuses`() {
        assertTrue(isMediaUnreleased("2026-12-25", "Released", today))
        assertTrue(isMediaUnreleased(null, "In Production", today))
        assertTrue(isMediaUnreleased("", "Planned", today))
        assertFalse(isMediaUnreleased("2026-12-05", "Released", today))
        assertFalse(isMediaUnreleased("2020-01-01", "Returning Series", today))
        assertFalse(isMediaUnreleased(null, null, today))

        assertTrue(MediaItem(id = 4, name = "Future Anime", firstAirDate = "2027-04-01", isAnime = true).isUnreleased(today))
        assertFalse(MediaItem(id = 5, title = "Old Movie", releaseDate = "2024-01-01").isUnreleased(today))
    }
}
