package app.stylus.desktop.settings

import app.stylus.desktop.library.Playlist
import app.stylus.shared.core.model.Song
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardCopyOption
import java.util.Properties

data class DesktopSettings(
    val themeKey: String = "spotify",
    val autoplay: Boolean = true,
    val sidebarVisible: Boolean = true,
    val volume: Float = 1f,
    val shuffle: Boolean = false,
    val repeatMode: String = "off",
    val queue: List<Song> = emptyList(),
    val queueIndex: Int = -1,
    val libraryFolders: List<String> = emptyList(),
    val playlists: List<Playlist> = emptyList()
)

/**
 * Tiny properties-backed store. Theme and layout choices survive restarts,
 * and the queue is restored as metadata only (streams are resolved again on
 * play, since YouTube URLs expire).
 */
class SettingsStore(
    private val path: Path = defaultSettingsPath()
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val queueSerializer = ListSerializer(Song.serializer())
    private val folderSerializer = ListSerializer(String.serializer())
    private val playlistSerializer = ListSerializer(Playlist.serializer())

    fun load(): DesktopSettings {
        if (!Files.isRegularFile(path)) return DesktopSettings()

        return runCatching {
            val properties = Properties().apply {
                Files.newInputStream(path).use { input -> load(input) }
            }

            val queue = decodeList(properties, "queue", queueSerializer)
            val savedIndex = properties.getProperty("queueIndex")?.toIntOrNull() ?: -1
            val folders = decodeList(properties, "libraryFolders", folderSerializer)
            val playlists = decodeList(properties, "playlists", playlistSerializer)

            DesktopSettings(
                themeKey = properties.getProperty("theme") ?: "spotify",
                autoplay = properties.getProperty("autoplay")?.toBooleanStrictOrNull() ?: true,
                sidebarVisible = properties.getProperty("sidebar")?.toBooleanStrictOrNull() ?: true,
                volume = properties.getProperty("volume")?.toFloatOrNull()?.coerceIn(0f, 1f) ?: 1f,
                shuffle = properties.getProperty("shuffle")?.toBooleanStrictOrNull() ?: false,
                repeatMode = properties.getProperty("repeatMode") ?: "off",
                queue = queue,
                queueIndex = savedIndex.takeIf { it in queue.indices } ?: -1,
                libraryFolders = folders,
                playlists = playlists
            )
        }.getOrDefault(DesktopSettings())
    }

    private fun <T> decodeList(
        properties: Properties,
        key: String,
        serializer: KSerializer<List<T>>
    ): List<T> {
        val encoded = properties.getProperty(key)?.takeIf(String::isNotBlank) ?: return emptyList()
        return runCatching { json.decodeFromString(serializer, encoded) }.getOrDefault(emptyList())
    }

    fun save(settings: DesktopSettings) {
        runCatching {
            path.parent?.let(Files::createDirectories)
            val properties = Properties().apply {
                setProperty("theme", settings.themeKey)
                setProperty("autoplay", settings.autoplay.toString())
                setProperty("sidebar", settings.sidebarVisible.toString())
                setProperty("volume", settings.volume.coerceIn(0f, 1f).toString())
                setProperty("shuffle", settings.shuffle.toString())
                setProperty("repeatMode", settings.repeatMode)
                setProperty("queueIndex", settings.queueIndex.toString())
                setProperty("queue", json.encodeToString(queueSerializer, settings.queue))
                setProperty("libraryFolders", json.encodeToString(folderSerializer, settings.libraryFolders))
                setProperty("playlists", json.encodeToString(playlistSerializer, settings.playlists))
            }

            val temporary = path.resolveSibling("${path.fileName}.tmp")
            Files.newOutputStream(temporary).use { output ->
                properties.store(output, "Stylus desktop settings")
            }
            runCatching {
                Files.move(
                    temporary,
                    path,
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE
                )
            }.recoverCatching {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING)
            }
        }
    }

    companion object {
        fun defaultSettingsPath(): Path {
            val os = System.getProperty("os.name").orEmpty().lowercase()
            val base = if (os.contains("windows")) {
                System.getenv("APPDATA")?.takeIf(String::isNotBlank)
                    ?: System.getProperty("user.home")
            } else {
                System.getenv("XDG_CONFIG_HOME")?.takeIf(String::isNotBlank)
                    ?: "${System.getProperty("user.home")}/.config"
            }
            val folder = if (os.contains("windows")) "Stylus" else "stylus"
            return Paths.get(base, folder, "desktop.properties")
        }
    }
}
