package app.stylus.shared.network

import app.stylus.providers.innertube.Innertube
import app.stylus.providers.innertube.models.bodies.NextBody
import app.stylus.providers.innertube.models.bodies.PlayerBody
import app.stylus.providers.innertube.models.bodies.SearchBody
import app.stylus.providers.innertube.requests.nextPage
import app.stylus.providers.innertube.requests.player
import app.stylus.providers.innertube.requests.searchPage
import app.stylus.providers.innertube.utils.from
import app.stylus.shared.core.model.AudioStream
import app.stylus.shared.core.model.Song
import app.stylus.shared.core.model.parseDurationText
import kotlinx.coroutines.CancellationException

interface MusicService {
    suspend fun searchSongs(query: String, limit: Int = 30): Result<List<Song>>
    suspend fun resolveAudioStream(videoId: String): Result<AudioStream>

    /** Songs that follow [videoId] in YouTube Music's automix radio. */
    suspend fun relatedSongs(videoId: String, limit: Int = 30): Result<List<Song>>
}

class InnertubeMusicService(
    private val ytDlp: YtDlp = YtDlp()
) : MusicService {
    override suspend fun searchSongs(query: String, limit: Int): Result<List<Song>> = resultOf {
        require(query.isNotBlank()) { "Search query must not be blank" }

        val page = Innertube
            .searchPage(
                body = SearchBody(
                    query = query,
                    params = Innertube.SearchFilter.Song.value
                ),
                fromMusicShelfRendererContent = Innertube.SongItem.Companion::from
            )
            ?.getOrThrow()
            ?: error("The search provider returned no response")

        page.items
            .orEmpty()
            .map { it.toSharedSong() }
            .take(limit)
    }

    override suspend fun relatedSongs(videoId: String, limit: Int): Result<List<Song>> = resultOf {
        require(videoId.isNotBlank()) { "Video id must not be blank" }

        val page = Innertube
            .nextPage(NextBody(videoId = videoId))
            ?.getOrThrow()
            ?: error("The radio provider returned no response")

        page.itemsPage
            ?.items
            .orEmpty()
            .mapNotNull { item -> item.toSharedSong().takeIf { it.id != videoId } }
            .distinctBy(Song::id)
            .take(limit)
    }

    override suspend fun resolveAudioStream(videoId: String): Result<AudioStream> = resultOf {
        require(videoId.isNotBlank()) { "Video id must not be blank" }

        val response = Innertube
            .player(PlayerBody(videoId = videoId))
            ?.getOrNull()
            ?: Innertube.player(
                body = PlayerBody(videoId = videoId),
                checkIsValid = false
            )?.getOrNull()

        val formats = response
            ?.streamingData
            ?.adaptiveFormats
            .orEmpty()

        val directFormat = formats
            .asSequence()
            .filter { it.url != null }
            .filter { it.mimeType.startsWith("audio/") }
            .maxByOrNull { it.bitrate ?: it.averageBitrate ?: 0 }

        val directUrl = directFormat?.url
            ?: response?.streamingData?.highestQualityFormat?.url

        // Direct Innertube URLs are frequently limited to the first megabyte
        // (or rejected outright) unless a PO token is supplied. yt-dlp handles
        // the JavaScript challenge and cookies, so prefer it when installed.
        val resolvedUrl = ytDlp.getAudioUrl(videoId) ?: directUrl
            ?: error(
                "No playable audio URL returned by YouTube. " +
                    "Install yt-dlp (and Deno) or set STYLUS_YTDLP to enable the resolver. " +
                    "If YouTube asks you to confirm you are not a bot, provide a cookies.txt " +
                    "via STYLUS_COOKIES or ~/.config/stylus/cookies.txt."
            )

        AudioStream(
            url = resolvedUrl,
            mimeType = directFormat?.mimeType,
            bitrate = directFormat?.bitrate ?: directFormat?.averageBitrate,
            contentLength = directFormat?.contentLength,
            durationMs = directFormat?.approxDurationMs
        )
    }

    private fun Innertube.SongItem.toSharedSong() = Song(
        id = key,
        title = info?.name.orEmpty(),
        artistsText = authors
            ?.mapNotNull { it.name }
            ?.joinToString(", ")
            ?.takeIf(String::isNotBlank),
        albumTitle = album?.name,
        durationText = durationText,
        durationSeconds = parseDurationText(durationText),
        thumbnailUrl = thumbnail?.url,
        explicit = explicit
    )
}

@Suppress("TooGenericExceptionCaught")
private inline fun <T> resultOf(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (exception: CancellationException) {
    throw exception
} catch (exception: Exception) {
    Result.failure(exception)
}
