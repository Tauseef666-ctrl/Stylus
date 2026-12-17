package app.stylus.android.utils

import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import app.stylus.android.service.LOCAL_KEY_PREFIX
import app.stylus.core.ui.utils.SongBundleAccessor
import app.stylus.core.ui.utils.songBundle
import app.stylus.providers.innertube.Innertube
import app.stylus.providers.innertube.models.bodies.NextBody
import app.stylus.providers.innertube.models.bodies.SearchBody
import app.stylus.providers.innertube.requests.nextPage
import app.stylus.providers.innertube.requests.searchPage
import app.stylus.providers.innertube.utils.from
import app.stylus.shared.radio.RadioSession
import app.stylus.shared.radio.RadioSource
import app.stylus.shared.radio.RadioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Android binding for the shared smart radio engine.
 *
 * Each seed is resolved through YouTube Music's automix endpoint and the
 * resulting candidates are blended by [RadioSession] so queue endings keep
 * playing a varied, personalised mix.
 */
class SmartRadioSession : RadioSource {
    private val session = RadioSession(source = this)
    private val mediaItemCache = LinkedHashMap<String, MediaItem>()

    override suspend fun related(seed: RadioTrack): List<RadioTrack> = withContext(Dispatchers.IO) {
        val videoId = if (seed.id.startsWith(LOCAL_KEY_PREFIX)) {
            findVideoId(seed) ?: return@withContext emptyList()
        } else {
            seed.id
        }

        val items = Innertube.nextPage(NextBody(videoId = videoId))
            ?.getOrNull()
            ?.itemsPage
            ?.items
            .orEmpty()

        items.mapNotNull { item ->
            val track = item.toRadioTrack() ?: return@mapNotNull null
            runCatching { item.asMediaItem }.getOrNull()?.let { cacheMediaItem(track.id, it) }
            track
        }
    }

    private suspend fun findVideoId(seed: RadioTrack): String? {
        val query = listOfNotNull(seed.title, seed.primaryArtist)
            .filter(String::isNotBlank)
            .joinToString(" ")
        if (query.isBlank()) return null

        return Innertube.searchPage(
            body = SearchBody(query = query, params = Innertube.SearchFilter.Song.value),
            fromMusicShelfRendererContent = Innertube.SongItem.Companion::from
        )
            ?.getOrNull()
            ?.items
            ?.firstOrNull()
            ?.info
            ?.endpoint
            ?.videoId
    }

    fun onTrackStarted(mediaItem: MediaItem) {
        mediaItem.toRadioTrack()?.let(session::onTrackStarted)
    }

    suspend fun next(
        current: MediaItem,
        recent: List<MediaItem>,
        count: Int = 5
    ): List<MediaItem> {
        val seed = current.toRadioTrack() ?: return emptyList()
        recent.forEach { item -> item.toRadioTrack()?.let(session::onTrackStarted) }
        session.onTrackStarted(seed)

        return buildList {
            repeat(count) {
                val track = session.next(seed) ?: return@repeat
                add(mediaItemCache[track.id] ?: track.toMediaItem())
            }
        }
    }

    fun reset() {
        session.reset()
        mediaItemCache.clear()
    }

    private fun cacheMediaItem(id: String, item: MediaItem) {
        if (mediaItemCache.size > 200) mediaItemCache.clear()
        mediaItemCache[id] = item
    }
}

private fun Innertube.SongItem.toRadioTrack(): RadioTrack? {
    val info = info ?: return null
    val id = info.endpoint?.videoId ?: return null
    return RadioTrack(
        id = id,
        title = info.name.orEmpty(),
        artists = authors?.mapNotNull { it.name } ?: emptyList(),
        album = album?.name,
        durationSeconds = parseDurationSeconds(durationText),
        durationText = durationText,
        thumbnailUrl = thumbnail?.url,
        explicit = explicit
    )
}

private fun MediaItem.toRadioTrack(): RadioTrack? {
    if (mediaId.isBlank()) return null
    val extras = mediaMetadata.extras?.songBundle
    val artists = extras?.artistNames?.takeIf { it.isNotEmpty() }
        ?: listOfNotNull(mediaMetadata.artist?.toString())

    return RadioTrack(
        id = mediaId,
        title = mediaMetadata.title?.toString().orEmpty(),
        artists = artists,
        album = mediaMetadata.albumTitle?.toString(),
        durationSeconds = parseDurationSeconds(extras?.durationText)
            ?: mediaMetadata.durationMs?.takeIf { it > 0 }?.div(1000),
        durationText = extras?.durationText,
        thumbnailUrl = mediaMetadata.artworkUri?.toString(),
        explicit = extras?.explicit == true
    )
}

private fun RadioTrack.toMediaItem(): MediaItem = MediaItem.Builder()
    .setMediaId(id)
    .setUri(id)
    .setCustomCacheKey(id)
    .setMediaMetadata(
        MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artists.joinToString(", ").takeIf(String::isNotBlank))
            .setAlbumTitle(album)
            .setArtworkUri(thumbnailUrl?.toUri())
            .setExtras(
                SongBundleAccessor.bundle {
                    durationText = this@toMediaItem.durationText
                    artistNames = this@toMediaItem.artists.takeIf { it.isNotEmpty() }
                    explicit = this@toMediaItem.explicit
                }
            )
            .build()
    )
    .build()

private fun parseDurationSeconds(text: String?): Long? {
    val parts = text
        ?.trim()
        ?.takeIf(String::isNotEmpty)
        ?.split(':')
        ?: return null
    if (parts.size !in 2..3) return null

    val values = parts.map { it.toLongOrNull()?.takeIf { value -> value >= 0 } ?: return null }
    return when (values.size) {
        2 -> values[0] * 60 + values[1]
        else -> values[0] * 3600 + values[1] * 60 + values[2]
    }
}
