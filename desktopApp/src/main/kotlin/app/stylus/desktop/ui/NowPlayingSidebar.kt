package app.stylus.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.stylus.desktop.ui.theme.StylusTheme
import app.stylus.shared.core.model.Song
import app.stylus.shared.network.SongLyrics
import app.stylus.shared.player.PlaybackState
import kotlinx.collections.immutable.ImmutableList

private enum class SidebarTab(val label: String) {
    Lyrics("Lyrics"),
    Queue("Up next")
}

@Composable
internal fun NowPlayingSidebar(
    theme: StylusTheme,
    playback: PlaybackState,
    queue: ImmutableList<Song>,
    queueIndex: Int,
    recommendations: ImmutableList<Song>,
    recommendationsLoading: Boolean,
    startingRadio: Boolean,
    lyrics: SongLyrics?,
    lyricsLoading: Boolean,
    autoplay: Boolean,
    onToggleAutoplay: () -> Unit,
    onPlayQueueItem: (Int) -> Unit,
    onPlayRecommendation: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onStartRadio: () -> Unit,
    onRefreshRecommendations: () -> Unit
) {
    var tab by remember { mutableStateOf(SidebarTab.Lyrics) }
    val song = playback.song

    Surface(color = theme.panel, modifier = Modifier.fillMaxHeight().width(348.dp)) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.padding(20.dp)) {
                Artwork(
                    song = song,
                    theme = theme,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f),
                    cornerRadius = 18.dp
                )

                Spacer(Modifier.height(16.dp))

                Text(
                    text = song?.title ?: "Nothing playing",
                    color = theme.onSurface,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = song?.artistsText ?: "Search for a song to begin",
                    color = theme.muted,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                song?.albumTitle?.takeIf(String::isNotBlank)?.let { album ->
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = album,
                        color = theme.muted.copy(alpha = 0.75f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                SidebarTab.entries.forEach { entry ->
                    val selected = entry == tab
                    TextButton(
                        onClick = { tab = entry },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = entry.label,
                            color = if (selected) theme.accent else theme.muted,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .padding(horizontal = 20.dp)
                    .background(theme.panelRaised)
            )

            when (tab) {
                SidebarTab.Lyrics -> LyricsPane(
                    theme = theme,
                    lyrics = lyrics,
                    loading = lyricsLoading,
                    positionMs = playback.positionMs,
                    hasSong = song != null
                )

                SidebarTab.Queue -> QueuePane(
                    theme = theme,
                    queue = queue,
                    queueIndex = queueIndex,
                    recommendations = recommendations,
                    recommendationsLoading = recommendationsLoading,
                    startingRadio = startingRadio,
                    autoplay = autoplay,
                    onToggleAutoplay = onToggleAutoplay,
                    onPlayQueueItem = onPlayQueueItem,
                    onPlayRecommendation = onPlayRecommendation,
                    onAddToQueue = onAddToQueue,
                    onStartRadio = onStartRadio,
                    onRefreshRecommendations = onRefreshRecommendations
                )
            }
        }
    }
}

@Composable
private fun LyricsPane(
    theme: StylusTheme,
    lyrics: SongLyrics?,
    loading: Boolean,
    positionMs: Long,
    hasSong: Boolean
) {
    when {
        loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = theme.accent, strokeWidth = 2.dp)
        }

        lyrics == null -> LyricsEmptyState(
            theme = theme,
            text = if (hasSong) "No lyrics found for this track" else "Lyrics appear here while a song plays"
        )

        lyrics.isSynced -> SyncedLyrics(theme, lyrics, positionMs)

        else -> Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 18.dp)
        ) {
            Text(
                text = lyrics.plainText.orEmpty(),
                color = theme.onSurface.copy(alpha = 0.82f),
                fontSize = 14.sp,
                lineHeight = 24.sp
            )
            Spacer(Modifier.height(20.dp))
            LyricsCredit(theme)
        }
    }
}

@Composable
private fun SyncedLyrics(
    theme: StylusTheme,
    lyrics: SongLyrics,
    positionMs: Long
) {
    val listState = rememberLazyListState()
    val activeIndex = lyrics.activeLineIndex(positionMs)

    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0) {
            listState.animateScrollToItem(activeIndex, scrollOffset = -90)
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 22.dp,
            end = 22.dp,
            top = 110.dp,
            bottom = 110.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        itemsIndexed(lyrics.lines) { index, line ->
            val active = index == activeIndex
            Text(
                text = line.text,
                color = if (active) theme.accent else theme.onSurface.copy(alpha = 0.52f),
                fontSize = if (active) 17.sp else 14.sp,
                lineHeight = if (active) 24.sp else 20.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
            )
        }

        item {
            Spacer(Modifier.height(24.dp))
            LyricsCredit(theme)
        }
    }
}

