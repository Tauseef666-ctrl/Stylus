@file:OptIn(UnstableApi::class)

package app.stylus.android.service

import androidx.annotation.OptIn
import androidx.annotation.StringRes
import androidx.media3.common.PlaybackException
import androidx.media3.common.ParserException
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import app.stylus.android.R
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

class PlayableFormatNotFoundException(cause: Throwable? = null) : PlaybackException(
    /* message = */ "Playable format not found",
    /* cause = */ cause,
    /* errorCode = */ ERROR_CODE_IO_FILE_NOT_FOUND
)

class UnplayableException(cause: Throwable? = null) : PlaybackException(
    /* message = */ "Unplayable",
    /* cause = */ cause,
    /* errorCode = */ ERROR_CODE_IO_UNSPECIFIED
)

class LoginRequiredException(cause: Throwable? = null) : PlaybackException(
    /* message = */ "Login required",
    /* cause = */ cause,
    /* errorCode = */ ERROR_CODE_AUTHENTICATION_EXPIRED
)

class VideoIdMismatchException(cause: Throwable? = null) : PlaybackException(
    /* message = */ "Requested video ID doesn't match returned video ID",
    /* cause = */ cause,
    /* errorCode = */ ERROR_CODE_IO_UNSPECIFIED
)

class RestrictedVideoException(cause: Throwable? = null) : PlaybackException(
    /* message = */ "This video is restricted",
    /* cause = */ cause,
    /* errorCode = */ ERROR_CODE_PARENTAL_CONTROL_RESTRICTED
)

@StringRes
fun PlaybackException.userMessageRes(): Int = when {
    findCause<PlayableFormatNotFoundException>() != null -> R.string.error_unplayable
    findCause<UnplayableException>() != null -> R.string.error_source_deleted
    findCause<LoginRequiredException>() != null ||
        findCause<RestrictedVideoException>() != null -> R.string.error_server_restrictions
    findCause<VideoIdMismatchException>() != null -> R.string.error_id_mismatch
    findCause<HttpDataSource.InvalidResponseCodeException>()
        ?.responseCode?.let { it == 401 || it == 403 } == true ->
        R.string.error_server_restrictions
    isNetworkFailure() -> R.string.error_network
    else -> R.string.error_unknown_playback
}

private fun PlaybackException.isNetworkFailure(): Boolean {
    if (
        errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
        errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ||
        errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ||
        errorCode == PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE ||
        errorCode == PlaybackException.ERROR_CODE_TIMEOUT
    ) return true

    if (
        findCause<HttpDataSource.HttpDataSourceException>() != null ||
        findCause<UnresolvedAddressException>() != null ||
        findCause<UnknownHostException>() != null ||
        findCause<ConnectException>() != null ||
        findCause<NoRouteToHostException>() != null ||
        findCause<SocketTimeoutException>() != null ||
        findCause<SocketException>() != null ||
        findCause<EOFException>() != null
    ) return true

    return findCause<IOException>()?.let {
        it !is FileNotFoundException && it !is ParserException
    } == true
}
