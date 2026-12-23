package com.potflix.data

import com.potflix.data.remote.MovedFileFinder
import com.potflix.data.remote.ScrapedEntry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MovedFileFinderTest {
    private val base = "http://s/MOVIES/%282026%29/"
    private fun enc(name: String) = name.replace(" ", "%20").replace("(", "%28").replace(")", "%29")
        .replace("[", "%5B").replace("]", "%5D")
    private fun dir(name: String) = ScrapedEntry(name, base + enc(name) + "/", isDirectory = true)
    private fun video(folder: String, name: String) =
        ScrapedEntry(name, folder + enc(name), isDirectory = false, isVideo = true)

    @Test
    fun findsARenamedFolderWithTheSameTitleAndYear() = runBlocking {
        val newFolder = base + "Kattalan%20%282026%29%201080p%20%5BDual%20Audio%5D/"
        val newFile = video(newFolder, "Kattalan (2026) Dual Audio 1080p.mkv")
        val listings = mapOf(
            base to listOf(dir("Kattala (2025) 720p"), dir("Kattalan (2026) 1080p [Dual Audio]")),
            newFolder to listOf(newFile)
        )
        val old = base + "Kattalan%20%282026%29%201080p%20HDTC/Kattalan%20%282026%29%20HDTC.mkv"
        val found = MovedFileFinder.find(old) { url -> listings[url] ?: error("404 $url") }
        assertEquals(newFile.url, found)
    }

    @Test
    fun findsTheSameEpisodeWhenFilesInASeasonAreRenamed() = runBlocking {
        val season = "http://s/TV/Show%20%28TV%20Series%202020%29/Season%201/"
        val listing = listOf(video(season, "Show S01E01 1080p.mkv"), video(season, "Show S01E02 1080p.mkv"))
        val found = MovedFileFinder.find(season + "Show.S01E02.720p.mkv") { url ->
            if (url == season) listing else error("404")
        }
        assertEquals(listing[1].url, found)
    }

    @Test
    fun givesUpRatherThanPlayingTheWrongTitle() = runBlocking {
        val listings = mapOf(base to listOf(dir("Other Film (2026) 1080p")))
        val found = MovedFileFinder.find(base + "Kattalan%20%282026%29/K.mkv") { url -> listings[url] ?: error("404") }
        assertNull(found)
    }
}
