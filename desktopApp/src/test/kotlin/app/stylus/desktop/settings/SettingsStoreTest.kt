package app.stylus.desktop.settings

import app.stylus.desktop.library.Playlist
import app.stylus.shared.core.model.Song
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SettingsStoreTest {
    @Test
    fun `round trips theme layout and queue`() {
        val directory = Files.createTempDirectory("stylus-settings-test")
        try {
            val store = SettingsStore(directory.resolve("desktop.properties"))
            val settings = DesktopSettings(
                themeKey = "amber",
                autoplay = false,
                sidebarVisible = false,
                volume = 0.42f,
                shuffle = true,
                repeatMode = "one",
                queue = listOf(
                    Song(id = "one", title = "One"),
                    Song(id = "two", title = "Two", artistsText = "Artist")
                ),
                queueIndex = 1,
                libraryFolders = listOf("/music", "C:\\Music"),
                playlists = listOf(
                    Playlist(
                        id = "playlist-1",
                        name = "Favourites",
                        songs = listOf(Song(id = "three", title = "Three"))
                    )
                )
            )

            store.save(settings)

            assertEquals(settings, store.load())
        } finally {
            directory.toFile().deleteRecursively()
        }
    }

    @Test
    fun `missing and corrupt files fall back to defaults`() {
        val directory = Files.createTempDirectory("stylus-settings-test")
        try {
            val missing = SettingsStore(directory.resolve("missing.properties"))
            assertEquals(DesktopSettings(), missing.load())
            assertEquals("spotify", missing.load().themeKey)

            val corrupt = directory.resolve("corrupt.properties")
            Files.writeString(corrupt, "theme=ocean\nqueue=[not json\nqueueIndex=9\n")
            val loaded = SettingsStore(corrupt).load()

            assertEquals("ocean", loaded.themeKey)
            assertTrue(loaded.queue.isEmpty())
            assertEquals(-1, loaded.queueIndex)
        } finally {
            directory.toFile().deleteRecursively()
        }
    }

    @Test
    fun `emptying queue folders and playlists removes stale values`() {
        val directory = Files.createTempDirectory("stylus-settings-test")
        try {
            val store = SettingsStore(directory.resolve("desktop.properties"))
            store.save(
                DesktopSettings(
                    queue = listOf(Song(id = "one", title = "One")),
                    libraryFolders = listOf("/music"),
                    playlists = listOf(Playlist(id = "p", name = "Mix"))
                )
            )
            store.save(DesktopSettings())

            assertEquals(DesktopSettings(), store.load())
        } finally {
            directory.toFile().deleteRecursively()
        }
    }

    @Test
    fun `queue index outside the restored queue is reset`() {
        val directory = Files.createTempDirectory("stylus-settings-test")
        try {
            val store = SettingsStore(directory.resolve("desktop.properties"))
            store.save(
                DesktopSettings(
                    queue = listOf(Song(id = "one", title = "One")),
                    queueIndex = 4
                )
            )

            val loaded = store.load()
            assertEquals(1, loaded.queue.size)
            assertEquals(-1, loaded.queueIndex)
            assertTrue(loaded.autoplay)
        } finally {
            directory.toFile().deleteRecursively()
        }
    }
}
