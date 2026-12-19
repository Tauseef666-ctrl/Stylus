package app.stylus.desktop.library

import app.stylus.shared.core.model.AudioStream
import app.stylus.shared.core.model.Song
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import java.io.IOException
import java.net.InetSocketAddress
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OfflineCacheTest {
    @Test
    fun `downloads to cache and resolves a local stream`() = runBlocking {
        val directory = Files.createTempDirectory("stylus-cache-test")
        val payload = ByteArray(128 * 1024) { it.toByte() }
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/audio") { exchange ->
            if (exchange.requestURI.path == "/missing") {
                exchange.sendResponseHeaders(404, -1)
                exchange.close()
                return@createContext
            }
            exchange.sendResponseHeaders(200, payload.size.toLong())
            exchange.responseBody.use { it.write(payload) }
        }
        server.start()

        try {
            val port = server.address.port
            val cache = OfflineCache(directory)
            val song = Song(id = "video123", title = "Track")

            assertFalse(cache.isCached(song))
            assertNull(cache.streamFor(song))

            val file = cache.download(
                song.id,
                AudioStream(url = "http://127.0.0.1:$port/audio")
            )

            assertTrue(Files.isRegularFile(file))
            assertEquals(payload.size.toLong(), Files.size(file))
            assertTrue(cache.isCached(song))

            val stream = assertNotNull(cache.streamFor(song))
            assertEquals(file.toAbsolutePath().toString(), stream.url)

            assertFailsWith<IOException> {
                cache.download("missing", AudioStream(url = "http://127.0.0.1:$port/missing"))
            }
            assertFalse(cache.isCached(Song(id = "missing", title = "Missing")))

            val localSong = Song(id = LocalLibrary.ID_PREFIX + "/tmp/song.mp3", title = "Local")
            assertFalse(cache.isCached(localSong))
            assertNull(cache.streamFor(localSong))
        } finally {
            server.stop(0)
            directory.toFile().deleteRecursively()
        }
    }
}
