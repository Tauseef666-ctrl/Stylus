package app.stylus.desktop.library

import app.stylus.shared.core.model.Song
import kotlinx.serialization.Serializable

@Serializable
data class Playlist(
    val id: String,
    val name: String,
    val songs: List<Song> = emptyList()
)
