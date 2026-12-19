package app.stylus.desktop.radio

import app.stylus.shared.core.model.AudioStream
import app.stylus.shared.core.model.Song
import app.stylus.shared.network.MusicService
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopRadioTest {
    private class FakeMusicService(
        private val searchResults: List<Song> = emptyList(),
        private val relatedResults: List<Song> = emptyList()
    ) : MusicService {
        val searchQueries = mutableListOf<String>()
        val relatedIds = mutableListOf<String>()

        override suspend fun searchSongs(query: String, limit: Int): Result<List<Song>> {
            searchQueries += query
            return Result.success(searchResults)
        }

        override suspend fun resolveAudioStream(videoId: String): Result<AudioStream> =
            Result.failure(UnsupportedOperationException("Not used in radio tests"))

        override suspend fun relatedSongs(videoId: String, limit: Int): Result<List<Song>> {
            relatedIds += videoId
            return Result.success(relatedResults)
        }
    }

    private fun tracks(prefix: String, count: Int = 20) =
        (1..count).map { index ->
            Song(
                id = "$prefix-$index",
                title = "Track $index",
                artistsText = "Artist $index",
                durationSeconds = 200
            )
        }

    @Test
    fun `remote seed uses automix related songs`() = runBlocking {
        val related = tracks("rel")
        val music = FakeMusicService(relatedResults = related)
        val radio = DesktopRadio(music)

        val picks = radio.start(Song(id = "seed", title = "Seed"), count = 5)

        assertEquals(listOf("seed"), music.relatedIds)
        assertTrue(music.searchQueries.isEmpty())
        assertEquals(5, picks.size)
        assertFalse(picks.any { it.id == "seed" })
        assertTrue(picks.all { pick -> related.any { it.id == pick.id } })
    }

    @Test
    fun `local seed searches YouTube Music instead of automix`() = runBlocking {
        val search = tracks("found")
        val music = FakeMusicService(searchResults = search)
        val radio = DesktopRadio(music)

        val picks = radio.start(
            Song(id = "local:/tmp/Artist - Song.mp3", title = "Song", artistsText = "Artist"),
            count = 4
        )

        assertEquals(listOf("Song Artist"), music.searchQueries)
        assertTrue(music.relatedIds.isEmpty())
        assertEquals(4, picks.size)
        assertTrue(picks.all { pick -> search.any { it.id == pick.id } })
    }
}
