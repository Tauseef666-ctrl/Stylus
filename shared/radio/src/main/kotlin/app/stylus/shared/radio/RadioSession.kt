package app.stylus.shared.radio

/** Fetches the radio/automix tracks that follow a given seed track. */
fun interface RadioSource {
    suspend fun related(seed: RadioTrack): List<RadioTrack>
}

/**
 * Stateful radio session shared by Android and desktop.
 *
 * It keeps track of the last few seeds and blends their related tracks through
 * [SmartRadio]. When a queue ends, callers can keep calling [next] and receive
 * an endless, varied stream without any further platform-specific logic.
 */
class RadioSession(
    private val source: RadioSource,
    private val radio: SmartRadio = SmartRadio(),
    private val targetPoolSize: Int = 16,
    private val recentSeedLimit: Int = 3
) {
    private val recentSeeds = ArrayDeque<RadioTrack>()
    private var started = false

    val poolSize: Int get() = radio.poolSize

    /** Builds an initial radio playlist for [seed] without repeating tracks. */
    suspend fun start(seed: RadioTrack, count: Int = 12): List<RadioTrack> {
        radio.reset(seed)
        recentSeeds.clear()
        recentSeeds.addLast(seed)
        started = true

        refill(seed, count + 6)

        val picks = mutableListOf<RadioTrack>()
        while (picks.size < count) {
            val next = radio.next() ?: break
            picks += next
            if (radio.poolSize < 3) {
                refill(seed, count + 6)
            }
        }
        return picks
    }

    /** Records a track that actually started playing. */
    fun onTrackStarted(track: RadioTrack) {
        if (!started) {
            radio.reset(track)
            started = true
        }
        radio.markPlayed(track)
        rememberSeed(track)
    }

    /** Returns upcoming suggestions without consuming them (used by the UI). */
    suspend fun upcoming(count: Int, current: RadioTrack? = null): List<RadioTrack> {
        current?.let(::rememberSeed)
        if (!started) {
            val seed = current ?: return emptyList()
            radio.reset(seed)
            recentSeeds.addLast(seed)
            started = true
        }

        if (radio.poolSize < count + 4) {
            refill(current ?: recentSeeds.lastOrNull(), count + 8)
        }
        return radio.peek(count)
    }

    /** Returns the next track for an endless queue, refilling when needed. */
    suspend fun next(current: RadioTrack? = null): RadioTrack? {
        current?.let(::rememberSeed)
        if (!started) {
            val seed = current ?: return null
            radio.reset(seed)
            recentSeeds.addLast(seed)
            started = true
        }

        radio.next()?.let { return it }

        refill(current ?: recentSeeds.lastOrNull(), targetPoolSize)
        return radio.next()
    }

    fun peek(count: Int): List<RadioTrack> = radio.peek(count)

    fun markPlayed(track: RadioTrack) = radio.markPlayed(track)

    fun reset() {
        started = false
        recentSeeds.clear()
        radio.clear()
    }

    private fun rememberSeed(track: RadioTrack) {
        if (track.id.isBlank()) return
        if (recentSeeds.lastOrNull()?.id == track.id) return

        recentSeeds.addLast(track)
        while (recentSeeds.size > recentSeedLimit) recentSeeds.removeFirst()
    }

    private suspend fun refill(seed: RadioTrack?, desired: Int) {
        if (seed == null || seed.id.isBlank()) return

        val seeds = buildList {
            add(seed)
            recentSeeds
                .reversed()
                .filter { it.id != seed.id && it.id.isNotBlank() }
                .take(recentSeedLimit - 1)
                .forEach(::add)
        }

        for ((index, candidateSeed) in seeds.withIndex()) {
            if (radio.poolSize >= desired) break
            val weight = (1.0 - index * 0.2).coerceAtLeast(0.5)
            val related = runCatching { source.related(candidateSeed) }.getOrDefault(emptyList())
            radio.ingest(candidateSeed, related, weight)
        }
    }
}
