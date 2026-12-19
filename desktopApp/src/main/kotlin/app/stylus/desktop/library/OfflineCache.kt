package app.stylus.desktop.library

import app.stylus.shared.core.model.AudioStream
import app.stylus.shared.core.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardCopyOption

/**
 * Stores downloaded tracks as `<songId>.audio` in the per-user cache folder.
 * FFmpeg detects the container from the file contents, so the extension does
 * not need to match the original stream format.
 */
class OfflineCache(
    private val directory: Path = defaultDirectory()
) {
    fun cachedFile(songId: String): Path? =
        fileFor(songId).takeIf(Files::isRegularFile)

    fun isCached(song: Song): Boolean =
        !LocalLibrary.isLocal(song) && cachedFile(song.id) != null

    fun streamFor(song: Song): AudioStream? {
        if (LocalLibrary.isLocal(song)) return null
        val file = cachedFile(song.id) ?: return null
        return AudioStream(
            url = file.toAbsolutePath().toString(),
            durationMs = song.durationSeconds?.times(1_000)
        )
    }

    suspend fun download(songId: String, stream: AudioStream): Path = withContext(Dispatchers.IO) {
        val target = fileFor(songId)
        Files.createDirectories(directory)
        val temporary = Files.createTempFile(directory, "download-", ".part")
        val connection = URI(stream.url).toURL().openConnection() as HttpURLConnection

        try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("User-Agent", "Stylus/1.0")

            val status = connection.responseCode
            if (status !in 200..299) throw IOException("Download failed: HTTP $status")

            connection.inputStream.use { input ->
                Files.newOutputStream(temporary).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                    }
                }
            }

            if (Files.size(temporary) == 0L) throw IOException("Downloaded file is empty")

            runCatching {
                Files.move(
                    temporary,
                    target,
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE
                )
            }.recoverCatching {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING)
            }.getOrThrow()

            target
        } finally {
            Files.deleteIfExists(temporary)
            connection.disconnect()
        }
    }

    private fun fileFor(songId: String): Path =
        directory.resolve("${sanitize(songId)}.audio")

    private fun sanitize(songId: String): String =
        songId.replace(Regex("[^A-Za-z0-9._-]"), "_")

    companion object {
        fun defaultDirectory(): Path {
            val os = System.getProperty("os.name").orEmpty().lowercase()
            val base = when {
                os.contains("windows") -> System.getenv("LOCALAPPDATA")
                    ?.takeIf(String::isNotBlank)
                    ?: System.getProperty("user.home")

                else -> System.getenv("XDG_CACHE_HOME")
                    ?.takeIf(String::isNotBlank)
                    ?: "${System.getProperty("user.home")}/.cache"
            }
            val folder = if (os.contains("windows")) "Stylus" else "stylus"
            return Paths.get(base, folder, "downloads")
        }
    }
}
