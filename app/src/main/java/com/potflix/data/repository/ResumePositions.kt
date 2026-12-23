package com.potflix.data.repository

import android.content.SharedPreferences
import com.potflix.domain.model.Movie

private val SINGLE_VIDEO_EXTENSIONS = listOf(".mkv", ".mp4", ".avi", ".webm")

/** The same video can be linked with or without percent-encoding; both must find one position. */
internal fun streamKey(url: String): String = try {
    java.net.URLDecoder.decode(url.replace("+", "%2B"), "UTF-8")
} catch (e: IllegalArgumentException) {
    url
}

/**
 * Where [streamUrl] should start, in milliseconds. A history entry holds one position per title,
 * so for a series it only counts for the episode it was saved from; the other episodes use
 * [savedPosition], which looks up the position kept for each video.
 */
internal fun resumePosition(
    movieUrl: String,
    streamUrl: String,
    history: List<Movie>,
    savedPosition: (String) -> Long?
): Long {
    val entry = history.find { it.url == movieUrl }
    // A title that is one video file has one position, even when a downloaded copy is played.
    val isSingleVideo = SINGLE_VIDEO_EXTENSIONS.any { movieUrl.endsWith(it, ignoreCase = true) }
    val entryIsThisVideo = entry?.lastPlayedStreamUrl != null &&
        (isSingleVideo || streamKey(entry.lastPlayedStreamUrl) == streamKey(streamUrl))
    if (entryIsThisVideo && entry?.playbackPosition != null) return entry.playbackPosition
    return savedPosition(streamUrl)
        ?: (if (isSingleVideo) savedPosition(movieUrl) else null)
        ?: 0L
}

/** Remembers how far each video was played, including ones that dropped out of the watch history. */
internal class ResumePositionStore(private val prefs: SharedPreferences) {
    fun get(streamUrl: String): Long? =
        prefs.getString(streamKey(streamUrl), null)?.substringBefore(':')?.toLongOrNull()

    /** A null [positionMs] forgets the video, so a finished one starts over next time. */
    @Synchronized
    fun set(streamUrl: String, positionMs: Long?) {
        val key = streamKey(streamUrl)
        val editor = prefs.edit()
        if (positionMs == null) {
            editor.remove(key)
        } else {
            editor.putString(key, "$positionMs:${System.currentTimeMillis()}")
            val all = prefs.all
            if (all.size >= MAX_ENTRIES) {
                all.entries.sortedBy { (it.value as? String)?.substringAfter(':')?.toLongOrNull() ?: 0L }
                    .filter { it.key != key }
                    .take(MAX_ENTRIES / 5)
                    .forEach { editor.remove(it.key) }
            }
        }
        editor.apply()
    }

    private companion object {
        const val MAX_ENTRIES = 1000
    }
}
