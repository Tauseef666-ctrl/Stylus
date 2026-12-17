package app.stylus.shared.radio

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class SmartRadioTest {
    private fun track(
        id: String,
        artist: String,
        title: String = "Title $id",
        album: String? = null,
        durationSeconds: Long? = null
    ) = RadioTrack(
        id = id,
        title = title,
        artists = listOf(artist),
        album = album,
        durationSeconds = durationSeconds
    )

    @Test
    fun `next skips the seed and never repeats a track`() {
        val radio = SmartRadio(random = Random(7))
        val seed = track("seed", "Seed Artist", "Seed Song")
        val candidates = (1..12).map { track("t$it", "Artist $it", "Song $it") }

        radio.reset(seed)
        radio.ingest(seed, listOf(seed) + candidates)

        val picked = mutableListOf<String>()
        repeat(12) {
            val next = radio.next() ?: return@repeat
            assertNotEquals(seed.id, next.id)
            assertTrue(picked.add(next.id), "Track ${next.id} was repeated")
        }
        assertEquals(12, picked.size)
    }

    @Test
    fun `artist cooldown promotes a different artist`() {
        val radio = SmartRadio(random = Random(1))
        val seed = track("seed", "Seed Artist", "Seed Song")
        val played = track("a1", "Same Artist", "First")
        val sameArtist = track("a2", "Same Artist", "Second")
        val otherArtist = track("b1", "Other Artist", "Third")

        radio.reset(seed)
        radio.markPlayed(played)
        radio.ingest(seed, listOf(sameArtist, otherArtist))

        assertEquals("b1", radio.peek(2).first().id)
    }

    @Test
    fun `different uploads of the same song are treated as duplicates`() {
        val radio = SmartRadio(random = Random(2))
        val seed = track("seed", "Seed Artist", "Seed Song")

        radio.reset(seed)
        radio.ingest(
            seed,
            listOf(
                track("x", "Artist", "Hello"),
                track("y", "Artist", "Hello (Remix)")
            )
        )

        assertEquals(1, radio.poolSize)
        assertEquals(listOf("x"), radio.peek(5).map { it.id })
    }

    @Test
    fun `reset clears playback history`() {
        val radio = SmartRadio(random = Random(3))
        val seed = track("seed", "Seed Artist", "Seed Song")
        val old = track("old", "Old Artist", "Old Song")

        radio.reset(seed)
        radio.markPlayed(old)
        radio.reset(seed)
        radio.ingest(seed, listOf(old))

        assertEquals(1, radio.poolSize)
        assertEquals("old", radio.peek(1).single().id)
    }

    @Test
    fun `markPlayed removes a queued track and peek does not consume`() {
        val radio = SmartRadio(random = Random(4))
        val seed = track("seed", "Seed Artist", "Seed Song")
        val a = track("a", "Artist A", "Song A")
        val b = track("b", "Artist B", "Song B")

        radio.reset(seed)
        radio.ingest(seed, listOf(a, b))
        val sizeBefore = radio.poolSize

        radio.peek(5)
        assertEquals(sizeBefore, radio.poolSize)

        radio.markPlayed(a)
        assertFalse(radio.peek(5).any { it.id == a.id })
        assertTrue(radio.isPlayed(a))
    }

    @Test
    fun `karaoke and lyric uploads rank behind normal tracks`() {
        val radio = SmartRadio(random = Random(6))
        val seed = track("seed", "Seed Artist", "Seed Song")
        val lyricVideo = track("lyric", "Artist L", "Song L (Lyrics)")
        val normal = track("normal", "Artist N", "Song N")

        radio.reset(seed)
        radio.ingest(seed, listOf(lyricVideo, normal))

        assertEquals("normal", radio.peek(2).first().id)
    }

    @Test
    fun `history is bounded by the configured window`() {
        val radio = SmartRadio(
            config = RadioConfig(historyWindow = 3),
            random = Random(5)
        )
        val seed = track("seed", "Seed Artist", "Seed Song")

        radio.reset(seed)
        repeat(5) { index ->
            radio.markPlayed(track("p$index", "Artist $index", "Song $index"))
        }

        assertEquals(3, radio.historySize)
    }
}
