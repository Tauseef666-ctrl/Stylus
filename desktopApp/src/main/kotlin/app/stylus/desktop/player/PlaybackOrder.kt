package app.stylus.desktop.player

import kotlin.random.Random

enum class RepeatMode(val key: String, val label: String) {
    Off("off", "Repeat off"),
    All("all", "Repeat all"),
    One("one", "Repeat one");

    fun next(): RepeatMode = entries[(ordinal + 1) % entries.size]

    companion object {
        fun fromKey(key: String?): RepeatMode =
            entries.firstOrNull { it.key == key } ?: Off
    }
}

/** Pure queue ordering helpers so shuffle/repeat rules can be unit tested. */
object PlaybackOrder {
    fun shuffledOrder(
        size: Int,
        currentIndex: Int?,
        random: Random = Random.Default
    ): List<Int> {
        if (size <= 0) return emptyList()
        val others = (0 until size).filter { it != currentIndex }.shuffled(random)
        return if (currentIndex != null && currentIndex in 0 until size) {
            listOf(currentIndex) + others
        } else {
            others
        }
    }

    fun nextIndex(
        currentIndex: Int,
        order: List<Int>,
        repeatMode: RepeatMode,
        fromEnded: Boolean = false
    ): Int? {
        if (order.isEmpty()) return null
        if (fromEnded && repeatMode == RepeatMode.One) {
            return currentIndex.takeIf { it in order } ?: order.first()
        }

        val position = order.indexOf(currentIndex)
        val nextPosition = if (position < 0) 0 else position + 1
        if (nextPosition < order.size) return order[nextPosition]
        return if (repeatMode == RepeatMode.All) order.first() else null
    }

    fun previousIndex(currentIndex: Int, order: List<Int>): Int? {
        val position = order.indexOf(currentIndex)
        return if (position > 0) order[position - 1] else null
    }
}
