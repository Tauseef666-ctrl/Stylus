@file:Suppress("TooManyFunctions")

package app.stylus.desktop

import app.stylus.desktop.library.LocalLibrary
import app.stylus.desktop.library.OfflineCache
import app.stylus.desktop.mpris.MprisControls
import app.stylus.desktop.mpris.MprisService
import app.stylus.desktop.radio.DesktopRadio
import app.stylus.shared.network.InnertubeMusicService
import app.stylus.shared.network.LyricsService
import app.stylus.shared.network.YtDlp
import app.stylus.shared.player.FfmpegPlayerEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import java.nio.file.Files
import kotlin.system.exitProcess

internal fun handleVersion(args: Array<String>): Boolean {
    if ("--version" !in args) return false
    println(DesktopInfo.version)
    return true
}

internal fun handleSearch(args: Array<String>): Boolean {
    val query = argValue(args, "--search") ?: return false

    runCli {
        val songs = InnertubeMusicService().searchSongs(query).getOrThrow()
        println("SEARCH_OK ${songs.size}")
        songs.take(10).forEach {
            println("${it.id}\t${it.title}\t${it.artistsText.orEmpty()}\t${it.durationText.orEmpty()}")
        }
    }
    return true
}

internal fun handleRadio(args: Array<String>): Boolean {
    val query = argValue(args, "--radio") ?: return false

    runCli {
        val service = InnertubeMusicService()
        val seed = service.searchSongs(query).getOrThrow().firstOrNull()
            ?: error("No song found for $query")
        val radio = DesktopRadio(service)
        val picks = radio.start(seed, count = 8)

        println("RADIO_OK seed=${seed.id} picks=${picks.size}")
        picks.forEach {
            println("${it.id}\t${it.title}\t${it.artistsText.orEmpty()}\t${it.durationText.orEmpty()}")
        }
    }
    return true
}

internal fun handleRelated(args: Array<String>): Boolean {
    val videoId = argValue(args, "--related") ?: return false

    runCli {
        val songs = InnertubeMusicService().relatedSongs(videoId).getOrThrow()
        println("RELATED_OK ${songs.size}")
        songs.take(10).forEach {
            println("${it.id}\t${it.title}\t${it.artistsText.orEmpty()}\t${it.durationText.orEmpty()}")
        }
    }
    return true
}

internal fun handleLyrics(args: Array<String>): Boolean {
    val query = argValue(args, "--lyrics") ?: return false

    runCli {
        val service = InnertubeMusicService()
        val song = service.searchSongs(query).getOrThrow().firstOrNull()
            ?: error("No song found for $query")
        val lyrics = LyricsService().load(song).getOrThrow()

        println("LYRICS_OK synced=${lyrics?.isSynced == true} lines=${lyrics?.lines?.size ?: 0}")
        lyrics?.lines?.take(5)?.forEach {
            println("${it.timestampMs}\t${it.text}")
        }
    }
    return true
}

internal fun handleResolve(args: Array<String>): Boolean {
    val videoId = argValue(args, "--resolve") ?: return false

    runCli {
        val stream = InnertubeMusicService().resolveAudioStream(videoId).getOrThrow()
        println("RESOLVE_OK ${stream.mimeType.orEmpty()} ${stream.bitrate ?: 0} ${stream.url.length}")
        if (args.contains("--print-url")) println(stream.url)
    }
    return true
}

internal fun handleLibraryScan(args: Array<String>): Boolean {
    val folder = argValue(args, "--library-scan") ?: return false

    runCli {
        val songs = LocalLibrary.scan(listOf(folder))
        println("LIBRARY_OK ${songs.size}")
        songs.take(10).forEach {
            println("${it.id}\t${it.title}\t${it.artistsText.orEmpty()}")
        }

        if (args.contains("--play") && songs.isNotEmpty()) {
            val song = songs.first()
            val stream = LocalLibrary.streamFor(song) ?: error("Local stream missing for ${song.title}")
            val player = FfmpegPlayerEngine()
            try {
                player.play(stream, song)
                delay(1_500)
                val state = player.state.value
                println("LIBRARY_PLAY ${state.status} ${state.positionMs}ms ${state.error.orEmpty()}")
            } finally {
                player.release()
            }
        }
    }
    return true
}

