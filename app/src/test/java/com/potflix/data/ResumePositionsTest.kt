package com.potflix.data

import com.potflix.data.repository.resumePosition
import com.potflix.domain.model.Movie
import org.junit.Assert.assertEquals
import org.junit.Test

class ResumePositionsTest {
    private val show = "http://server/Show/"
    private val ep1 = "http://server/Show/S01E01%20x.mkv"
    private val ep2 = "http://server/Show/S01E02.mkv"
    private val history = listOf(
        Movie(title = "Show", url = show, type = "tv", playbackPosition = 90_000, lastPlayedStreamUrl = ep1)
    )

    @Test
    fun seriesPositionOnlyAppliesToItsOwnEpisode() {
        assertEquals(90_000L, resumePosition(show, ep1, history) { null })
        assertEquals(0L, resumePosition(show, ep2, history) { null })
        assertEquals(5_000L, resumePosition(show, ep2, history) { url -> 5_000L.takeIf { url == ep2 } })
    }

    @Test
    fun encodedAndPlainLinksAreTheSameVideo() {
        assertEquals(90_000L, resumePosition(show, "http://server/Show/S01E01 x.mkv", history) { null })
    }

    @Test
    fun downloadedMovieContinuesFromTheStreamedPosition() {
        val url = "http://server/Movie.mkv"
        val watched = listOf(Movie(title = "Movie", url = url, type = "movie", playbackPosition = 70_000, lastPlayedStreamUrl = url))
        assertEquals(70_000L, resumePosition(url, "/storage/Movie.mkv", watched) { null })
    }

    @Test
    fun videoOutsideTheHistoryUsesItsSavedPosition() {
        assertEquals(8_000L, resumePosition(show, ep1, emptyList()) { 8_000L })
        assertEquals(0L, resumePosition(show, ep1, emptyList()) { null })
    }
}
