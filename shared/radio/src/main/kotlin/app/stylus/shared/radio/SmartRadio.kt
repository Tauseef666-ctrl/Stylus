package app.stylus.shared.radio

import kotlin.math.abs
import kotlin.random.Random

private val lowQualityTitle = Regex(
    "(?i)\\b(lyrics?|karaoke|instrumental|nightcore|slowed|reverb|bass boosted|8d audio)\\b"
)

data class RadioConfig(
    val historyWindow: Int = 60,
    val maxPoolSize: Int = 80,
    val maxPoolAgePicks: Long = 80,
    val discoveryRate: Double = 0.16,
    val jitter: Double = 0.22,
    val topFraction: Double = 0.4,
    val maxTopCandidates: Int = 6
)

/**
 * YouTube-style radio mixer.
 *
 * Candidates are collected from several recent seeds and scored by how well
 * they fit the current listening session: source rank, matching artist/album,
 * similar duration, seed recency, artist cooldown and how long they have been
 * waiting in the pool. A small discovery rate lets lower-ranked tracks through
 * so the mix keeps feeling fresh instead of looping the same top results.
 *
 * The engine is deterministic given a [Random] instance, which keeps tests
 * stable while letting real sessions vary naturally.
 */
@Suppress("TooManyFunctions")
class SmartRadio(
    private val config: RadioConfig = RadioConfig(),
    private val random: Random = Random.Default
) {
    private data class Candidate(
        val track: RadioTrack,
        val seedId: String,
        val seedArtistKey: String,
        val seedAlbumKey: String?,
        val seedDurationSeconds: Long?,
        val rank: Int,
        val seedWeight: Double,
        val addedAt: Long
    )

    private data class Scored(
        val candidate: Candidate,
        val score: Double
    )

    private val pool = LinkedHashMap<String, Candidate>()
    private val playedIds = ArrayDeque<String>()
    private val playedFingerprints = ArrayDeque<String>()
    private val playedArtistKeys = ArrayDeque<String>()
    private var clock = 0L
    private var started = false

    val poolSize: Int get() = pool.size
    val historySize: Int get() = playedIds.size

    fun reset(seed: RadioTrack) {
        clear()
        started = true
        rememberPlayed(seed)
    }

    fun clear() {
        pool.clear()
        playedIds.clear()
        playedFingerprints.clear()
        playedArtistKeys.clear()
        clock = 0
        started = false
    }

    /**
     * Adds related [candidates] for [seed]. Returns how many new tracks were
     * actually added (already queued, played or duplicate uploads are skipped).
     */
    fun ingest(seed: RadioTrack, candidates: List<RadioTrack>, seedWeight: Double = 1.0): Int {
        if (!started) reset(seed)

        val seedAlbumKey = seed.album?.normalizeKey()?.takeIf(String::isNotEmpty)
        var added = 0

        for ((rank, track) in candidates.withIndex()) {
            if (!isEligibleCandidate(track, seed.id)) continue

            pool[track.id] = Candidate(
                track = track,
                seedId = seed.id,
                seedArtistKey = seed.artistKey,
                seedAlbumKey = seedAlbumKey,
                seedDurationSeconds = seed.durationSeconds,
                rank = rank,
                seedWeight = seedWeight,
                addedAt = clock
            )
            added++
        }

        trimPool()
        return added
    }

    private fun isEligibleCandidate(track: RadioTrack, seedId: String): Boolean {
        if (track.id.isBlank() || track.id == seedId) return false
        if (pool.containsKey(track.id) || isPlayed(track)) return false
        val fingerprint = track.fingerprint
        return fingerprint.isEmpty() || pool.values.none { it.track.fingerprint == fingerprint }
    }

    /** Removes and returns the next track, or `null` when the pool is empty. */
    fun next(): RadioTrack? {
        if (pool.isEmpty()) return null

        val ranked = rankedCandidates(withJitter = true)
        if (ranked.isEmpty()) return null

        val candidate = choose(ranked)
        pool.remove(candidate.track.id)
        rememberPlayed(candidate.track)
        clock++
        pruneHistory()
        return candidate.track
    }

    /** Returns the highest scoring tracks without consuming them. */
    fun peek(limit: Int): List<RadioTrack> =
        rankedCandidates(withJitter = false)
            .take(limit)
            .map { it.candidate.track }

    fun markPlayed(track: RadioTrack) {
        pool.remove(track.id)
        if (!isPlayed(track)) {
            rememberPlayed(track)
        }
    }

    fun isPlayed(track: RadioTrack): Boolean {
        if (track.id in playedIds) return true
        val fingerprint = track.fingerprint
        return fingerprint.isNotEmpty() && fingerprint in playedFingerprints
    }

    private fun rankedCandidates(withJitter: Boolean): List<Scored> =
        pool.values
            .map { candidate -> Scored(candidate, score(candidate, clock, withJitter)) }
            .filter { it.score > 0.0 }
            .sortedWith(
                compareByDescending<Scored> { it.score }
                    .thenBy { it.candidate.rank }
                    .thenBy { it.candidate.track.id }
            )

    private fun score(candidate: Candidate, sequence: Long, withJitter: Boolean): Double {
        val rankScore = 1.0 / (1.0 + candidate.rank * 0.18)
        val artistMatch = if (
            candidate.seedArtistKey.isNotEmpty() &&
            candidate.track.artistKey == candidate.seedArtistKey
        ) {
            0.55
        } else {
            0.0
        }
        val albumMatch = if (
            candidate.seedAlbumKey != null &&
            candidate.track.album?.normalizeKey() == candidate.seedAlbumKey
        ) {
            0.35
        } else {
            0.0
        }
        val durationMatch = durationSimilarity(
            candidate.seedDurationSeconds,
            candidate.track.durationSeconds
        ) * 0.15
        val age = (sequence - candidate.addedAt).coerceAtLeast(0)
        val agePenalty = 1.0 / (1.0 + age * 0.012)
        val qualityPenalty = if (lowQualityTitle.containsMatchIn(candidate.track.title)) {
            0.35
        } else {
            1.0
        }
        val base = (rankScore + artistMatch + albumMatch + durationMatch) *
            candidate.seedWeight *
            agePenalty *
            artistPenalty(candidate.track) *
            qualityPenalty
        val jitter = if (withJitter) {
            1.0 - config.jitter / 2 + random.nextDouble() * config.jitter
        } else {
            1.0
        }
        return base * jitter
    }

    private fun artistPenalty(track: RadioTrack): Double {
        val artist = track.artistKey
        if (artist.isEmpty()) return 1.0

        val lastIndex = playedArtistKeys.indexOfLast { it == artist }
        if (lastIndex < 0) return 1.0

        return when (playedArtistKeys.size - lastIndex) {
            1 -> 0.05
            2 -> 0.2
            3 -> 0.45
            in 4..7 -> 0.75
            else -> 1.0
        }
    }

    private fun choose(ranked: List<Scored>): Candidate {
        val topCount = (ranked.size * config.topFraction)
            .toInt()
            .coerceIn(1, config.maxTopCandidates)
        val top = ranked.take(topCount)
        val discovery = ranked.drop(topCount).take(12)
        val useDiscovery = discovery.isNotEmpty() && random.nextDouble() < config.discoveryRate
        val choices = if (useDiscovery) discovery else top

        val total = choices.sumOf { it.score }
        if (total <= 0.0) return choices.first().candidate

        var roll = random.nextDouble() * total
        for (choice in choices) {
            roll -= choice.score
            if (roll <= 0.0) return choice.candidate
        }
        return choices.last().candidate
    }

    private fun durationSimilarity(seed: Long?, candidate: Long?): Double {
        if (seed == null || candidate == null || seed <= 0 || candidate <= 0) return 0.0
        return (1.0 - abs(seed - candidate) / 180.0).coerceIn(0.0, 1.0)
    }

    private fun rememberPlayed(track: RadioTrack) {
        playedIds.addLast(track.id)
        val fingerprint = track.fingerprint
        if (fingerprint.isNotEmpty()) playedFingerprints.addLast(fingerprint)
        val artist = track.artistKey
        if (artist.isNotEmpty()) playedArtistKeys.addLast(artist)
        pruneHistory()
    }

    private fun pruneHistory() {
        while (playedIds.size > config.historyWindow) playedIds.removeFirst()
        while (playedFingerprints.size > config.historyWindow) playedFingerprints.removeFirst()
        while (playedArtistKeys.size > config.historyWindow) playedArtistKeys.removeFirst()
    }

    private fun trimPool() {
        pool.values.removeAll { candidate -> clock - candidate.addedAt > config.maxPoolAgePicks }
        if (pool.size <= config.maxPoolSize) return

        val keep = rankedCandidates(withJitter = false)
            .take(config.maxPoolSize)
            .map { it.candidate.track.id }
            .toSet()
        pool.keys.retainAll(keep)
    }
}
