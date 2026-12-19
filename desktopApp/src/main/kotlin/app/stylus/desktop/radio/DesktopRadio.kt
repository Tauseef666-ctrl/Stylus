package app.stylus.desktop.radio

import app.stylus.desktop.library.LocalLibrary
import app.stylus.shared.core.model.Song
import app.stylus.shared.network.MusicService
import app.stylus.shared.radio.RadioSession
import app.stylus.shared.radio.RadioSource
import app.stylus.shared.radio.RadioTrack

/**
 * Desktop adapter around the shared smart radio engine.
 *
 * YouTube Music's automix supplies the candidate pool; [RadioSession] blends
 * candidates from the current and recent seeds so the queue never dead-ends.
 */
class DesktopRadio(
    music: MusicService
) {
    private val session = RadioSession(
        source = RadioSource { seed ->
            val candidates = if (LocalLibrary.isLocalId(seed.id)) {
                // Local files have no YouTube video id, so seed the pool from
                // a YouTube Music search for the track instead of automix.
                music.searchSongs("${seed.title} ${seed.artists.joinToString(" ")}".trim())
                    .getOrDefault(emptyList())
            } else {
                music.relatedSongs(seed.id).getOrDefault(emptyList())
            }
            candidates
                .filterNot { it.id == seed.id }
                .map(Song::toRadioTrack)
        }
    )

    suspend fun start(seed: Song, count: Int = 15): List<Song> =
        session.start(seed.toRadioTrack(), count).map(RadioTrack::toSong)

    suspend fun upcoming(count: Int, current: Song?): List<Song> =
        session.upcoming(count, current?.toRadioTrack()).map(RadioTrack::toSong)

    suspend fun next(current: Song?): Song? =
        session.next(current?.toRadioTrack())?.toSong()

    fun onTrackStarted(song: Song) = session.onTrackStarted(song.toRadioTrack())

    fun markPlayed(song: Song) = session.markPlayed(song.toRadioTrack())

    fun peek(count: Int): List<Song> = session.peek(count).map(RadioTrack::toSong)

    fun reset() = session.reset()
}

fun Song.toRadioTrack() = RadioTrack(
    id = id,
    title = title,
    artists = artistNames,
    album = albumTitle,
    durationSeconds = durationSeconds,
    durationText = durationText,
    thumbnailUrl = thumbnailUrl,
    explicit = explicit
)

fun RadioTrack.toSong() = Song(
    id = id,
    title = title,
    artistsText = artists.joinToString(", ").takeIf(String::isNotBlank),
    albumTitle = album,
    durationSeconds = durationSeconds,
    durationText = durationText,
    thumbnailUrl = thumbnailUrl,
    explicit = explicit
)
