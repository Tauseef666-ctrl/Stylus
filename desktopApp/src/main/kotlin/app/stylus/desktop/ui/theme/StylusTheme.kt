package app.stylus.desktop.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Hand-tuned palettes for the desktop app. The key is persisted in the
 * settings file, so adding a theme never breaks existing installs.
 */
enum class StylusTheme(
    val key: String,
    val label: String,
    val accent: Color,
    val background: Color,
    val panel: Color,
    val panelRaised: Color,
    val muted: Color,
    val onSurface: Color,
    val error: Color = Color(0xFFFF8A80)
) {
    Midnight(
        key = "midnight",
        label = "Midnight",
        accent = Color(0xFF8AB4F8),
        background = Color(0xFF0B0D11),
        panel = Color(0xFF151922),
        panelRaised = Color(0xFF1D2330),
        muted = Color(0xFF9AA4B2),
        onSurface = Color(0xFFE8EDF5)
    ),
    Amber(
        key = "amber",
        label = "Amber",
        accent = Color(0xFFE7BE63),
        background = Color(0xFF0B0A08),
        panel = Color(0xFF17140F),
        panelRaised = Color(0xFF221C14),
        muted = Color(0xFFA69A87),
        onSurface = Color(0xFFF4EBDC)
    ),
    Ocean(
        key = "ocean",
        label = "Ocean",
        accent = Color(0xFF5FD3C4),
        background = Color(0xFF061012),
        panel = Color(0xFF0D1B1E),
        panelRaised = Color(0xFF15272B),
        muted = Color(0xFF8FA9AD),
        onSurface = Color(0xFFE3F1F3)
    ),
    Rose(
        key = "rose",
        label = "Rose",
        accent = Color(0xFFF08CA8),
        background = Color(0xFF120A10),
        panel = Color(0xFF1E1219),
        panelRaised = Color(0xFF2A1823),
        muted = Color(0xFFB49AA6),
        onSurface = Color(0xFFF6E8EF)
    ),
    Graphite(
        key = "graphite",
        label = "Graphite",
        accent = Color(0xFFD7DCE3),
        background = Color(0xFF0A0A0B),
        panel = Color(0xFF141416),
        panelRaised = Color(0xFF1E1F22),
        muted = Color(0xFF9A9CA1),
        onSurface = Color(0xFFECEFF3)
    );

    fun colorScheme() = darkColorScheme(
        primary = accent,
        onPrimary = background,
        secondary = accent,
        background = background,
        onBackground = onSurface,
        surface = panel,
        onSurface = onSurface,
        surfaceVariant = panelRaised,
        onSurfaceVariant = muted,
        error = error
    )

    companion object {
        fun fromKey(key: String?): StylusTheme =
            entries.firstOrNull { it.key == key } ?: Midnight
    }
}
