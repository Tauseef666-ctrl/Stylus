package app.stylus.desktop.library

import app.stylus.shared.core.model.Song
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LocalLibraryTest {
    @Test
    fun `scan parses artist and title and ignores non-audio files`() {
        val root = Files.createTempDirectory("stylus-library-test")
        try {
            Files.writeString(root.resolve("Artist - Song.mp3"), "audio")
            Files.writeString(root.resolve("Untitled.flac"), "audio")
            Files.writeString(root.resolve("notes.txt"), "text")
            val nested = Files.createDirectories(root.resolve("Album"))
            Files.writeString(nested.resolve("Artist Two - Track.m4a"), "audio")

            val songs = LocalLibrary.scan(listOf(root.toString()))

            assertEquals(3, songs.size)
            assertEquals("Untitled", songs[0].title)
            assertNull(songs[0].artistsText)

            val artistSong = songs.first { it.title == "Song" }
            assertEquals("Artist", artistSong.artistsText)
            assertTrue(LocalLibrary.isLocal(artistSong))

            val nestedSong = songs.first { it.title == "Track" }
            assertEquals("Artist Two", nestedSong.artistsText)
            assertTrue(LocalLibrary.isLocal(nestedSong))
        } finally {
            root.toFile().deleteRecursively()
        }
    }

    @Test
    fun `stream resolution only works for existing local files`() {
        val root = Files.createTempDirectory("stylus-library-test")
        try {
            val file = root.resolve("Artist - Song.ogg")
            Files.writeString(file, "audio")
            val song = LocalLibrary.songForFile(file)

            val stream = assertNotNull(LocalLibrary.streamFor(song))
            assertEquals(file.toAbsolutePath().normalize().toString(), stream.url)

            Files.delete(file)
            assertNull(LocalLibrary.streamFor(song))

            assertFalse(LocalLibrary.isLocal(Song(id = "youtube-id", title = "Remote")))
            assertNull(LocalLibrary.streamFor(Song(id = "youtube-id", title = "Remote")))
            assertTrue(LocalLibrary.scan(listOf(root.resolve("missing").toString())).isEmpty())
            assertTrue(LocalLibrary.scan(listOf("bad\u0000path")).isEmpty())
        } finally {
            root.toFile().deleteRecursively()
        }
    }
}