internal fun handleDownload(args: Array<String>): Boolean {
    val query = argValue(args, "--download") ?: return false

    runCli {
        val service = InnertubeMusicService()
        val song = service.searchSongs(query).getOrThrow().firstOrNull()
            ?: error("No song found for $query")
        val stream = service.resolveAudioStream(song.id).getOrThrow()
        val cache = OfflineCache()
        val file = cache.download(song.id, stream)
        println("CACHE_OK ${song.id} ${file.toAbsolutePath()} ${Files.size(file)}")

        val playbackStream = cache.streamFor(song) ?: error("Cached stream missing")
        val player = FfmpegPlayerEngine()
        try {
            player.play(playbackStream, song)
            delay(2_500)
            val state = player.state.value
            println("CACHE_PLAY ${state.status} ${state.positionMs}ms ${state.error.orEmpty()}")
        } finally {
            player.release()
        }
    }
    return true
}

internal fun handleTools(args: Array<String>): Boolean {
    if (!args.contains("--tools")) return false

    val ytDlp = YtDlp()
    val player = FfmpegPlayerEngine()
    println("TOOLS ${ytDlp.diagnostics} ${player.diagnostics}")
    player.release()
    return true
}

internal fun handleMprisSmoke(args: Array<String>): Boolean {
    if (!args.contains("--mpris-smoke")) return false

    val holdMs = argValue(args, "--mpris-hold")?.toLongOrNull() ?: 0

    runCli {
        val player = FfmpegPlayerEngine()
        val mpris = MprisService(player)
        val ready = mpris.start().await()
        println(if (ready) "MPRIS_OK ${MprisService.BUS_NAME}" else "MPRIS_UNAVAILABLE")
        if (ready && holdMs > 0) delay(holdMs)
        mpris.close()
        player.release()
        if (!ready) exitProcess(1)
    }
    return true
}

internal fun handleYtDlp(args: Array<String>): Boolean {
    val videoId = argValue(args, "--ytdlp") ?: return false

    runCli {
        val ytDlp = YtDlp()
        println("YTDLP ${ytDlp.diagnostics}")
        val url = ytDlp.getAudioUrl(videoId)
        println(if (url != null) "YTDLP_OK ${url.take(80)}" else "YTDLP_NULL")
    }
    return true
}

internal fun handleMprisPlay(args: Array<String>): Boolean {
    val query = argValue(args, "--mpris-play") ?: return false
    val holdMs = argValue(args, "--mpris-hold")?.toLongOrNull() ?: 20_000

    runCli {
        val service = InnertubeMusicService()
        val song = service.searchSongs(query).getOrThrow().firstOrNull()
            ?: error("No song found for $query")
        val stream = service.resolveAudioStream(song.id).getOrThrow()
        val player = FfmpegPlayerEngine()
        val mpris = MprisService(player)

        mpris.controls = MprisControls(
            play = player::resume,
            pause = player::pause,
            toggle = {
                if (player.state.value.isPlaying) player.pause() else player.resume()
            },
            stop = player::stop,
            seek = player::seekTo
        )

        val ready = mpris.start().await()
        println(if (ready) "MPRIS_OK ${MprisService.BUS_NAME}" else "MPRIS_UNAVAILABLE")
        println("MPRIS_TRACK ${song.title}")

        try {
            player.play(stream, song)
            delay(holdMs)
            println("MPRIS_STATE ${player.state.value.status} ${player.state.value.positionMs}")
        } finally {
            mpris.close()
            player.release()
        }
    }
    return true
}

internal fun handlePlay(args: Array<String>): Boolean {
    val query = argValue(args, "--play") ?: return false

    runCli {
        val service = InnertubeMusicService()
        val song = service.searchSongs(query).getOrThrow().firstOrNull()
            ?: error("No song found for $query")

        val stream = service.resolveAudioStream(song.id).getOrThrow()
        val player = FfmpegPlayerEngine()
        println("PLAY_STREAM ${stream.url.take(60)}")

        try {
            player.play(stream, song)

            var lastPosition = -1L
            repeat(24) {
                delay(500)
                val state = player.state.value
                lastPosition = state.positionMs
                println("PLAY_STATUS ${state.status} ${state.positionMs}ms ${state.error.orEmpty()}")
            }

            println("PLAY_OK advanced=${lastPosition > 0}")
        } finally {
            player.release()
        }
    }
    return true
}

private fun argValue(args: Array<String>, prefix: String): String? =
    args.firstOrNull { it.startsWith("$prefix=") }
        ?.removePrefix("$prefix=")
        ?.takeIf(String::isNotBlank)

@Suppress("TooGenericExceptionCaught")
private fun runCli(block: suspend () -> Unit) {
    try {
        runBlocking { block() }
    } catch (exception: Throwable) {
        System.err.println("CLI_ERROR ${exception.message}")
        exitProcess(1)
    }
}
