package app.stylus.shared.network

import app.stylus.providers.innertube.InvalidHttpCodeException
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.ServerResponseException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/** Why audio resolution failed, so the UI can tell the cases apart. */
enum class ResolveFailureKind {
    /** Transient network problem; trying again later can work. */
    NETWORK,

    /** Track is unavailable, private, age/region restricted or bot-checked. */
    UNAVAILABLE,

    /** No resolver tool (yt-dlp) is installed or configured. */
    CONFIGURATION,

    /** Anything else, usually with the provider's raw reason attached. */
    UNKNOWN
}

class AudioResolveException(
    val kind: ResolveFailureKind,
    message: String,
    cause: Throwable? = null
) : Exception(message, cause)

internal class RetryPolicy(
    val maxAttempts: Int = 3,
    val initialDelayMs: Long = 400,
    val maxDelayMs: Long = 1_600
) {
    init {
        require(maxAttempts >= 1) { "maxAttempts must be at least 1" }
        require(initialDelayMs >= 0) { "initialDelayMs must not be negative" }
        require(maxDelayMs >= initialDelayMs) { "maxDelayMs must be at least initialDelayMs" }
    }

    /** Exponential delay before the next attempt; [attempt] is the 1-based failed attempt. */
    fun delayFor(attempt: Int): Long {
        var delay = initialDelayMs
        repeat((attempt - 1).coerceAtLeast(0)) {
            delay = if (delay >= maxDelayMs) maxDelayMs else (delay * 2).coerceAtMost(maxDelayMs)
        }
        return delay
    }
}

/**
 * Runs [block] with bounded exponential backoff for transient failures.
 * Cancellation is never caught, retried or delayed.
 */
@Suppress("TooGenericExceptionCaught")
internal suspend fun <T> retryTransient(
    policy: RetryPolicy,
    isTransient: (Throwable) -> Boolean = Throwable::isTransientNetworkFailure,
    block: suspend (attempt: Int) -> T
): T {
    var attempt = 1
    while (true) {
        try {
            return block(attempt)
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            if (attempt >= policy.maxAttempts || !isTransient(exception)) throw exception
            currentCoroutineContext().ensureActive()
            delay(policy.delayFor(attempt))
            attempt++
        }
    }
}

internal fun Throwable.isTransientNetworkFailure(): Boolean = when (this) {
    is CancellationException -> false

    is AudioResolveException -> kind == ResolveFailureKind.NETWORK

    is UnknownHostException,
    is ConnectException,
    is NoRouteToHostException,
    is SocketTimeoutException,
    is IOException -> true

    is ClientRequestException -> response.status.value == 408 || response.status.value == 429

    is ServerResponseException -> true

    is ResponseException -> response.status.value in 500..599 ||
        response.status.value == 408 ||
        response.status.value == 429

    is InvalidHttpCodeException -> code in 500..599 || code == 408 || code == 429

    else -> cause?.isTransientNetworkFailure() == true
}
