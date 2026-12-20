package app.stylus.providers.innertube.requests

import app.stylus.providers.innertube.Innertube
import app.stylus.providers.innertube.models.Context
import app.stylus.providers.innertube.models.PlayerResponse
import app.stylus.providers.innertube.models.bodies.PlayerBody
import app.stylus.providers.utils.runCatchingCancellable
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.util.generateNonceSuspend
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.IOException

private suspend fun Innertube.tryContexts(
    body: PlayerBody,
    checkIsValid: Boolean,
    vararg contexts: Context
): PlayerResponse? {
    var lastError: Throwable? = null

    for (context in contexts) {
        currentCoroutineContext().ensureActive()

        logger.info("Trying ${context.client.clientName} ${context.client.clientVersion} ${context.client.platform}")
        val cpn = generateNonceSuspend(16)
        val result = runCatchingCancellable {
            client.post(if (context.client.music) PLAYER_MUSIC else PLAYER) {
                setBody(
                    body.copy(
                        context = context,
                        cpn = cpn
                    )
                )

                context.apply()

                parameter("t", generateNonceSuspend(12))
                header("X-Goog-Api-Format-Version", "2")
                parameter("id", body.videoId)
            }.body<PlayerResponse>().also { logger.info("Got $it") }
        } ?: run {
            currentCoroutineContext().ensureActive()
            return null
        }

        val response = result.getOrNull()
        if (result.isFailure) {
            lastError = result.exceptionOrNull()
            // Other clients share the same network; stop hammering them and
            // let the caller retry the whole resolution with backoff.
            if (lastError?.isNetworkFailure() == true) break
        } else if (response != null && (!checkIsValid || response.isValid)) {
            return response.copy(
                cpn = cpn,
                context = context
            )
        }
    }

    lastError?.let { throw it }
    return null
}

private fun Throwable.isNetworkFailure(): Boolean = when (this) {
    is CancellationException -> false

    is IOException -> true

    is ResponseException -> response.status.value in 500..599 ||
        response.status.value == 408 ||
        response.status.value == 429

    else -> cause?.isNetworkFailure() == true
}

private val PlayerResponse.isValid
    get() = playabilityStatus?.status == "OK" &&
        streamingData?.adaptiveFormats?.any { it.url != null || it.signatureCipher != null } == true

suspend fun Innertube.player(
    body: PlayerBody,
    checkIsValid: Boolean = true
): Result<PlayerResponse?>? = runCatchingCancellable {
    tryContexts(
        body = body,
        checkIsValid = checkIsValid,
        Context.DefaultIOS,
        Context.DefaultWeb,
        Context.DefaultAndroidMusic,
        Context.DefaultTV
    )
}
