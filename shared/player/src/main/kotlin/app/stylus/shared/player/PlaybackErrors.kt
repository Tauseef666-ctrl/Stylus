package app.stylus.shared.player

/**
 * Turns technical playback failures into short, actionable messages and
 * classifies the failures that a fresh stream resolution can recover from.
 */
object PlaybackErrors {
    private const val FALLBACK_PLAYBACK = "Playback failed. Please try again."
    private const val MAX_MESSAGE_LENGTH = 220

    private const val FFMPEG_MISSING =
        "FFmpeg is not installed or could not be started. Install ffmpeg or set STYLUS_FFMPEG."
    private const val AUDIO_DEVICE_MISSING =
        "No audio output device is available. Check your speakers or headphones and try again."
    private const val STREAM_EXPIRED =
        "The audio stream link expired or was rejected. Reconnecting may help."
    private const val CONNECTION_TIMEOUT =
        "The connection timed out. Check your internet connection and try again."
    private const val SERVICE_UNAVAILABLE =
        "The music service is temporarily unavailable. Please try again."
    private const val NETWORK_INTERRUPTED =
        "The network connection was interrupted. Check your internet connection and try again."
    private const val DECODE_FAILED = "This track could not be decoded and may be unavailable."

    private val httpStatusRegex = Regex("""(?:server returned|http error)\s+(\d{3})""")
    private val eofRegex = Regex("""\beof\b""")
    private val technicalRegex = Regex(
        """(?i)(\b\w+(?:exception|error)\b|\bat\s+[\w.$]+\(|caused by:|stack\s?trace|java\.|javax\.|kotlin\w*\.)"""
    )

    private val timeoutPhrases = listOf(
        "timed out",
        "timeout",
        "deadline exceeded"
    )
    private val busyPhrases = listOf(
        "too many requests",
        "temporarily unavailable",
        "service unavailable"
    )
    private val networkPhrases = listOf(
        "network error",
        "network connection was interrupted",
        "connection refused",
        "connection reset",
        "connection closed",
        "connection aborted",
        "connection lost",
        "broken pipe",
        "network is unreachable",
        "host is unreachable",
        "network is down",
        "no route to host",
        "temporary failure in name resolution",
        "failed to resolve hostname",
        "name or service not known",
        "unable to resolve host",
        "unresolvedaddress",
        "unknownhost",
        "socketexception",
        "connectexception",
        "ioexception",
        "input/output error",
        "i/o error",
        "unexpected end of file",
        "end of file",
        "premature end",
        "stream closed",
        "pipe closed",
        "software caused connection abort",
        "unable to connect",
        "failed to connect",
        "connect failed"
    )
    private val expiredPhrases = listOf(
        "forbidden",
        "access denied",
        "expired",
        "url signature",
        "410 gone"
    )
    private val decodePhrases = listOf(
        "invalid data found",
        "unsupported codec",
        "unknown codec",
        "decoder not found",
        "could not find codec",
        "no decoder"
    )
    private val missingFfmpegPhrases = listOf(
        "cannot run program",
        "ffmpeg is not installed",
        "ffmpeg not found",
        "unable to locate ffmpeg"
    )
    private val audioDevicePhrases = listOf(
        "line unsupported",
        "could not get audio output line",
        "no audio output",
        "source data line",
        "audio device"
    )

    /** True when re-resolving the stream and retrying could succeed. */
    fun isTransient(raw: String?): Boolean {
        val text = raw?.trim()?.lowercase().orEmpty()
        if (text.isEmpty()) return false

        if (isMissingFfmpeg(text) || isAudioDeviceFailure(text) || isDecodeFailure(text)) {
            return false
        }
        return isExpiredFailure(text) ||
            isTimeoutFailure(text) ||
            isServiceBusy(text) ||
            isNetworkFailure(text)
    }

    /** Message for a playback failure. Never exposes raw decoder or JVM text. */
    fun playbackMessage(raw: String?, fallback: String = FALLBACK_PLAYBACK): String {
        val text = raw?.trim()?.lowercase().orEmpty()
        return mappedMessage(text) ?: fallback
    }

    /**
     * Message for an operation failure such as resolving a stream. Keeps
     * provider-authored hints ("install yt-dlp...") while replacing raw
     * network errors and stack traces.
     */
    fun operationMessage(raw: String?, fallback: String): String {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) return fallback

        mappedMessage(text.lowercase())?.let { return it }
        if (looksTechnical(text)) return fallback

        val firstLine = text.lineSequence().firstOrNull()?.trim().orEmpty()
        if (firstLine.isEmpty()) return fallback

        return if (firstLine.length > MAX_MESSAGE_LENGTH) {
            firstLine.take(MAX_MESSAGE_LENGTH - 1) + "…"
        } else {
            firstLine
        }
    }

    private fun mappedMessage(text: String): String? = when {
        isMissingFfmpeg(text) -> FFMPEG_MISSING
        isAudioDeviceFailure(text) -> AUDIO_DEVICE_MISSING
        isExpiredFailure(text) -> STREAM_EXPIRED
        isTimeoutFailure(text) -> CONNECTION_TIMEOUT
        isServiceBusy(text) -> SERVICE_UNAVAILABLE
        isNetworkFailure(text) -> NETWORK_INTERRUPTED
        isDecodeFailure(text) -> DECODE_FAILED
        else -> null
    }

    private fun isMissingFfmpeg(text: String): Boolean =
        missingFfmpegPhrases.any(text::contains)

    private fun isAudioDeviceFailure(text: String): Boolean =
        audioDevicePhrases.any(text::contains)

    private fun isDecodeFailure(text: String): Boolean = decodePhrases.any(text::contains)

    private fun isExpiredFailure(text: String): Boolean {
        val status = httpStatus(text)
        if (status == "403" || status == "404" || status == "410") return true
        return expiredPhrases.any(text::contains)
    }

    private fun isTimeoutFailure(text: String): Boolean {
        if (httpStatus(text) == "408") return true
        return timeoutPhrases.any(text::contains)
    }

    private fun isServiceBusy(text: String): Boolean {
        val status = httpStatus(text)
        if (status == "429" || status?.startsWith("5") == true) return true
        return busyPhrases.any(text::contains)
    }

    private fun isNetworkFailure(text: String): Boolean =
        networkPhrases.any(text::contains) || eofRegex.containsMatchIn(text)

    private fun httpStatus(text: String): String? =
        httpStatusRegex.find(text)?.groupValues?.getOrNull(1)

    private fun looksTechnical(text: String): Boolean = technicalRegex.containsMatchIn(text)
}
