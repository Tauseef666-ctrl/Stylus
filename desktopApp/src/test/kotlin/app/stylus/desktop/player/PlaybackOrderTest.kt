package app.stylus.desktop.player

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlaybackOrderTest {
    @Test
    fun `shuffle keeps current first and contains every index once`() {
        val order = PlaybackOrder.shuffledOrder(size = 5, currentIndex = 2, random = Random(7))
        assertEquals(5, order.size)
        assertEquals(2, order.first())
        assertEquals((0 until 5).toSet(), order.toSet())
        assertEquals((0 until 5).toSet(), PlaybackOrder.shuffledOrder(5, null, Random(1)).toSet())
        assertTrue(PlaybackOrder.shuffledOrder(0, null).isEmpty())
    }

    @Test
    fun `next and previous follow the active shuffle order`() {
        val order = listOf(2, 0, 4, 1, 3)
        assertEquals(0, PlaybackOrder.nextIndex(2, order, RepeatMode.Off))
        assertEquals(1, PlaybackOrder.nextIndex(4, order, RepeatMode.Off))
        assertNull(PlaybackOrder.nextIndex(3, order, RepeatMode.Off))
        assertEquals(2, PlaybackOrder.nextIndex(3, order, RepeatMode.All))
        assertEquals(3, PlaybackOrder.nextIndex(3, order, RepeatMode.One, fromEnded = true))
        assertEquals(0, PlaybackOrder.previousIndex(4, order))
        assertNull(PlaybackOrder.previousIndex(2, order))
    }

    @Test
    fun `repeat mode cycles and parses safely`() {
        assertEquals(RepeatMode.All, RepeatMode.Off.next())
        assertEquals(RepeatMode.One, RepeatMode.All.next())
        assertEquals(RepeatMode.Off, RepeatMode.One.next())
        assertEquals(RepeatMode.One, RepeatMode.fromKey("one"))
        assertEquals(RepeatMode.Off, RepeatMode.fromKey("unknown"))
    }
}
