package com.potflix.data.remote

import com.potflix.data.repository.parseEpisodeNumbers
import java.net.URLDecoder

/**
 * The servers rename folders as better copies arrive ("Kattalan (2026) 1080p HDTC" becomes
 * "Kattalan (2026) 1080p [Dual Audio]"), so links in the bundled catalogue go stale and play
 * fails with 404. This finds where a video went: the same title and year in the same parent
 * folder, or a renamed file in the same folder.
 */
object MovedFileFinder {

    /** Returns the video's new address, or null if it can't be found. */
    suspend fun find(oldUrl: String): String? = find(oldUrl) { PotFlixScraper.fetchDirectory(it) }

    internal suspend fun find(oldUrl: String, list: suspend (String) -> List<ScrapedEntry>): String? {
        val clean = oldUrl.substringBefore('?')
        val folderUrl = clean.substringBeforeLast('/') + "/"
        val fileName = decode(clean.substringAfterLast('/'))
        val folderName = decode(folderUrl.trimEnd('/').substringAfterLast('/'))
        val parentUrl = folderUrl.trimEnd('/').substringBeforeLast('/') + "/"

        // 1. The folder is still there and the file inside was renamed.
        runCatching { list(folderUrl) }.getOrNull()?.let { entries ->
            return pickVideo(entries, fileName)?.takeIf { it != oldUrl }
        }

        // 2. The folder was renamed: find the same title and year next to where it was.
        val key = titleKey(folderName) ?: return null
        val renamed = runCatching { list(parentUrl) }.getOrNull().orEmpty()
            .filter { it.isDirectory && titleKey(decode(it.name)) == key }
        for (folder in renamed) {
            val entries = runCatching { list(folder.url) }.getOrNull() ?: continue
            pickVideo(entries, fileName)?.let { return it }
        }
        return null
    }

    /** The video in [entries] that replaces [oldFileName]. */
    internal fun pickVideo(entries: List<ScrapedEntry>, oldFileName: String): String? {
        val videos = entries.filter { it.isVideo }
        if (videos.isEmpty()) return null
        val oldEpisode = parseEpisodeNumbers(oldFileName)
        if (oldEpisode.episode != null) {
            // An episode: it must be the same episode, never just any file in the season.
            return videos.firstOrNull {
                val numbers = parseEpisodeNumbers(decode(it.name))
                numbers.episode == oldEpisode.episode && (oldEpisode.season == null || numbers.season == null || numbers.season == oldEpisode.season)
            }?.url
        }
        val key = titleKey(oldFileName)
        return videos.firstOrNull { key != null && titleKey(decode(it.name)) == key }?.url
            ?: videos.singleOrNull()?.url
    }

    /** "Kattalan (2026) 1080p HDTC" → "kattalan|2026"; null when the name has no year. */
    internal fun titleKey(name: String): String? {
        val match = TITLE_AND_YEAR.find(name) ?: return null
        val title = match.groupValues[1].lowercase().filter { it.isLetterOrDigit() }
        return if (title.isEmpty()) null else "$title|${match.groupValues[2]}"
    }

    private val TITLE_AND_YEAR = Regex("""^(.+?)\s*\((?:TV(?:\s+Mini)?\s+Series\s+)?(\d{4})""", RegexOption.IGNORE_CASE)

    private fun decode(s: String): String = runCatching { URLDecoder.decode(s.replace("+", "%2B"), "UTF-8") }.getOrDefault(s)
}
