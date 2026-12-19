package app.stylus.providers.lrclib.models

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds

class TrackTest {
    private fun track(name: String, artist: String = "Artist", duration: Double = 240.0) =
        Track(
            id = name.hashCode(),
            trackName = name,
            artistName = artist,
            duration = duration,
            plainLyrics = "$name lyrics",
            syncedLyrics = "[00:00.00]$name"
        )

    @Test
    fun `exact title with closest duration wins`() {
        val tracks = listOf(
            track("Zeher", duration = 180.0),
            track("Zeher", duration = 243.0),
            track("Zeher (Live)", duration = 250.0)
        )

        assertEquals(tracks[1], tracks.bestMatchingFor("Zeher", 240.seconds))
    }

    @Test
    fun `parenthesised uploader suffixes still match`() {
        val tracks = listOf(track("Praagya", duration = 200.0))

        assertEquals(tracks[0], tracks.bestMatchingFor("Praagya (Official Video)", 200.seconds))
    }

    @Test
    fun `different song is rejected instead of picking by title length`() {
        val tracks = listOf(track("Zeher", duration = 240.0))

        assertNull(tracks.bestMatchingFor("Tum Hi Ho", 240.seconds))
    }

    @Test
    fun `unknown duration keeps the first title match`() {
        val tracks = listOf(
            track("Song", duration = 240.0),
            track("Song", duration = 60.0)
        )

        assertEquals(tracks[0], tracks.bestMatchingFor("Song", 0.seconds))
    }
}
