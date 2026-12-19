package app.stylus.core.ui

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ThemePaletteTest {
    private fun palette(source: ColorSource, isDark: Boolean, accent: Color? = null) =
        colorPaletteOf(
            source = source,
            darkness = Darkness.Normal,
            isDark = isDark,
            materialAccentColor = accent,
            sampleBitmap = null
        )

    @Test
    fun `auto follows the phone light and dark mode`() {
        assertTrue(resolveIsDark(ColorSource.Auto, ColorMode.Light, systemDark = true))
        assertFalse(resolveIsDark(ColorSource.Auto, ColorMode.Dark, systemDark = false))
        assertTrue(resolveIsDark(ColorSource.Default, ColorMode.Dark, systemDark = false))
        assertFalse(resolveIsDark(ColorSource.Default, ColorMode.Light, systemDark = true))
        assertTrue(resolveIsDark(ColorSource.Default, ColorMode.System, systemDark = true))
    }

    @Test
    fun `auto uses the phone accent on pure black`() {
        val phoneRed = Color(0xFFE53935)
        val dark = palette(ColorSource.Auto, isDark = true, accent = phoneRed)
        assertEquals(Color.Black, dark.background0)
        assertEquals(phoneRed, dark.accent)
        assertEquals(Color.Black, dark.onAccent)
        assertTrue(dark.isDark)

        val light = palette(ColorSource.Auto, isDark = false, accent = phoneRed)
        assertEquals(Color(0xFFFFFFFF), light.background0)
        assertEquals(phoneRed, light.accent)
        assertFalse(light.isDark)

        val navy = palette(ColorSource.Auto, isDark = true, accent = Color(0xFF0A1A4A))
        assertEquals(Color(0xFFFFFFFF), navy.onAccent)
    }

    @Test
    fun `auto falls back to crimson when phone accent is unavailable`() {
        val fallback = palette(ColorSource.Auto, isDark = true)
        assertEquals(Color(0xFFFF3B30), fallback.accent)
        assertEquals(Color.Black, fallback.background0)
    }

    @Test
    fun `crimson is red on black and new preset sources exist`() {
        val crimson = palette(ColorSource.Crimson, isDark = true)
        assertEquals(Color(0xFFFF3B30), crimson.accent)
        assertEquals(Color.Black, crimson.background0)

        val expected = listOf("Crimson", "Violet", "Sunset", "Lime")
        assertEquals(expected, ColorSource.entries.takeLast(expected.size).map(ColorSource::name))
    }
}
