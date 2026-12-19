package app.stylus.desktop.ui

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.stylus.desktop.library.Playlist
import app.stylus.desktop.ui.theme.StylusTheme
import app.stylus.shared.core.model.Song
import kotlinx.collections.immutable.ImmutableList

@Composable
internal fun LibraryPane(
    theme: StylusTheme,
    songs: ImmutableList<Song>,
    folders: ImmutableList<String>,
    scanning: Boolean,
    currentSongId: String?,
    resolvingId: String?,
    playlists: ImmutableList<Playlist>,
    isCached: (Song) -> Boolean,
    isDownloading: (Song) -> Boolean,
    onAddFolder: () -> Unit,
    onRemoveFolder: (String) -> Unit,
    onRescan: () -> Unit,
    onPlay: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onRadio: (Song) -> Unit,
    onDownload: (Song) -> Unit,
    onAddToPlaylist: (String, Song) -> Unit
) {
    var foldersExpanded by remember { mutableStateOf(false) }
    val folderCount = folders.size

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Local library",
                    color = theme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp
                )
                Text(
                    text = when {
                        folderCount == 0 -> "No music folders added yet"
                        scanning -> "Scanning $folderCount folder(s)…"
                        else -> "${songs.size} track(s) in $folderCount folder(s)"
                    },
                    color = theme.muted,
                    fontSize = 12.sp
                )
            }

            if (folderCount > 0) {
                Box {
                    OutlinedButton(onClick = { foldersExpanded = true }) {
                        Text("Folders ($folderCount)")
                    }
                    DropdownMenu(
                        expanded = foldersExpanded,
                        onDismissRequest = { foldersExpanded = false },
                        modifier = Modifier.widthIn(max = 480.dp)
                    ) {
                        folders.forEach { folder ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = folder,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Remove $folder"
                                    )
                                },
                                onClick = {
                                    onRemoveFolder(folder)
                                    foldersExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.size(8.dp))
            }

            OutlinedButton(onClick = onRescan, enabled = folderCount > 0 && !scanning) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.size(6.dp))
                Text("Rescan")
            }

            Spacer(Modifier.size(8.dp))

            Button(onClick = onAddFolder, enabled = !scanning) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.size(6.dp))
                Text("Add folder")
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                scanning && songs.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = theme.accent)
                }

                songs.isEmpty() -> Column(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = if (folderCount == 0) "Add a folder to build your local library"
                        else "No supported audio files found",
                        color = theme.onSurface,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "MP3, M4A, AAC, FLAC, WAV, OGG, OPUS, WEBM and WMA files are supported.",
                        color = theme.muted,
                        fontSize = 13.sp
                    )
                }

                else -> SongList(
                    theme = theme,
                    songs = songs,
                    currentSongId = currentSongId,
                    resolvingId = resolvingId,
                    playlists = playlists,
                    isCached = isCached,
                    isDownloading = isDownloading,
                    onPlay = onPlay,
                    onAdd = onAddToQueue,
                    onRadio = onRadio,
                    onDownload = onDownload,
                    onAddToPlaylist = onAddToPlaylist
                )
            }
        }
    }
}
