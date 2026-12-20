package app.stylus.shared.network

import app.stylus.providers.innertube.models.PlayerResponse
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import java.net.UnknownHostException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class MusicServiceTest {
    private val fastRetry = RetryPolicy(maxAttempts = 2, initialDelayMs = 10, maxDelayMs = 100)

    private fun service(
        player: suspend (String, Boolean) -> Result<PlayerResponse?>?,
        ytDlp: suspend (String) -> Result<String> = {
            Result.failure(AudioResolveException(ResolveFailureKind.CONFIGURATION, "yt-dlp missing"))
        },
        retry: RetryPolicy = fastRetry,
        ytDlpRetry: RetryPolicy = fastRetry
    ) = InnertubeMusicService(
        playerProvider = player,
        ytDlpResolver = ytDlp,
        retryPolicy = retry,
        ytDlpRetryPolicy = ytDlpRetry
    )

    @Test
    fun `failed yt-dlp retries transient error then falls back to direct Innertube audio`() = runTest {
        var ytDlpCalls = 0
        val service = service(
            player = { _, _ -> Result.success(playerResponse()) },
            ytDlp = {
                ytDlpCalls++
                Result.failure(AudioResolveException(ResolveFailureKind.NETWORK, "offline"))
            }
        )

        val stream = service.resolveAudioStream("video").getOrThrow()

        assertEquals("https://example.com/audio.m4a", stream.url)
        assertEquals("audio/mp4", stream.mimeType)
        assertEquals(2, ytDlpCalls)
    }

    @Test
    fun `retries transient Innertube failure before succeeding`() = runTest {
        var playerCalls = 0
        val service = service(
            player = { _, _ ->
                playerCalls++
                if (playerCalls == 1) {
                    Result.failure(UnknownHostException("offline"))
                } else {
                    Result.success(playerResponse())
                }
            }
        )

        val stream = service.resolveAudioStream("video").getOrThrow()

        assertEquals("https://example.com/audio.m4a", stream.url)
        assertEquals(2, playerCalls)
    }

    @Test
    fun `classifies network failure when both resolvers fail`() = runTest {
        var playerCalls = 0
        var ytDlpCalls = 0
        val service = service(
            player = { _, _ ->
                playerCalls++
                Result.failure(UnknownHostException("offline"))
            },
            ytDlp = {
                ytDlpCalls++
                Result.failure(AudioResolveException(ResolveFailureKind.NETWORK, "offline"))
            }
        )

        val error = service.resolveAudioStream("video").exceptionOrNull()

        assertTrue(error is AudioResolveException)
        assertEquals(ResolveFailureKind.NETWORK, error.kind)
        assertTrue(error.message.orEmpty().startsWith("Network error"))
        assertEquals(2, playerCalls)
        assertEquals(2, ytDlpCalls)
    }

    @Test
    fun `restricted track reports unavailable and inspects raw player response`() = runTest {
        val requestedValidity = mutableListOf<Boolean>()
        val service = service(
            player = { _, checkIsValid ->
                requestedValidity += checkIsValid
                if (checkIsValid) {
                    Result.success(null)
                } else {
                    Result.success(
                        PlayerResponse(
                            playabilityStatus = PlayerResponse.PlayabilityStatus(
                                status = "LOGIN_REQUIRED",
                                reason = "Sign in to confirm you're not a bot"
                            ),
                            playerConfig = null,
                            streamingData = null,
                            videoDetails = null
                        )
                    )
                }
            }
        )

        val error = service.resolveAudioStream("video").exceptionOrNull() as AudioResolveException

        assertEquals(ResolveFailureKind.UNAVAILABLE, error.kind)
        assertTrue(error.message.orEmpty().contains("LOGIN_REQUIRED"))
        assertTrue(error.message.orEmpty().contains("cookies.txt"))
        assertEquals(listOf(true, false), requestedValidity)
    }

    @Test
    fun `missing yt-dlp and no direct url reports configuration failure`() = runTest {
        val service = service(
            player = { _, _ ->
                Result.success(
                    PlayerResponse(
                        playabilityStatus = PlayerResponse.PlayabilityStatus(status = "OK"),
                        playerConfig = null,
                        streamingData = null,
                        videoDetails = null
                    )
                )
            }
        )

        val error = service.resolveAudioStream("video").exceptionOrNull() as AudioResolveException

        assertEquals(ResolveFailureKind.CONFIGURATION, error.kind)
        assertEquals("yt-dlp missing", error.message)
    }

    @Test
    fun `deduplicates concurrent resolutions for the same video`() = runTest {
        val gate = CompletableDeferred<Unit>()
        var playerCalls = 0
        val service = service(
            player = { _, _ ->
                playerCalls++
                gate.await()
                Result.success(playerResponse())
            }
        )

        val first = async { service.resolveAudioStream("video") }
        val second = async { service.resolveAudioStream("video") }
        runCurrent()

        assertEquals(1, playerCalls)

        gate.complete(Unit)
        val results = listOf(first.await(), second.await())

        assertTrue(results.all { it.isSuccess })
        assertNotNull(results.first().getOrNull())
        assertEquals(1, playerCalls)
    }

    private fun playerResponse(
        status: String = "OK",
        url: String? = "https://example.com/audio.m4a"
    ) = PlayerResponse(
        playabilityStatus = PlayerResponse.PlayabilityStatus(status = status),
        playerConfig = null,
        streamingData = url?.let {
            PlayerResponse.StreamingData(
                adaptiveFormats = listOf(
                    PlayerResponse.StreamingData.AdaptiveFormat(
                        itag = 140,
                        mimeType = "audio/mp4",
                        bitrate = 128_000,
                        averageBitrate = 128_000,
                        contentLength = 1_000,
                        audioQuality = "AUDIO_QUALITY_MEDIUM",
                        approxDurationMs = 60_000,
                        lastModified = null,
                        loudnessDb = null,
                        audioSampleRate = 44_100,
                        url = it,
                        signatureCipher = null
                    )
                ),
                expiresInSeconds = 21_600
            )
        },
        videoDetails = null
    )
}
