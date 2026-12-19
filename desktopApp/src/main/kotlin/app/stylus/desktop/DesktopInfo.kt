package app.stylus.desktop

import java.util.Properties

object DesktopInfo {
    const val APP_NAME = "Stylus"
    const val REPO_URL = "https://github.com/Tauseef666-ctrl/Stylus"

    val version: String by lazy {
        val stream = DesktopInfo::class.java.getResourceAsStream("/stylus-version.properties")
        stream?.use { input ->
            Properties().apply { load(input) }.getProperty("version")
        }?.takeIf(String::isNotBlank) ?: "dev"
    }
}
