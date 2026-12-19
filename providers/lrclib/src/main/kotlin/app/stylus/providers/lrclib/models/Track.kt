package app.stylus.providers.lrclib.models

import app.stylus.providers.lrclib.LrcParser
import app.stylus.providers.lrclib.toLrcFile
import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.time.Duration

@Serializable
data class Track(
    val id: Int,
    val trackName: String,
    val artistName: String,
    val duration: Double,
    val plainLyrics: String?,
    val syncedLyrics: String?
) {
    val lrc by lazy { syncedLyrics?.let { LrcParser.parse(it)?.toLrcFile() } }
}

/**
 * Picks the track whose title actually matches, preferring the closest
 * duration. The old title-length heuristic could return a completely
 * different song's lyrics, so a title match is required now.
 */
internal fun List<Track>.bestMatchingFor(title: String, duration: Duration): Track? {
    val target = title.normalizedTitle()
    if (target.isEmpty()) return null

    val targetSeconds = duration.inWholeSeconds
    return mapNotNull { track ->
        val candidate = track.trackName.normalizedTitle()
        if (candidate.isEmpty()) return@mapNotNull null

        val titleRank = when {
            candidate == target -> 0
            candidate.contains(target) || target.contains(candidate) -> 1
            else -> return@mapNotNull null
        }
        val durationDistance =
            if (targetSeconds > 0) abs(track.duration.toLong() - targetSeconds) else 0L

        track to (titleRank * 1_000_000L + durationDistance)
    }.minByOrNull { it.second }?.first
}

private fun String.normalizedTitle() = lowercase()
    .substringBefore('(')
    .substringBefore('[')
    .replace(Regex("[^a-z0-9]+"), " ")
    .trim()
