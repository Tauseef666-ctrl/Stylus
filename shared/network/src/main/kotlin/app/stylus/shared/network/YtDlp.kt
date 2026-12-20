package app.stylus.shared.network

import app.stylus.shared.core.platform.ToolLocator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Small sidecar wrapper around yt-dlp.
 *
 * YouTube changes its player response regularly and often requires a PO token
 * for direct streaming. In practice, yt-dlp (plus a JavaScript runtime such as
 * Deno for signature challenges) is the reliable way to obtain a URL that the
 * server will actually stream.
 *
 * Cookies are optional but strongly recommended: without them YouTube may
 * answer with "Sign in to confirm you're not a bot". Provide a Netscape
 * `cookies.txt` via `STYLUS_COOKIES`, or place it at
 * `~/.config/stylus/cookies.txt`.
 */
@Suppress("TooGenericExceptionCaught")
class YtDlp(
    private val executable: String? = findExecutable(),
    private val cookiesFile: String? = findCookiesFile(),
    private val timeoutSeconds: Long = DEFAULT_TIMEOUT_SECONDS
) {
    init {
        require(timeoutSeconds > 0) { "timeoutSeconds must be positive" }
    }

    private val debug: Boolean = !System.getenv("STYLUS_YTDLP_DEBUG").isNullOrBlank()

    val isAvailable: Boolean
        get() = executable != null

    val diagnostics: String
        get() = "executable=${executable ?: "none"} cookies=${cookiesFile ?: "none"}"

    suspend fun getAudioUrl(videoId: String): String? = resolveAudioUrl(videoId).getOrNull()

    internal suspend fun resolveAudioUrl(videoId: String): Result<String> = withContext(Dispatchers.IO) {
        val binary = executable ?: return@withContext Result.failure(
            AudioResolveException(
                ResolveFailureKind.CONFIGURATION,
                "No playable audio URL returned by YouTube. Install yt-dlp (and Deno) or set " +
                    "STYLUS_YTDLP to enable the resolver. If YouTube asks you to confirm you are not a bot, " +
                    "provide a cookies.txt via STYLUS_COOKIES or ~/.config/stylus/cookies.txt."
            )
        )

        val outcome = run(commandFor(binary, videoId))
        val url = outcome.output.lineSequence().firstOrNull {
            it.startsWith("http://") || it.startsWith("https://")
        }

        if (outcome.startError == null && !outcome.timedOut && outcome.exitCode == 0 && url != null) {
            Result.success(url)
        } else {
            Result.failure(classifyYtDlpFailure(outcome))
        }
    }

    private suspend fun run(command: List<String>): YtDlpOutcome {
        val process = try {
            ProcessBuilder(command)
                .redirectErrorStream(true)
                .also { builder ->
                    ToolLocator.augmentPath(
                        builder,
                        additionalDirectories = executable?.let {
                            File(it).parentFile?.absolutePath
                        }?.let(::listOf).orEmpty()
                    )
                }
                .start()
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            return YtDlpOutcome(startError = exception)
        }

        return try {
            val (finished, output) = readOutput(process)
            val exitCode = if (finished) process.exitValue() else null

            if (debug) {
                System.err.println("[yt-dlp] command=${command.joinToString(" ")}")
                System.err.println(
                    "[yt-dlp] finished=$finished exit=${exitCode ?: "timeout"}"
                )
                System.err.println("[yt-dlp] output=${output.take(2_000)}")
            }

            YtDlpOutcome(output = output, exitCode = exitCode, timedOut = !finished)
        } finally {
            if (process.isAlive) process.destroyForcibly()
        }
    }

    private suspend fun readOutput(process: Process): Pair<Boolean, String> = coroutineScope {
        // Consume stdout while the process runs. Waiting first with stdout
        // still unread can deadlock if yt-dlp writes more than the pipe
        // buffer, and it also blocks forever after a timeout.
        val outputDeferred = async(Dispatchers.IO) {
            try {
                process.inputStream.bufferedReader().use { it.readText() }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                ""
            }
        }

        // Solving the player JavaScript challenge can take several seconds,
        // especially the first time Deno caches its runtime.
        var finished = false
        try {
            val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(timeoutSeconds)
            while (!finished && System.nanoTime() < deadline) {
                currentCoroutineContext().ensureActive()
                finished = process.waitFor(100, TimeUnit.MILLISECONDS)
            }
        } finally {
            if (!finished && process.isAlive) process.destroyForcibly()
        }

        // Killing the process can close the pipe mid-read, so treat a
        // failed read as empty output instead of failing the resolve.
        val output = try {
            outputDeferred.await()
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            ""
        }

        finished to output
    }

    private fun commandFor(binary: String, videoId: String): List<String> = buildList {
        add(binary)
        add("--no-playlist")
        add("--no-warnings")

        // Many dual-stack networks advertise IPv6 but cannot actually reach
        // YouTube over it, which makes yt-dlp hang while fetching the watch
        // page. IPv4 is universally available; set STYLUS_YTDLP_IPV6=1 to
        // keep IPv6 for IPv6-only setups.
        if (System.getenv("STYLUS_YTDLP_IPV6").isNullOrBlank()) {
            add("--force-ipv4")
        }

        add("--socket-timeout")
        add("15")
        add("--get-url")
        add("--format")
        add("bestaudio[ext=m4a]/bestaudio/best")
        cookiesFile?.let {
            add("--cookies")
            add(it)
        }
        add("https://music.youtube.com/watch?v=$videoId")
    }

    companion object {
        const val DEFAULT_TIMEOUT_SECONDS: Long = 60L

        private fun findExecutable(): String? = ToolLocator.find(
            envVar = "STYLUS_YTDLP",
            names = if (ToolLocator.isWindows) {
                listOf("yt-dlp.exe", "yt-dlp")
            } else {
                listOf("yt-dlp")
            }
        )

        fun findCookiesFile(): String? {
            System.getenv("STYLUS_COOKIES")
                ?.takeIf(String::isNotBlank)
                ?.let(::File)
                ?.takeIf(File::canRead)
                ?.let { return it.absolutePath }

            val userHome = System.getProperty("user.home").orEmpty()
            val appData = System.getenv("APPDATA").orEmpty()
            val xdgConfig = System.getenv("XDG_CONFIG_HOME").orEmpty()

            val candidates = listOf(
                "$xdgConfig/stylus/cookies.txt",
                if (xdgConfig.isBlank()) "$userHome/.config/stylus/cookies.txt" else "",
                "$userHome/.config/Stylus/cookies.txt",
                "$appData/Stylus/cookies.txt",
                "$appData/stylus/cookies.txt"
            )

            return candidates
                .filter(String::isNotBlank)
                .firstOrNull { File(it).canRead() }
        }
    }
}

