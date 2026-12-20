package app.stylus.shared.network

import app.stylus.providers.innertube.InvalidHttpCodeException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import java.io.IOException
import java.net.UnknownHostException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class RetryTest {
    @Test
    fun `retries transient failures with exponential backoff`() = runTest {
        val attempts = mutableListOf<Int>()
        val timestamps = mutableListOf<Long>()

        val result = retryTransient(
            policy = RetryPolicy(maxAttempts = 3, initialDelayMs = 100, maxDelayMs = 1_000),
            isTransient = { it is IOException }
        ) { attempt ->
            attempts += attempt
            timestamps += testScheduler.currentTime
            if (attempt < 3) throw IOException("offline")
            "ok"
        }

        assertEquals("ok", result)
        assertEquals(listOf(1, 2, 3), attempts)
        assertEquals(listOf(0L, 100L, 300L), timestamps)
    }

    @Test
    fun `stops at max attempts`() = runTest {
        var attempts = 0

        assertFailsWith<IOException> {
            retryTransient(
                policy = RetryPolicy(maxAttempts = 2, initialDelayMs = 10, maxDelayMs = 100),
                isTransient = { it is IOException }
            ) {
                attempts++
                throw IOException("offline")
            }
        }

        assertEquals(2, attempts)
    }

    @Test
    fun `does not retry non-transient failures`() = runTest {
        var attempts = 0

        val error = assertFailsWith<AudioResolveException> {
            retryTransient(
                policy = RetryPolicy(maxAttempts = 3, initialDelayMs = 100, maxDelayMs = 1_000)
            ) {
                attempts++
                throw AudioResolveException(ResolveFailureKind.UNAVAILABLE, "gone")
            }
        }

        assertEquals(ResolveFailureKind.UNAVAILABLE, error.kind)
        assertEquals(1, attempts)
    }

    @Test
    fun `never retries cancellation`() = runTest {
        var attempts = 0

        assertFailsWith<CancellationException> {
            retryTransient(
                policy = RetryPolicy(maxAttempts = 3, initialDelayMs = 100, maxDelayMs = 1_000),
                isTransient = { true }
            ) {
                attempts++
                throw CancellationException("cancelled")
            }
        }

        assertEquals(1, attempts)
    }

    @Test
    fun `cancellation during backoff stops retries`() = runTest {
        var attempts = 0

        val job = launch {
            retryTransient(
                policy = RetryPolicy(maxAttempts = 5, initialDelayMs = 100, maxDelayMs = 1_000),
                isTransient = { true }
            ) {
                attempts++
                throw IOException("offline")
            }
        }

        advanceTimeBy(50)
        runCurrent()
        job.cancelAndJoin()

        assertEquals(1, attempts)
    }

    @Test
    fun `classifies transient network failures`() {
        assertTrue(IOException("boom").isTransientNetworkFailure())
        assertTrue(UnknownHostException("host").isTransientNetworkFailure())
        assertTrue(InvalidHttpCodeException(503).isTransientNetworkFailure())
        assertTrue(InvalidHttpCodeException(429).isTransientNetworkFailure())
        assertTrue(AudioResolveException(ResolveFailureKind.NETWORK, "offline").isTransientNetworkFailure())

        assertFalse(InvalidHttpCodeException(403).isTransientNetworkFailure())
        assertFalse(AudioResolveException(ResolveFailureKind.UNAVAILABLE, "gone").isTransientNetworkFailure())
        assertFalse(AudioResolveException(ResolveFailureKind.CONFIGURATION, "missing").isTransientNetworkFailure())
        assertFalse(CancellationException("stop").isTransientNetworkFailure())
    }

    @Test
    fun `backoff delay is capped`() {
        val policy = RetryPolicy(maxAttempts = 5, initialDelayMs = 100, maxDelayMs = 250)

        assertEquals(100, policy.delayFor(1))
        assertEquals(200, policy.delayFor(2))
        assertEquals(250, policy.delayFor(3))
        assertEquals(250, policy.delayFor(4))
    }
}
