package app.stylus.shared.radio

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RadioSessionTest {
    private class FakeSource(private val perSeed: Int = 8) : RadioSource {
        val calls = mutableListOf<String>()

        override suspend fun related(seed: RadioTrack): List<RadioTrack> {
            calls += seed.id
            return (1..perSeed).map { index ->
                RadioTrack(
                    id = "${seed.id}-$index",
                    title = "Track $index for ${seed.id}",
                    artists = listOf("Artist ${seed.id}-$index")
                )
            }
        }
    }

    private val seed = RadioTrack("seed", "Seed Song", listOf("Seed Artist"))

    @Test
    fun `start builds a playlist without the seed or duplicates`() = runTest {
        val session = RadioSession(FakeSource(10))

        val picks = session.start(seed, count = 6)

        assertEquals(6, picks.size)
        assertEquals(picks.size, picks.map { it.id }.toSet().size)
        assertTrue(picks.none { it.id == seed.id })
    }

    @Test
    fun `next continues endlessly by following new seeds`() = runTest {
        val session = RadioSession(FakeSource(6), targetPoolSize = 6)
        val picks = session.start(seed, count = 3)
        var current = picks.last()
        val seen = picks.map { it.id }.toMutableSet()

        repeat(12) {
            val next = session.next(current)
            assertNotNull(next, "Radio stopped after ${seen.size} tracks")
            assertTrue(seen.add(next.id), "Radio repeated ${next.id}")
            current = next
        }
    }

    @Test
    fun `upcoming does not consume suggestions`() = runTest {
        val session = RadioSession(FakeSource(10))
        session.start(seed, count = 2)

        val first = session.upcoming(4, seed)
        val second = session.upcoming(4, seed)

        assertEquals(first.map { it.id }, second.map { it.id })
    }

    @Test
    fun `upcoming refills from recent seeds`() = runTest {
        val source = FakeSource(10)
        val session = RadioSession(source, recentSeedLimit = 3)
        session.start(seed, count = 2)

        val secondSeed = RadioTrack("second", "Second Song", listOf("Second Artist"))
        session.onTrackStarted(secondSeed)
        session.upcoming(8, secondSeed)

        assertTrue(source.calls.contains("second"))
    }

    @Test
    fun `source failures are tolerated`() = runTest {
        val session = RadioSession(RadioSource { error("network down") })

        assertTrue(session.start(seed, count = 3).isEmpty())
        assertNull(session.next(seed))
        assertTrue(session.upcoming(3, seed).isEmpty())
    }

    @Test
    fun `reset starts a fresh session`() = runTest {
        val source = FakeSource(8)
        val session = RadioSession(source)
        session.start(seed, count = 3)
        session.reset()

        assertEquals(0, session.poolSize)
        val picks = session.start(seed, count = 2)
        assertEquals(2, picks.size)
    }
}