internal data class YtDlpOutcome(
    val output: String = "",
    val exitCode: Int? = null,
    val timedOut: Boolean = false,
    val startError: Throwable? = null
)

internal fun classifyYtDlpFailure(outcome: YtDlpOutcome): AudioResolveException =
    classifyYtDlpFailure(
        output = outcome.output,
        exitCode = outcome.exitCode,
        timedOut = outcome.timedOut,
        startError = outcome.startError
    )

internal fun classifyYtDlpFailure(
    output: String,
    exitCode: Int?,
    timedOut: Boolean = false,
    startError: Throwable? = null
): AudioResolveException = when {
    startError != null -> AudioResolveException(
        ResolveFailureKind.CONFIGURATION,
        "yt-dlp could not be started: ${startError.message ?: startError::class.simpleName}.",
        startError
    )

    timedOut -> AudioResolveException(
        ResolveFailureKind.NETWORK,
        "Network error: yt-dlp timed out while contacting YouTube. Check your connection and try again."
    )

    else -> {
        val text = output.lowercase()
        val detail = lastMeaningfulLine(output)
        when {
            BOT_CHECK_MARKERS.any(text::contains) -> AudioResolveException(
                ResolveFailureKind.UNAVAILABLE,
                "Track unavailable: YouTube requires sign-in or bot verification. " +
                    "Provide a cookies.txt via STYLUS_COOKIES or ~/.config/stylus/cookies.txt."
            )

            UNAVAILABLE_MARKERS.any(text::contains) -> AudioResolveException(
                ResolveFailureKind.UNAVAILABLE,
                "Track unavailable or restricted on YouTube." +
                    detail?.let { " ($it)" }.orEmpty()
            )

            NETWORK_MARKERS.any(text::contains) -> AudioResolveException(
                ResolveFailureKind.NETWORK,
                "Network error while resolving audio with yt-dlp. Check your connection and try again."
            )

            else -> AudioResolveException(
                ResolveFailureKind.UNKNOWN,
                "Could not resolve audio with yt-dlp " +
                    "(${exitCode?.let { "exit code $it" } ?: "no exit code"})" +
                    detail?.let { ": $it" }.orEmpty()
            )
        }
    }
}

private val BOT_CHECK_MARKERS = listOf(
    "sign in to confirm",
    "not a bot",
    "login_required",
    "confirm your age",
    "age-restricted"
)

private val UNAVAILABLE_MARKERS = listOf(
    "video unavailable",
    "this video is unavailable",
    "private video",
    "has been removed",
    "not available in your country",
    "content is not available",
    "members-only",
    "requested format is not available"
)

private val NETWORK_MARKERS = listOf(
    "unable to download",
    "failed to resolve",
    "getaddrinfo",
    "name resolution",
    "connection refused",
    "connection reset",
    "timed out",
    "timeout",
    "network is unreachable",
    "no route to host",
    "temporary failure",
    "remote end closed",
    "unable to connect",
    "http error 5",
    "http error 429",
    "eof occurred",
    "certificate verify failed",
    "ssl:"
)

private fun lastMeaningfulLine(output: String): String? = output
    .lineSequence()
    .map(String::trim)
    .filter(String::isNotEmpty)
    .lastOrNull()
    ?.removePrefix("ERROR:")
    ?.trim()
    ?.takeIf(String::isNotEmpty)
    ?.take(160)
