package app.stylus.android.service

import androidx.annotation.OptIn
import androidx.media3.common.PlaybackException
import androidx.media3.common.ParserException
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import app.stylus.android.utils.findCause
import java.io.EOFException
import java.io.FileNotFoundException
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.nio.channels.UnresolvedAddressException

@OptIn(UnstableApi::class)
object PlaybackRetryPolicy {
    const val MAX_RETRIES = 5

    private const val BASE_DELAY_MS = 1_000L
    private const val MAX_DELAY_MS = 15_000L

    fun retryDelayMillis(attempt: Int): Long =
        (BASE_DELAY_MS shl attempt.coerceIn(0, 4)).coerceAtMost(MAX_DELAY_MS)

    fun isRetryableHttpCode(responseCode: Int): Boolean =
        responseCode == 403 ||
            responseCode == 408 ||
            responseCode == 416 ||
            responseCode == 429 ||
            responseCode in 500..599

    fun shouldRetry(error: PlaybackException, attempt: Int): Boolean =
        attempt < MAX_RETRIES && isRetryable(error)

    fun isRetryable(error: PlaybackException): Boolean {
        if (error.isNonRetryablePlaybackException()) return false

        error.findCause<HttpDataSource.InvalidResponseCodeException>()?.let {
            return isRetryableHttpCode(it.responseCode)
        }

        if (error.errorCode in transientErrorCodes) return true

        if (
            error.findCause<HttpDataSource.HttpDataSourceException>() != null ||
            error.findCause<UnresolvedAddressException>() != null ||
            error.findCause<UnknownHostException>() != null ||
            error.findCause<ConnectException>() != null ||
            error.findCause<NoRouteToHostException>() != null ||
            error.findCause<SocketTimeoutException>() != null ||
            error.findCause<SocketException>() != null ||
            error.findCause<EOFException>() != null
        ) return true

        return error.findCause<IOException>()
            ?.let { it !is FileNotFoundException && it !is ParserException } == true
    }

    private fun PlaybackException.isNonRetryablePlaybackException() =
        findCause<PlayableFormatNotFoundException>() != null ||
            findCause<UnplayableException>() != null ||
            findCause<LoginRequiredException>() != null ||
            findCause<RestrictedVideoException>() != null ||
            findCause<VideoIdMismatchException>() != null

    private val transientErrorCodes = setOf(
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
        PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE,
        PlaybackException.ERROR_CODE_TIMEOUT
    )
}
