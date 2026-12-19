package app.stylus.desktop.library

import app.stylus.shared.core.model.AudioStream
import app.stylus.shared.core.model.Song
import java.io.IOException
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.SimpleFileVisitor
import java.nio.file.attribute.BasicFileAttributes

/**
 * Scans user-chosen folders for audio files and maps them to the shared [Song]
 * model. Local tracks are identified by a `local:` id prefix; every other id
 * is treated as a remote YouTube Music track.
 */
object LocalLibrary {
    const val ID_PREFIX = "local:"

    private val audioExtensions = setOf(
        "mp3", "m4a", "aac", "flac", "wav", "ogg", "opus", "webm", "wma"
    )

    fun isLocalId(id: String): Boolean = id.startsWith(ID_PREFIX)

    fun isLocal(song: Song): Boolean = isLocalId(song.id)

    fun scan(folders: List<String>): List<Song> = folders
        .asSequence()
        .mapNotNull { runCatching { Paths.get(it) }.getOrNull() }
        .filter(Files::isDirectory)
        .flatMap { scanFolder(it).asSequence() }
        .distinctBy(Song::id)
        .sortedWith(
            compareBy(
                { it.artistsText.orEmpty().lowercase() },
                { it.title.lowercase() }
            )
        )
        .toList()

    fun songForFile(file: Path): Song {
        val normalized = file.toAbsolutePath().normalize()
        val baseName = normalized.fileName.toString().substringBeforeLast('.')
        val parts = baseName.split(" - ", limit = 2)

        return if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
            Song(
                id = ID_PREFIX + normalized,
                title = parts[1].trim(),
                artistsText = parts[0].trim()
            )
        } else {
            Song(
                id = ID_PREFIX + normalized,
                title = baseName.trim()
            )
        }
    }

    fun streamFor(song: Song): AudioStream? {
        if (!isLocal(song)) return null
        val path = fileFor(song) ?: return null
        if (!Files.isRegularFile(path)) return null
        return AudioStream(
            url = path.toAbsolutePath().toString(),
            durationMs = song.durationSeconds?.times(1_000)
        )
    }

    fun fileFor(song: Song): Path? {
        if (!isLocal(song)) return null
        return runCatching { Paths.get(song.id.removePrefix(ID_PREFIX)) }.getOrNull()
    }

    private fun scanFolder(root: Path): List<Song> {
        val files = mutableListOf<Path>()
        val realRoot = runCatching { root.toRealPath() }.getOrDefault(root)
        try {
            Files.walkFileTree(
                realRoot,
                object : SimpleFileVisitor<Path>() {
                    override fun visitFile(file: Path, attrs: BasicFileAttributes): FileVisitResult {
                        if (attrs.isRegularFile && file.extension().lowercase() in audioExtensions) {
                            files.add(file)
                        }
                        return FileVisitResult.CONTINUE
                    }

                    override fun visitFileFailed(file: Path, exc: IOException): FileVisitResult =
                        FileVisitResult.CONTINUE
                }
            )
        } catch (_: IOException) {
            // Unreadable roots still return whatever was scanned before failing.
        }
        return files.sorted().map(::songForFile)
    }

    private fun Path.extension(): String = fileName.toString().substringAfterLast('.', "")
}
