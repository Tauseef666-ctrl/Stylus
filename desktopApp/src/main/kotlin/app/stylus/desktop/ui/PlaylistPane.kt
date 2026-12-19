package app.stylus.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import app.stylus.desktop.library.Playlist
import app.stylus.desktop.ui.theme.StylusTheme
import app.stylus.shared.core.model.Song
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

@Composable
internal fun PlaylistsPane(
    theme: StylusTheme,
    playlists: ImmutableList<Playlist>,
    selectedPlaylistId: String?,
    currentSongId: String?,
    resolvingId: String?,
    isCached: (Song) -> Boolean,
    isDownloading: (Song) -> Boolean,
    onSelectPlaylist: (String) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onRadio: (Song) -> Unit,
    onDownload: (Song) -> Unit,
    onAddToPlaylist: (String, Song) -> Unit,
    onRemoveFromPlaylist: (String, Song) -> Unit
) {
    var newPlaylistName by remember { mutableStateOf("") }
    val selected = playlists.firstOrNull { it.id == selectedPlaylistId } ?: playlists.firstOrNull()

    Row(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .width(240.dp)
                .fillMaxSize()
                .background(theme.panel.copy(alpha = 0.5f))
                .padding(16.dp)
        ) {
            Text(
                text = "Playlists",
                color = theme.onSurface,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
            )

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = newPlaylistName,
                onValueChange = { newPlaylistName = it },
                singleLine = true,
                label = { Text("New playlist") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = {
                    onCreatePlaylist(newPlaylistName)
                    newPlaylistName = ""
                },
                enabled = newPlaylistName.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Create")
            }

            Spacer(Modifier.height(14.dp))

            if (playlists.isEmpty()) {
                Text(
                    text = "Create a playlist, then add songs from Search or Library.",
                    color = theme.muted,
                    fontSize = 12.sp
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(playlists, key = Playlist::id) { playlist ->
                        val active = playlist.id == selected?.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) theme.panelRaised else theme.panel)
                                .clickable { onSelectPlaylist(playlist.id) }
                                .padding(start = 10.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = playlist.name,
                                    color = if (active) theme.accent else theme.onSurface,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${playlist.songs.size} song(s)",
                                    color = theme.muted,
                                    fontSize = 11.sp
                                )
                            }
                            IconButton(
                                onClick = { onDeletePlaylist(playlist.id) },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Delete playlist ${playlist.name}",
                                    tint = theme.muted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
            if (selected == null) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "No playlists yet",
                        color = theme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Name one on the left to get started.",
                        color = theme.muted,
                        fontSize = 13.sp
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 28.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selected.name,
                                color = theme.onSurface,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp
                            )
                            Text(
                                text = "${selected.songs.size} song(s)",
                                color = theme.muted,
                                fontSize = 12.sp
                            )
                        }
                        OutlinedButton(
                            onClick = { selected.songs.firstOrNull()?.let { onPlaySong(it, selected.songs) } },
                            enabled = selected.songs.isNotEmpty()
                        ) {
                            Text("Play all")
                        }
                    }

                    if (selected.songs.isEmpty()) {
                        Box(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Add songs with the playlist icon in Search or Library.",
                                color = theme.muted,
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        SongList(
                            theme = theme,
                            songs = selected.songs.toImmutableList(),
                            currentSongId = currentSongId,
                            resolvingId = resolvingId,
                            playlists = playlists,
                            isCached = isCached,
                            isDownloading = isDownloading,
                            onPlay = { onPlaySong(it, selected.songs) },
                            onAdd = onAddToQueue,
                            onRadio = onRadio,
                            onDownload = onDownload,
                            onAddToPlaylist = onAddToPlaylist,
                            onRemoveFromPlaylist = { onRemoveFromPlaylist(selected.id, it) }
                        )
                    }
                }
            }
        }
    }
}
