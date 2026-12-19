package app.stylus.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.stylus.desktop.library.LocalLibrary
import app.stylus.desktop.library.Playlist
import app.stylus.desktop.ui.theme.StylusTheme
import app.stylus.shared.core.model.Song
import kotlinx.collections.immutable.ImmutableList

@Composable
internal fun SongList(
    theme: StylusTheme,
    songs: ImmutableList<Song>,
    currentSongId: String?,
    resolvingId: String?,
    playlists: ImmutableList<Playlist>,
    isCached: (Song) -> Boolean,
    isDownloading: (Song) -> Boolean,
    onPlay: (Song) -> Unit,
    onAdd: (Song) -> Unit,
    onRadio: (Song) -> Unit,
    onDownload: (Song) -> Unit,
    onAddToPlaylist: (String, Song) -> Unit,
    onRemoveFromPlaylist: ((Song) -> Unit)? = null
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 28.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(songs, key = Song::id) { song ->
            SongRow(
                theme = theme,
                song = song,
                isCurrent = song.id == currentSongId,
                isResolving = song.id == resolvingId,
                playlists = playlists,
                isCached = isCached(song),
                isDownloading = isDownloading(song),
                onPlay = onPlay,
                onAdd = onAdd,
                onRadio = onRadio,
                onDownload = onDownload,
                onAddToPlaylist = onAddToPlaylist,
                onRemoveFromPlaylist = onRemoveFromPlaylist
            )
        }
    }
}

@Composable
private fun SongRow(
    theme: StylusTheme,
    song: Song,
    isCurrent: Boolean,
    isResolving: Boolean,
    playlists: ImmutableList<Playlist>,
    isCached: Boolean,
    isDownloading: Boolean,
    onPlay: (Song) -> Unit,
    onAdd: (Song) -> Unit,
    onRadio: (Song) -> Unit,
    onDownload: (Song) -> Unit,
    onAddToPlaylist: (String, Song) -> Unit,
    onRemoveFromPlaylist: ((Song) -> Unit)?
) {
    var playlistMenuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isCurrent) theme.panelRaised else theme.panel)
            .clickable { onPlay(song) }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Artwork(
            song = song,
            theme = theme,
            modifier = Modifier.size(50.dp),
            cornerRadius = 9.dp
        )

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isCurrent) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "Playing",
                        tint = theme.accent,
                        modifier = Modifier
                            .size(16.dp)
                            .padding(end = 4.dp)
                    )
                }
                Text(
                    text = song.title,
                    color = if (isCurrent) theme.accent else theme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(2.dp))

            Text(
                text = listOfNotNull(song.artistsText, song.albumTitle)
                    .distinct()
                    .joinToString("  •  ")
                    .ifBlank { "Unknown artist" },
                color = theme.muted,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (song.explicit) {
            Text(
                text = "E",
                color = theme.muted,
                fontSize = 10.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(theme.panelRaised)
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            )
            Spacer(Modifier.width(10.dp))
        }

        Text(
            text = song.durationText ?: "--:--",
            color = theme.muted,
            fontSize = 12.sp
        )

        onRemoveFromPlaylist?.let { remove ->
            IconButton(
                onClick = { remove(song) },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Remove ${song.title} from playlist",
                    tint = theme.muted
                )
            }
        }

        Box {
            IconButton(
                onClick = { playlistMenuExpanded = true },
                enabled = playlists.isNotEmpty(),
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                    contentDescription = "Add ${song.title} to playlist",
                    tint = theme.muted
                )
            }
            DropdownMenu(
                expanded = playlistMenuExpanded,
                onDismissRequest = { playlistMenuExpanded = false }
            ) {
                playlists.forEach { playlist ->
                    DropdownMenuItem(
                        text = { Text(playlist.name) },
                        onClick = {
                            onAddToPlaylist(playlist.id, song)
                            playlistMenuExpanded = false
                        }
                    )
                }
            }
        }

        IconButton(
            onClick = { onRadio(song) },
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Radio,
                contentDescription = "Start radio from ${song.title}",
                tint = theme.muted
            )
        }

        IconButton(
            onClick = { onAdd(song) },
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Add ${song.title} to queue",
                tint = theme.muted
            )
        }

        if (!LocalLibrary.isLocal(song)) {
            when {
                isDownloading -> Box(
                    modifier = Modifier.size(36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = theme.accent
                    )
                }

                isCached -> Box(
                    modifier = Modifier.size(36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DownloadDone,
                        contentDescription = "Saved offline",
                        tint = theme.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }

                else -> IconButton(
                    onClick = { onDownload(song) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = "Download ${song.title}",
                        tint = theme.muted
                    )
                }
            }
        }

        if (isResolving) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = theme.accent
            )
        } else {
            IconButton(onClick = { onPlay(song) }) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play ${song.title}",
                    tint = if (isCurrent) theme.accent else theme.onSurface
                )
            }
        }
    }
}
