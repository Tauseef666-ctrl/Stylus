package app.stylus.desktop.player

import app.stylus.shared.core.model.AudioStream
import app.stylus.shared.core.model.Song
import app.stylus.shared.player.PlaybackErrors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

internal data class RetryPolicy(
    val maxAttempts: Int = 4,
    val initialDelayMs: Long = 1_000,
    val maxDelayMs: Long = 8_000,
    val backoffFactor: Int = 2
) {
    init {
        require(maxAttempts > 0) { "maxAttempts must be positive" }
        require(initialDelayMs > 0) { "initialDelayMs must be positive" }
        require(maxDelayMs >= initialDelayMs) { "maxDelayMs must be at least initialDelayMs" }
        require(backoffFactor >= 1) { "backoffFactor must be at least 1" }
    }

    fun delayForAttempt(attempt: Int): Long {
        require(attempt in 1..maxAttempts) { "attempt $attempt is outside 1..$maxAttempts" }
        var delayMs = initialDelayMs
        repeat(attempt - 1) {
            delayMs = (delayMs * backoffFactor).coerceAtMost(maxDelayMs)
        }
        return delayMs
    }
}

internal data class RetryAttempt(
    val number: Int,
    val maxAttempts: Int,
    val delayMs: Long
)

/**
 * Re-resolves the current song after a transient playback failure and resumes
 * near the last position. A session keeps its attempt budget across rapid
 * retry failures until playback stays healthy for a while.
 */
internal class PlaybackRecovery(
    private val scope: CoroutineScope,
    private val resolveStream: suspend (Song) -> Result<AudioStream>,
    private val startAt: suspend (
        stream: AudioStream,
        song: Song,
        positionMs: Long,
        stayPaused: Boolean
    ) -> Boolean,
    private val canRecover: (Song) -> Boolean = { true },
    private val policy: RetryPolicy = RetryPolicy(),
    private val delayFor: suspend (Long) -> Unit = { delay(it) },
    private val onAttempt: (RetryAttempt) -> Unit = {},
    private val onRecovered: (Song) -> Unit = {},
    private val onFailure: (String) -> Unit = {}
) {
    private var retryJob: Job? = null
    private var generation = 0L
    private var sessionSongId: String? = null
    private var attemptsUsed = 0

    fun start(
        song: Song,
        positionMs: Long,
        rawError: String? = null,
        transient: Boolean? = null,
        stayPaused: Boolean = false
    ) {
        val recoverable = transient ?: PlaybackErrors.isTransient(rawError)
        if (!recoverable || !canRecover(song)) return
        if (retryJob?.isActive == true && sessionSongId == song.id) return

        if (sessionSongId != song.id) {
            sessionSongId = song.id
            attemptsUsed = 0
        }
        if (attemptsUsed >= policy.maxAttempts) {
            onFailure(exhaustedMessage())
            return
        }

        cancelPending()
        val token = generation
        val targetPosition = positionMs.coerceAtLeast(0)
        retryJob = scope.launch {
            while (isActive && token == generation && attemptsUsed < policy.maxAttempts) {
                val attemptNumber = attemptsUsed + 1
                attemptsUsed = attemptNumber
                val waitMs = policy.delayForAttempt(attemptNumber)
                onAttempt(RetryAttempt(attemptNumber, policy.maxAttempts, waitMs))
                delayFor(waitMs)
                if (!isActive || token != generation) return@launch

                val result = resolveStream(song)
                if (!isActive || token != generation) return@launch

                val stream = result.getOrNull()
                if (stream == null) {
                    val failure = result.exceptionOrNull()
                    if (failure is CancellationException) throw failure
                    val raw = failure?.message
                    if (!PlaybackErrors.isTransient(raw)) {
                        onFailure(
                            PlaybackErrors.operationMessage(
                                raw,
                                "Could not reconnect to this track. Please try again."
                            )
                        )
                        return@launch
                    }
                    continue
                }

                val started = try {
                    startAt(stream, song, targetPosition, stayPaused)
                } catch (exception: CancellationException) {
                    throw exception
                } catch (ignored: Exception) {
                    false
                }
                if (!isActive || token != generation) return@launch
                if (started) {
                    onRecovered(song)
                    return@launch
                }
            }

            if (isActive && token == generation) {
                onFailure(exhaustedMessage())
            }
        }
    }

    fun markHealthy(songId: String) {
        if (sessionSongId == songId && retryJob?.isActive != true) {
            attemptsUsed = 0
        }
    }

    fun cancel() {
        cancelPending()
        sessionSongId = null
        attemptsUsed = 0
    }

    private fun cancelPending() {
        generation += 1
        retryJob?.cancel()
        retryJob = null
    }

    private fun exhaustedMessage(): String =
        "Couldn't reconnect to this track after ${policy.maxAttempts} attempts. " +
            "Check your internet connection, then press Play to try again."

    companion object {
        const val STABLE_PLAYBACK_MS = 8_000L
    }
}
