package app.stylus.desktop.ui.theme

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class StylusThemeTest {
    @Test
    fun `spotify is the default fallback with its signature green`() {
        val theme = StylusTheme.fromKey("missing")
        assertEquals(StylusTheme.Spotify, theme)
        assertEquals("spotify", theme.key)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF1DB954), theme.accent)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF000000), theme.background)
    }

    @Test
    fun `all themes have unique keys and labels`() {
        val keys = StylusTheme.entries.map(StylusTheme::key)
        val labels = StylusTheme.entries.map(StylusTheme::label)
        assertEquals(keys.size, keys.distinct().size)
        assertEquals(labels.size, labels.distinct().size)
        assertEquals("spotify", StylusTheme.entries.first().key)
        assertNotEquals(StylusTheme.Spotify.accent, StylusTheme.Midnight.accent)
    }

    @Test
    fun `crimson is red on pure black and new presets resolve by key`() {
        assertEquals(androidx.compose.ui.graphics.Color(0xFFFF3B30), StylusTheme.Crimson.accent)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF000000), StylusTheme.Crimson.background)
        listOf("crimson", "violet", "sunset", "lime").forEach { key ->
            assertEquals(key, StylusTheme.fromKey(key).key)
        }
        val accents = StylusTheme.entries.map(StylusTheme::accent)
        assertEquals(accents.size, accents.distinct().size)
    }
}
