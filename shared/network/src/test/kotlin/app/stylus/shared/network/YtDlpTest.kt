package app.stylus.shared.network

import kotlinx.coroutines.test.runTest
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class YtDlpTest {
    @Test
    fun `missing executable reports configuration failure`() = runTest {
        val ytDlp = YtDlp(executable = null, cookiesFile = null)

        assertFalse(ytDlp.isAvailable)

        val result = ytDlp.resolveAudioUrl("video")
        val error = result.exceptionOrNull() as AudioResolveException
        assertEquals(ResolveFailureKind.CONFIGURATION, error.kind)
    }

    @Test
    fun `bot check is classified as unavailable with cookie hint`() {
        val error = classifyYtDlpFailure(
            output = "ERROR: [youtube] abc: Sign in to confirm you're not a bot",
            exitCode = 1
        )

        assertEquals(ResolveFailureKind.UNAVAILABLE, error.kind)
        assertTrue(error.message.orEmpty().contains("cookies.txt"))
        assertFalse(error.isTransientNetworkFailure())
    }

    @Test
    fun `unavailable video is classified as unavailable`() {
        val error = classifyYtDlpFailure(
            output = "ERROR: [youtube] abc: Video unavailable",
            exitCode = 1
        )

        assertEquals(ResolveFailureKind.UNAVAILABLE, error.kind)
        assertTrue(error.message.orEmpty().startsWith("Track unavailable"))
    }

    @Test
    fun `network errors are classified as transient network failures`() {
        val error = classifyYtDlpFailure(
            output = "ERROR: Unable to download webpage: getaddrinfo failed",
            exitCode = 1
        )

        assertEquals(ResolveFailureKind.NETWORK, error.kind)
        assertTrue(error.message.orEmpty().startsWith("Network error"))
        assertTrue(error.isTransientNetworkFailure())
    }

    @Test
    fun `timeout is classified as transient network failure`() {
        val error = classifyYtDlpFailure(
            output = "",
            exitCode = null,
            timedOut = true
        )

        assertEquals(ResolveFailureKind.NETWORK, error.kind)
        assertTrue(error.isTransientNetworkFailure())
    }

    @Test
    fun `process start failure is configuration failure`() {
        val error = classifyYtDlpFailure(
            output = "",
            exitCode = null,
            startError = IOException("cannot execute")
        )

        assertEquals(ResolveFailureKind.CONFIGURATION, error.kind)
        assertFalse(error.isTransientNetworkFailure())
    }

    @Test
    fun `unknown failure keeps exit code and detail`() {
        val error = classifyYtDlpFailure(
            output = "ERROR: something unexpected happened",
            exitCode = 2
        )

        assertEquals(ResolveFailureKind.UNKNOWN, error.kind)
        assertTrue(error.message.orEmpty().contains("exit code 2"))
        assertTrue(error.message.orEmpty().contains("something unexpected happened"))
    }
}
