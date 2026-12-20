package app.stylus.android.service

import androidx.media3.common.PlaybackException
import java.io.FileNotFoundException
import java.io.IOException
import java.net.UnknownHostException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlaybackRetryPolicyTest {
    private fun transientError() = PlaybackException(
        "offline",
        UnknownHostException("example.com"),
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED
    )

    @Test
    fun `transient failures are retryable`() {
        assertTrue(PlaybackRetryPolicy.isRetryable(transientError()))
        for (code in listOf(
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
            PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE,
            PlaybackException.ERROR_CODE_TIMEOUT
        )) {
            assertTrue(
                PlaybackRetryPolicy.isRetryable(
                    PlaybackException("transient", null, code)
                )
            )
        }
        assertTrue(
            PlaybackRetryPolicy.isRetryable(
                PlaybackException(
                    "io",
                    IOException("reset"),
                    PlaybackException.ERROR_CODE_IO_UNSPECIFIED
                )
            )
        )
    }

    @Test
    fun `permanent failures are not retryable even when wrapped`() {
        val permanent = listOf(
            PlayableFormatNotFoundException(),
            UnplayableException(),
            LoginRequiredException(),
            RestrictedVideoException(),
            VideoIdMismatchException()
        )
        for (cause in permanent) {
            assertFalse(PlaybackRetryPolicy.isRetryable(cause))
            assertFalse(
                PlaybackRetryPolicy.isRetryable(
                    PlaybackException(
                        "wrapped",
                        cause,
                        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED
                    )
                )
            )
        }
        assertFalse(
            PlaybackRetryPolicy.isRetryable(
                PlaybackException(
                    "missing",
                    FileNotFoundException("gone"),
                    PlaybackException.ERROR_CODE_IO_UNSPECIFIED
                )
            )
        )
        assertFalse(PlaybackRetryPolicy.isRetryableHttpCode(400))
        assertFalse(PlaybackRetryPolicy.isRetryableHttpCode(401))
        assertFalse(PlaybackRetryPolicy.isRetryableHttpCode(404))
        assertFalse(PlaybackRetryPolicy.isRetryableHttpCode(200))
    }

    @Test
    fun `http retry codes match transient server and throttling errors`() {
        for (code in listOf(403, 408, 416, 429, 500, 502, 503, 599)) {
            assertTrue(PlaybackRetryPolicy.isRetryableHttpCode(code), "code $code")
        }
    }

    @Test
    fun `backoff stays between one and fifteen seconds`() {
        assertEquals(1_000L, PlaybackRetryPolicy.retryDelayMillis(0))
        assertEquals(2_000L, PlaybackRetryPolicy.retryDelayMillis(1))
        assertEquals(4_000L, PlaybackRetryPolicy.retryDelayMillis(2))
        assertEquals(8_000L, PlaybackRetryPolicy.retryDelayMillis(3))
        assertEquals(15_000L, PlaybackRetryPolicy.retryDelayMillis(4))
        assertEquals(15_000L, PlaybackRetryPolicy.retryDelayMillis(5))
        assertEquals(1_000L, PlaybackRetryPolicy.retryDelayMillis(-1))
        assertEquals(15_000L, PlaybackRetryPolicy.retryDelayMillis(20))
        for (attempt in 0..10) {
            assertTrue(PlaybackRetryPolicy.retryDelayMillis(attempt) in 1_000L..15_000L)
        }
    }

    @Test
    fun `retry budget is exhausted after five attempts`() {
        val error = transientError()
        assertEquals(5, PlaybackRetryPolicy.MAX_RETRIES)
        for (attempt in 0 until PlaybackRetryPolicy.MAX_RETRIES) {
            assertTrue(PlaybackRetryPolicy.shouldRetry(error, attempt), "attempt $attempt")
        }
        assertFalse(PlaybackRetryPolicy.shouldRetry(error, PlaybackRetryPolicy.MAX_RETRIES))
        assertFalse(PlaybackRetryPolicy.shouldRetry(LoginRequiredException(), 0))
    }
}
