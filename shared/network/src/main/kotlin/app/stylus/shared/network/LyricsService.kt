package app.stylus.shared.network

import app.stylus.providers.lrclib.LrcLib
import app.stylus.providers.lrclib.LrcParser
import app.stylus.shared.core.model.Song
import kotlinx.coroutines.CancellationException
import kotlin.time.Duration.Companion.seconds

/**
 * Fetches lyrics for a song from LRCLIB and turns synced LRC files into
 * timestamped lines that a player can highlight while it plays.
 */
class LyricsService {
    @Suppress("TooGenericExceptionCaught")
    suspend fun load(song: Song, durationMs: Long? = null): Result<SongLyrics?> = try {
        val durationSeconds = durationMs
            ?.takeIf { it > 0 }
            ?.div(1_000)
            ?: song.durationSeconds
            ?: 0

        val synced = LrcLib.bestLyrics(
            artist = song.artistNames.firstOrNull() ?: song.artistsText.orEmpty(),
            title = song.title,
            duration = durationSeconds.seconds,
            album = song.albumTitle,
            synced = true
        )?.getOrNull()

        val plain = synced ?: LrcLib.bestLyrics(
            artist = song.artistNames.firstOrNull() ?: song.artistsText.orEmpty(),
            title = song.title,
            duration = durationSeconds.seconds,
            album = song.albumTitle,
            synced = false
        )?.getOrNull()

        Result.success(plain?.toSongLyrics())
    } catch (exception: CancellationException) {
        throw exception
    } catch (exception: Exception) {
        Result.failure(exception)
    }
}

data class SongLyrics(
    val plainText: String?,
    val lines: List<LyricLine> = emptyList()
) {
    data class LyricLine(
        val timestampMs: Long,
        val text: String
    )

    val isSynced: Boolean get() = lines.isNotEmpty()

    /** Index of the line that should be highlighted at [positionMs], or -1. */
    fun activeLineIndex(positionMs: Long): Int =
        lines.indexOfLast { it.timestampMs <= positionMs }
}

private fun LrcLib.Lyrics.toSongLyrics(): SongLyrics {
    if (!synced) return SongLyrics(plainText = text)

    val lines = parseSyncedLyrics(text)
    return if (lines.isEmpty()) {
        SongLyrics(plainText = text)
    } else {
        SongLyrics(plainText = null, lines = lines)
    }
}

internal fun parseSyncedLyrics(lrc: String): List<SongLyrics.LyricLine> =
    LrcParser.parse(lrc)
        .orEmpty()
        .filterIsInstance<LrcParser.Line.Lyric>()
        .sortedBy(LrcParser.Line.Lyric::timestamp)
        .map { SongLyrics.LyricLine(it.timestamp, it.line) }
        .filter { it.text.isNotBlank() }
