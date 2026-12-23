package com.potflix.presentation.player

import com.potflix.util.PlayerTrack
import com.potflix.util.audioChoiceOf
import com.potflix.util.findChosenAudio
import com.potflix.util.showKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlayerMemoryTest {
    private val firstEpisode = listOf(PlayerTrack(1, "Track 1 (jpn)", "jpn"), PlayerTrack(2, "Dub (eng)", "eng"))

    @Test
    fun followsTheLanguageWhenTheNextFileOrdersOrTagsItDifferently() {
        val english = audioChoiceOf(firstEpisode, 2)!!
        val next = listOf(PlayerTrack(1, "Stereo (en)", "en"), PlayerTrack(2, "Track 2 (ja)", "ja"))
        assertEquals(1, findChosenAudio(next, english)?.id)
        assertNull(findChosenAudio(listOf(PlayerTrack(1, "Track 1 (jpn)", "jpn")), english))
    }

    @Test
    fun namePicksBetweenTracksInOneLanguage() {
        val main = audioChoiceOf(listOf(PlayerTrack(1, "Main (eng)", "eng")), 1)!!
        val next = listOf(PlayerTrack(1, "Commentary (eng)", "eng"), PlayerTrack(2, "Main (eng)", "eng"))
        assertEquals(2, findChosenAudio(next, main)?.id)
    }

    @Test
    fun untaggedTracksUseTheirOrder() {
        val untagged = listOf(PlayerTrack(1, "Track 1"), PlayerTrack(2, "Track 2"))
        assertEquals(2, findChosenAudio(untagged, audioChoiceOf(untagged, 2)!!)?.id)
        assertNull(findChosenAudio(untagged.take(1), audioChoiceOf(untagged, 2)!!))
    }

    @Test
    fun everyEpisodeTitleLeadsToTheSameShow() {
        assertEquals("magi", showKey("Magi • Episode 2"))
        assertEquals("magi", showKey("Magi - S1E5 - The Duel"))
        assertEquals("magi", showKey("Magi"))
    }

    @Test
    fun episodeRowsCountSeasonHeadings() {
        assertEquals(1, episodeRowIndex(listOf(12, 10), 0))
        assertEquals(12, episodeRowIndex(listOf(12, 10), 11))
        assertEquals(14, episodeRowIndex(listOf(12, 10), 12))
        assertEquals(0, episodeRowIndex(listOf(12, 10), -1))
    }
}
