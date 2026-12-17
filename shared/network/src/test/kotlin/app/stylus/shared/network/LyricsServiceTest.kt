package app.stylus.shared.network

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LyricsServiceTest {
    private val lrc = """
        [ti:Test Song]
        [ar:Test Artist]
        [00:00.00]Intro
        [00:12.50]First line
        [01:05.20]Second line
        [01:20.00]
    """.trimIndent()

    @Test
    fun `parses timestamped lines in order`() {
        val lines = parseSyncedLyrics(lrc)

        assertEquals(3, lines.size)
        assertEquals("Intro", lines[0].text)
        assertEquals(0, lines[0].timestampMs)
        assertEquals("First line", lines[1].text)
        assertEquals(12_500, lines[1].timestampMs)
        assertEquals("Second line", lines[2].text)
        assertEquals(65_200, lines[2].timestampMs)
    }

    @Test
    fun `finds the active synced line`() {
        val lyrics = SongLyrics(plainText = null, lines = parseSyncedLyrics(lrc))

        assertTrue(lyrics.isSynced)
        assertEquals(0, lyrics.activeLineIndex(5))
        assertEquals(0, lyrics.activeLineIndex(0))
        assertEquals(0, lyrics.activeLineIndex(12_499))
        assertEquals(1, lyrics.activeLineIndex(12_500))
        assertEquals(2, lyrics.activeLineIndex(90_000))
    }

    @Test
    fun `plain lyrics are not synced`() {
        val lyrics = SongLyrics(plainText = "Just words")

        assertFalse(lyrics.isSynced)
        assertEquals(-1, lyrics.activeLineIndex(10_000))
    }
}
