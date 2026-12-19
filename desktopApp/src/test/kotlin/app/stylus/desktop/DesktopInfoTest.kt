package app.stylus.desktop

import kotlin.test.Test
import kotlin.test.assertEquals

class DesktopInfoTest {
    @Test
    fun `version resource matches the Gradle project version`() {
        val expected = System.getProperty("stylus.version")
        assertEquals(expected, DesktopInfo.version)
        assertEquals("Stylus", DesktopInfo.APP_NAME)
    }
}
