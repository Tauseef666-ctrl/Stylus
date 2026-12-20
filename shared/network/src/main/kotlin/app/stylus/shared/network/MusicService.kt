package app.stylus.shared.network

import app.stylus.providers.innertube.Innertube
import app.stylus.providers.innertube.models.PlayerResponse
import app.stylus.providers.innertube.models.bodies.NextBody
import app.stylus.providers.innertube.models.bodies.PlayerBody
import app.stylus.providers.innertube.models.bodies.SearchBody
import app.stylus.providers.innertube.requests.nextPage
import app.stylus.providers.innertube.requests.player
import app.stylus.providers.innertube.requests.searchPage
import app.stylus.providers.innertube.utils.from
import app.stylus.shared.core.model.AudioStream
import app.stylus.shared.core.model.Song
import app.stylus.shared.core.model.parseDurationText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.util.concurrent.ConcurrentHashMap

interface MusicService {
    suspend fun searchSongs(query: String, limit: Int = 30): Result<List<Song>>
    suspend fun resolveAudioStream(videoId: String): Result<AudioStream>

    /** Songs that follow [videoId] in YouTube Music's automix radio. */
    suspend fun relatedSongs(videoId: String, limit: Int = 30): Result<List<Song>>
}

@Suppress("TooGenericExceptionCaught", "TooManyFunctions")
class InnertubeMusicService internal constructor(
    private val playerProvider: suspend (String, Boolean) -> Result<PlayerResponse?>?,
    private val ytDlpResolver: suspend (String) -> Result<String>,
    private val retryPolicy: RetryPolicy,
    private val ytDlpRetryPolicy: RetryPolicy
) : MusicService {
    constructor(ytDlp: YtDlp = YtDlp()) : this(
        playerProvider = { videoId, checkIsValid ->
            Innertube.player(PlayerBody(videoId = videoId), checkIsValid = checkIsValid)
        },
        ytDlpResolver = ytDlp::resolveAudioUrl,
        retryPolicy = RetryPolicy(maxAttempts = 3, initialDelayMs = 400, maxDelayMs = 1_600),
        ytDlpRetryPolicy = RetryPolicy(maxAttempts = 2, initialDelayMs = 500, maxDelayMs = 1_500)
    )

    private val inFlightResolutions = ConcurrentHashMap<String, CompletableDeferred<Result<AudioStream>>>()

    override suspend fun searchSongs(query: String, limit: Int): Result<List<Song>> = resultOf {
        require(query.isNotBlank()) { "Search query must not be blank" }

        val page = try {
            retryTransient(retryPolicy) {
                awaitProviderResponse("searching for music") {
                    Innertube.searchPage(
                        body = SearchBody(
                            query = query,
                            params = Innertube.SearchFilter.Song.value
                        ),
                        fromMusicShelfRendererContent = Innertube.SongItem.Companion::from
                    )
                }
            }
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            throw exception.toUserFacingFailure("searching for music")
        } ?: error("The search provider returned no response")

        page.items
            .orEmpty()
            .map { it.toSharedSong() }
            .take(limit)
    }

    override suspend fun relatedSongs(videoId: String, limit: Int): Result<List<Song>> = resultOf {
        require(videoId.isNotBlank()) { "Video id must not be blank" }

        val page = try {
            retryTransient(retryPolicy) {
                awaitProviderResponse("loading radio tracks") {
                    Innertube.nextPage(NextBody(videoId = videoId))
                }
            }
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            throw exception.toUserFacingFailure("loading radio tracks")
        }

        page.itemsPage
            ?.items
            .orEmpty()
            .mapNotNull { item -> item.toSharedSong().takeIf { it.id != videoId } }
            .distinctBy(Song::id)
            .take(limit)
    }

    @Suppress("SwallowedException")
    override suspend fun resolveAudioStream(videoId: String): Result<AudioStream> {
        if (videoId.isBlank()) {
            return Result.failure(IllegalArgumentException("Video id must not be blank"))
        }

        // Share one in-flight resolution per video id. Followers await the
        // leader; if the leader is cancelled they take over instead of failing
        // with someone else's cancellation.
        while (true) {
            currentCoroutineContext().ensureActive()

            val existing = inFlightResolutions[videoId]
            if (existing != null) {
                try {
                    return existing.await()
                } catch (exception: CancellationException) {
                    // Only the leader was cancelled; a follower loops to take over.
                    currentCoroutineContext().ensureActive()
                    inFlightResolutions.remove(videoId, existing)
                }
            } else {
                val shared = CompletableDeferred<Result<AudioStream>>()
                val raced = inFlightResolutions.putIfAbsent(videoId, shared)
                if (raced != null) {
                    shared.cancel()
                } else {
                    return runSharedResolution(videoId, shared)
                }
            }
        }
    }

    private suspend fun runSharedResolution(
        videoId: String,
        shared: CompletableDeferred<Result<AudioStream>>
    ): Result<AudioStream> = try {
        val result = resolveAudioStreamOnce(videoId)
        shared.complete(result)
        result
    } catch (exception: CancellationException) {
        shared.cancel()
        throw exception
    } catch (exception: Exception) {
        val result = Result.failure<AudioStream>(exception)
        shared.complete(result)
        result
    } finally {
        inFlightResolutions.remove(videoId, shared)
    }

    private suspend fun resolveAudioStreamOnce(videoId: String): Result<AudioStream> = resultOf {
        val direct = resolveDirectAudio(videoId)
        val ytDlpResult = resolveWithYtDlp(videoId)
        val ytDlpUrl = ytDlpResult.getOrNull()

        // yt-dlp handles the JavaScript challenge and cookies; when it fails,
        // fall back to the direct Innertube URL if one is available.
        val resolvedUrl = ytDlpUrl ?: direct.url
            ?: throw buildResolutionFailure(direct, ytDlpResult.exceptionOrNull())

        AudioStream(
            url = resolvedUrl,
            mimeType = direct.format?.mimeType,
            bitrate = direct.format?.bitrate ?: direct.format?.averageBitrate,
            contentLength = direct.format?.contentLength,
            durationMs = direct.format?.approxDurationMs
        )
    }

    private suspend fun resolveDirectAudio(videoId: String): DirectAudio {
        var failure: Throwable? = null

        val validResponse = try {
            fetchPlayer(videoId, checkIsValid = true)
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            failure = exception
            null
        }

        // A network failure already exhausted its retries; retrying the raw
        // request would only double the wait. A null response from a valid
        // request (restricted/unplayable) is where the raw fallback helps.
        val response = validResponse ?: if (failure == null) {
            try {
                fetchPlayer(videoId, checkIsValid = false)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                failure = exception
                null
            }
        } else {
            null
        }

        val formats = response
            ?.streamingData
            ?.adaptiveFormats
            .orEmpty()

        val directFormat = formats
            .asSequence()
            .filter { it.url != null }
            .filter { it.mimeType.startsWith("audio/") }
            .maxByOrNull { it.bitrate ?: it.averageBitrate ?: 0 }

        val directUrl = directFormat?.url
            ?: response?.streamingData?.highestQualityFormat?.url

        return DirectAudio(
            url = directUrl,
            format = directFormat,
            response = response,
            failure = failure
        )
    }

    private suspend fun fetchPlayer(videoId: String, checkIsValid: Boolean): PlayerResponse? =
        retryTransient(retryPolicy) {
            awaitProviderResponse("resolving audio") {
                playerProvider(videoId, checkIsValid)
            }
        }

    private suspend fun resolveWithYtDlp(videoId: String): Result<String> = try {
        val url = retryTransient(ytDlpRetryPolicy) {
            ytDlpResolver(videoId).getOrThrow()
        }
        Result.success(url)
    } catch (exception: CancellationException) {
        throw exception
    } catch (exception: Exception) {
        Result.failure(exception)
    }

    private suspend fun <T> awaitProviderResponse(
        action: String,
        block: suspend () -> Result<T>?
    ): T {
        val result = block() ?: run {
            currentCoroutineContext().ensureActive()
            throw AudioResolveException(
                ResolveFailureKind.NETWORK,
                "Network error while $action. Check your connection and try again."
            )
        }
        return result.getOrThrow()
    }

    private fun buildResolutionFailure(direct: DirectAudio, ytDlpError: Throwable?): AudioResolveException =
        playabilityFailure(direct, ytDlpError)
            ?: ytDlpUnavailableFailure(ytDlpError)
            ?: networkFailure(direct, ytDlpError)
            ?: ytDlpOtherFailure(ytDlpError)
            ?: direct.failure?.toUserFacingFailure("resolving audio")
            ?: AudioResolveException(
                ResolveFailureKind.CONFIGURATION,
                "No playable audio URL returned by YouTube. " +
                    "Install yt-dlp (and Deno) or set STYLUS_YTDLP to enable the resolver. " +
                    "If YouTube asks you to confirm you are not a bot, provide a cookies.txt " +
                    "via STYLUS_COOKIES or ~/.config/stylus/cookies.txt."
            )

    private fun playabilityFailure(direct: DirectAudio, ytDlpError: Throwable?): AudioResolveException? {
        val playability = direct.response?.playabilityStatus ?: return null
        val status = playability.status
        if (status.isNullOrBlank() || status == "OK") return null

        val reason = playability.reason
            ?: playability.errorScreen?.playerErrorMessageRenderer?.subreason?.text?.takeIf(String::isNotBlank)
        val detail = listOfNotNull(status, reason).joinToString(": ")
        val needsCookies = status == "LOGIN_REQUIRED" || reason?.contains("bot", ignoreCase = true) == true
        val hint = if (needsCookies) {
            " Provide a cookies.txt via STYLUS_COOKIES or ~/.config/stylus/cookies.txt " +
                "if YouTube asks you to confirm you are not a bot."
        } else {
            ""
        }
        return AudioResolveException(
            ResolveFailureKind.UNAVAILABLE,
            "Track unavailable or restricted on YouTube ($detail).$hint".trim(),
            ytDlpError ?: direct.failure
        )
    }

    private fun ytDlpUnavailableFailure(ytDlpError: Throwable?): AudioResolveException? {
        val error = ytDlpError as? AudioResolveException ?: return null
        if (error.kind != ResolveFailureKind.UNAVAILABLE) return null

        return AudioResolveException(
            ResolveFailureKind.UNAVAILABLE,
            error.message ?: "Track unavailable or restricted on YouTube.",
            error
        )
    }

    private fun networkFailure(direct: DirectAudio, ytDlpError: Throwable?): AudioResolveException? {
        val ytDlpNetwork = (ytDlpError as? AudioResolveException)?.kind == ResolveFailureKind.NETWORK
        if (direct.failure?.isTransientNetworkFailure() != true && !ytDlpNetwork) return null

        val detail = (ytDlpError ?: direct.failure)?.message
            ?.lineSequence()
            ?.firstOrNull(String::isNotBlank)
            ?.take(200)
        return AudioResolveException(
            ResolveFailureKind.NETWORK,
            "Network error while resolving audio. Check your connection and try again." +
                detail?.let { " ($it)" }.orEmpty(),
            ytDlpError ?: direct.failure
        )
    }

    private fun ytDlpOtherFailure(ytDlpError: Throwable?): AudioResolveException? {
        if (ytDlpError == null) return null
        if (ytDlpError is AudioResolveException) {
            return AudioResolveException(
                ytDlpError.kind,
                ytDlpError.message ?: "Could not resolve audio.",
                ytDlpError
            )
        }
        return AudioResolveException(
            ResolveFailureKind.UNKNOWN,
            "Could not resolve audio: ${ytDlpError.message ?: ytDlpError::class.simpleName}",
            ytDlpError
        )
    }

    private fun Throwable.toUserFacingFailure(action: String): AudioResolveException = when {
        this is AudioResolveException -> this

        isTransientNetworkFailure() -> AudioResolveException(
            ResolveFailureKind.NETWORK,
            "Network error while $action. Check your connection and try again.",
            this
        )

        else -> AudioResolveException(
            ResolveFailureKind.UNKNOWN,
            "Could not $action: ${message ?: this::class.simpleName}",
            this
        )
    }

    private fun Innertube.SongItem.toSharedSong() = Song(
        id = key,
        title = info?.name.orEmpty(),
        artistsText = authors
            ?.mapNotNull { it.name }
            ?.joinToString(", ")
            ?.takeIf(String::isNotBlank),
        albumTitle = album?.name,
        durationText = durationText,
        durationSeconds = parseDurationText(durationText),
        thumbnailUrl = thumbnail?.url,
        explicit = explicit
    )

    private data class DirectAudio(
        val url: String?,
        val format: PlayerResponse.StreamingData.AdaptiveFormat?,
        val response: PlayerResponse?,
        val failure: Throwable?
    )
}

@Suppress("TooGenericExceptionCaught")
private inline fun <T> resultOf(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (exception: CancellationException) {
    throw exception
} catch (exception: Exception) {
    Result.failure(exception)
}
