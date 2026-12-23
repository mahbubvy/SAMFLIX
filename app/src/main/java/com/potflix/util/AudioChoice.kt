package com.potflix.util

/** The audio track a viewer picked for a show, described so it can be found in another episode's file. */
data class AudioChoice(val language: String?, val name: String, val position: Int)

private val EPISODE_SUFFIX = Regex(""" - S\d+E\d+( - .*)?$""")

/**
 * Names the show behind a player title, so all its episodes share one audio choice. Streams are
 * titled "Show • Episode", downloads "Show - S1E5 - Episode", and Continue Watching just "Show".
 */
fun showKey(playerTitle: String): String =
    playerTitle.substringBefore(" • ").replace(EPISODE_SUFFIX, "").trim().lowercase()

/** Files tag one language in several ways ("ja", "jpn", "ja-JP"); all of them become one code. */
private fun languageCode(tag: String?): String? {
    val base = tag?.lowercase()?.substringBefore('-')?.substringBefore('_')?.trim()
    if (base.isNullOrEmpty() || base == "und") return null
    return LanguageUtils.AUDIO_LANGUAGES.find { base in it.matchKeywords }?.code ?: base
}

fun audioChoiceOf(tracks: List<PlayerTrack>, trackId: Int): AudioChoice? {
    val index = tracks.indexOfFirst { it.id == trackId }
    val track = tracks.getOrNull(index) ?: return null
    val language = languageCode(track.language)
    val position = tracks.take(index).count { languageCode(it.language) == language }
    return AudioChoice(language, track.name, position)
}

/**
 * The track in [tracks] that corresponds to [choice], or null when this file has no such audio.
 * Several tracks can share a language (stereo, surround, commentary), so the name decides
 * between them, then their order.
 */
fun findChosenAudio(tracks: List<PlayerTrack>, choice: AudioChoice): PlayerTrack? {
    val sameLanguage = tracks.filter { languageCode(it.language) == choice.language }
    return sameLanguage.find { it.name.equals(choice.name, ignoreCase = true) }
        ?: sameLanguage.getOrNull(choice.position)
        // A track without a language tag says nothing about what it is, so only known languages may guess.
        ?: sameLanguage.firstOrNull().takeIf { choice.language != null }
}