@Composable
private fun LyricsEmptyState(theme: StylusTheme, text: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(theme.panelRaised),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Lyrics,
                contentDescription = null,
                tint = theme.accent
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = text,
            color = theme.muted,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun LyricsCredit(theme: StylusTheme) {
    Text(
        text = "Lyrics via LRCLIB",
        color = theme.muted.copy(alpha = 0.55f),
        fontSize = 11.sp
    )
}

@Composable
private fun QueuePane(
    theme: StylusTheme,
    queue: ImmutableList<Song>,
    queueIndex: Int,
    recommendations: ImmutableList<Song>,
    recommendationsLoading: Boolean,
    startingRadio: Boolean,
    autoplay: Boolean,
    onToggleAutoplay: () -> Unit,
    onPlayQueueItem: (Int) -> Unit,
    onPlayRecommendation: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onStartRadio: () -> Unit,
    onRefreshRecommendations: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = 14.dp,
                bottom = 14.dp
            ),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (queue.isEmpty()) {
                item {
                    Text(
                        text = "Play something and its queue will show up here.",
                        color = theme.muted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                item { SectionHeader(theme, "Queue", "${queue.size} tracks") }

                itemsIndexed(queue, key = { index, song -> "${song.id}-$index" }) { index, song ->
                    SidebarSongRow(
                        theme = theme,
                        song = song,
                        active = index == queueIndex,
                        trailing = if (index == queueIndex) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = "Playing",
                                    tint = theme.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else null,
                        onClick = { onPlayQueueItem(index) }
                    )
                }
            }

            item {
                SectionHeader(
                    theme = theme,
                    title = "Smart radio",
                    subtitle = if (recommendationsLoading) "Tuning the mix…" else "Endless mix from this session"
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onStartRadio, enabled = !startingRadio) {
                        if (startingRadio) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                color = theme.accent,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Radio,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (startingRadio) "Building radio…" else "Start fresh radio mix",
                            fontSize = 12.sp
                        )
                    }
                }
            }

            if (recommendationsLoading && recommendations.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = theme.accent,
                            strokeWidth = 2.dp
                        )
                    }
                }
            } else if (recommendations.isEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "No suggestions yet",
                            color = theme.muted,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onRefreshRecommendations, enabled = !recommendationsLoading) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh suggestions",
                                tint = theme.muted
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(recommendations, key = { index, song -> "rec-${song.id}-$index" }) { _, song ->
                    SidebarSongRow(
                        theme = theme,
                        song = song,
                        active = false,
                        leading = {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = theme.muted,
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        trailing = {
                            IconButton(
                                onClick = { onAddToQueue(song) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add ${song.title} to queue",
                                    tint = theme.muted
                                )
                            }
                        },
                        onClick = { onPlayRecommendation(song) }
                    )
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "More like this",
                            color = theme.muted,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onRefreshRecommendations, enabled = !recommendationsLoading) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh suggestions",
                                tint = theme.muted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        Surface(color = theme.panelRaised, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Autoplay radio",
                        color = theme.onSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Continue with similar tracks",
                        color = theme.muted,
                        fontSize = 11.sp
                    )
                }
                Switch(
                    checked = autoplay,
                    onCheckedChange = { onToggleAutoplay() }
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(theme: StylusTheme, title: String, subtitle: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title.uppercase(),
            color = theme.muted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = subtitle,
            color = theme.muted.copy(alpha = 0.7f),
            fontSize = 10.sp
        )
    }
}

@Composable
private fun SidebarSongRow(
    theme: StylusTheme,
    song: Song,
    active: Boolean,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) theme.panelRaised else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(7.dp)),
            contentAlignment = Alignment.Center
        ) {
            Artwork(
                song = song,
                theme = theme,
                modifier = Modifier.fillMaxSize(),
                cornerRadius = 7.dp
            )
            if (leading != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(theme.background.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    leading()
                }
            }
        }

        Spacer(Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                color = if (active) theme.accent else theme.onSurface,
                fontSize = 13.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = song.artistsText ?: "Unknown artist",
                color = theme.muted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (trailing != null) {
            trailing()
        } else {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = theme.muted.copy(alpha = 0.6f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
