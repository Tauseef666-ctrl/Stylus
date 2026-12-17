package app.stylus.shared.radio

/**
 * Platform-neutral track metadata used by the smart radio engine.
 *
 * Both the Android app and the desktop app map their own song models to and
 * from this type, so the recommendation algorithm stays identical everywhere.
 */
data class RadioTrack(
    val id: String,
    val title: String,
    val artists: List<String> = emptyList(),
    val album: String? = null,
    val durationSeconds: Long? = null,
    val durationText: String? = null,
    val thumbnailUrl: String? = null,
    val explicit: Boolean = false
) {
    val primaryArtist: String? get() = artists.firstOrNull()?.trim()?.takeIf(String::isNotEmpty)

    internal val artistKey: String get() = primaryArtist?.normalizeKey().orEmpty()

    internal val fingerprint: String
        get() = listOf(artistKey, title.normalizeKey())
            .filter(String::isNotEmpty)
            .joinToString("|")
}

private val bracketedContent = Regex("\\([^)]*\\)|\\[[^\\]]*]")
private val nonAlphaNumeric = Regex("[^a-z0-9]+")

/**
 * Produces a loose identity key for a title/artist so different uploads of the
 * same song ("Song", "Song (Remix)", "Song - Radio Edit") are treated as one.
 */
internal fun String.normalizeKey(): String = lowercase()
    .replace(bracketedContent, " ")
    .replace(nonAlphaNumeric, " ")
    .trim()
