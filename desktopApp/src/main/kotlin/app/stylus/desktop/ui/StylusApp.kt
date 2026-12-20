package app.stylus.desktop.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.stylus.desktop.library.LocalLibrary
import app.stylus.desktop.library.OfflineCache
import app.stylus.desktop.library.Playlist
import app.stylus.desktop.mpris.MprisControls
import app.stylus.desktop.mpris.MprisService
import app.stylus.desktop.player.PlaybackOrder
import app.stylus.desktop.player.PlaybackRecovery
import app.stylus.desktop.player.RepeatMode
import app.stylus.desktop.radio.DesktopRadio
import app.stylus.desktop.settings.DesktopSettings
import app.stylus.desktop.settings.SettingsStore
import app.stylus.desktop.ui.theme.StylusTheme
import app.stylus.shared.core.model.Song
import app.stylus.shared.core.model.formatDuration
import app.stylus.shared.network.InnertubeMusicService
import app.stylus.shared.network.LyricsService
import app.stylus.shared.network.SongLyrics
import app.stylus.shared.player.FfmpegPlayerEngine
import app.stylus.shared.player.PlaybackErrors
import app.stylus.shared.player.PlaybackState
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.swing.JFileChooser

private val suggestionQueries = listOf("Lo-fi beats", "Jazz classics", "Synthwave", "Acoustic covers")

private fun formatRetryDelay(delayMs: Long): String =
    if (delayMs >= 1_000 && delayMs % 1_000 == 0L) {
        "${delayMs / 1_000}s"
    } else {
        "${delayMs}ms"
    }

@Composable
fun StylusApp(
    smokeTest: Boolean,
    onExit: () -> Unit,
    onTrayAvailability: (Boolean) -> Unit = {},
    onShowWindow: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val service = remember { InnertubeMusicService() }
    val radio = remember { DesktopRadio(service) }
    val lyricsService = remember { LyricsService() }
    val player = remember { FfmpegPlayerEngine() }
    val settingsStore = remember { SettingsStore() }
    val cache = remember { OfflineCache() }
    val storedSettings = remember { settingsStore.load() }
    val playback by player.state.collectAsState()
    val scope = rememberCoroutineScope()

    var themeKey by remember { mutableStateOf(storedSettings.themeKey) }
    var autoplay by remember { mutableStateOf(storedSettings.autoplay) }
    var sidebarVisible by remember { mutableStateOf(storedSettings.sidebarVisible) }
    var volume by remember { mutableFloatStateOf(storedSettings.volume) }
    var shuffle by remember { mutableStateOf(storedSettings.shuffle) }
    var repeatMode by remember { mutableStateOf(RepeatMode.fromKey(storedSettings.repeatMode)) }
    var shuffleOrder by remember { mutableStateOf<List<Int>>(emptyList()) }
    var queue by remember { mutableStateOf(storedSettings.queue.toImmutableList()) }
    var queueIndex by remember { mutableStateOf(storedSettings.queueIndex) }
    var libraryFolders by remember { mutableStateOf(storedSettings.libraryFolders.toImmutableList()) }
    var playlists by remember {
        mutableStateOf(storedSettings.playlists.toImmutableList())
    }
    var localSongs by remember { mutableStateOf<ImmutableList<Song>>(persistentListOf()) }
    var scanningLibrary by remember { mutableStateOf(false) }
    var view by remember { mutableStateOf(DesktopView.Search) }
    var selectedPlaylistId by remember {
        mutableStateOf(storedSettings.playlists.firstOrNull()?.id)
    }
    var downloadingIds by remember { mutableStateOf(emptySet<String>()) }

    var query by remember { mutableStateOf("") }
    var songs by remember { mutableStateOf<ImmutableList<Song>>(persistentListOf()) }
    var searchPerformed by remember { mutableStateOf(false) }
    var searching by remember { mutableStateOf(false) }
    var resolvingId by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var recommendations by remember { mutableStateOf<ImmutableList<Song>>(persistentListOf()) }
    var loadingRecommendations by remember { mutableStateOf(false) }
    var startingRadio by remember { mutableStateOf(false) }
    var advancing by remember { mutableStateOf(false) }
    var lyrics by remember { mutableStateOf<SongLyrics?>(null) }
    var lyricsLoading by remember { mutableStateOf(false) }
    var mprisReady by remember { mutableStateOf(false) }
    val resolveJob = remember { mutableStateOf<Job?>(null) }
    val libraryScanJob = remember { mutableStateOf<Job?>(null) }
    var scanGeneration by remember { mutableIntStateOf(0) }
    var recovering by remember { mutableStateOf(false) }
    var recoveryNotice by remember { mutableStateOf<String?>(null) }
    var userPaused by remember { mutableStateOf(false) }

    val theme = StylusTheme.fromKey(themeKey)

    val recovery = remember {
        PlaybackRecovery(
            scope = scope,
            resolveStream = { song -> service.resolveAudioStream(song.id) },
            canRecover = { song -> !LocalLibrary.isLocal(song) && !cache.isCached(song) },
            startAt = { stream, song, positionMs, stayPaused ->
                player.playFrom(stream, song, positionMs)
                if (player.state.value.status == PlaybackState.Status.ERROR) {
                    false
                } else {
                    if (stayPaused) player.pause()
                    true
                }
            },
            onAttempt = { attempt ->
                recovering = true
                recoveryNotice = "Connection lost. Reconnecting in " +
                    "${formatRetryDelay(attempt.delayMs)} " +
                    "(attempt ${attempt.number} of ${attempt.maxAttempts})…"
            },
            onRecovered = {
                recovering = false
                recoveryNotice = null
                error = null
            },
            onFailure = { message ->
                recovering = false
                recoveryNotice = message
            }
        )
    }

    fun clearRecovery() {
        recovery.cancel()
        recovering = false
        recoveryNotice = null
    }

    fun settingsSnapshot() = DesktopSettings(
        themeKey = themeKey,
        autoplay = autoplay,
        sidebarVisible = sidebarVisible,
        volume = volume,
        shuffle = shuffle,
        repeatMode = repeatMode.key,
        queue = queue,
        queueIndex = queueIndex,
        libraryFolders = libraryFolders.toList(),
        playlists = playlists.toList()
    )

    DisposableEffect(player, recovery) {
        onDispose {
            recovery.cancel()
            player.release()
        }
    }

    DisposableEffect(Unit) {
        onDispose { settingsStore.save(settingsSnapshot()) }
    }

    LaunchedEffect(
        themeKey,
        autoplay,
        sidebarVisible,
        volume,
        shuffle,
        repeatMode,
        queue,
        queueIndex,
        libraryFolders,
        playlists
    ) {
        delay(300)
        settingsStore.save(settingsSnapshot())
    }

    LaunchedEffect(volume) {
        player.setVolume(volume.toDouble())
    }

    val currentOnExit by rememberUpdatedState(onExit)

    LaunchedEffect(smokeTest) {
        if (smokeTest) {
            delay(1_200)
            println("SMOKE_OK")
            currentOnExit()
        }
    }

    fun selectTheme(next: StylusTheme) {
        themeKey = next.key
    }

    @Suppress("TooGenericExceptionCaught")
    fun rescanLibrary(folders: List<String> = libraryFolders) {
        libraryScanJob.value?.cancel()
        if (folders.isEmpty()) {
            scanGeneration += 1
            localSongs = persistentListOf()
            scanningLibrary = false
            return
        }

        scanningLibrary = true
        val generation = scanGeneration + 1
        scanGeneration = generation
        libraryScanJob.value = scope.launch {
            try {
                val found = withContext(Dispatchers.IO) { LocalLibrary.scan(folders) }
                if (generation == scanGeneration) {
                    localSongs = found.toImmutableList()
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                if (generation == scanGeneration) {
                    error = exception.message ?: "Could not scan music folders"
                }
            } finally {
                if (generation == scanGeneration) scanningLibrary = false
            }
        }
    }

    fun addLibraryFolder() {
        val chooser = JFileChooser().apply {
            dialogTitle = "Choose a music folder"
            fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
        }
        if (chooser.showOpenDialog(null) != JFileChooser.APPROVE_OPTION) return

        val path = chooser.selectedFile.toPath().toAbsolutePath().normalize().toString()
        if (path in libraryFolders) return

        val next = (libraryFolders + path).toImmutableList()
        libraryFolders = next
        rescanLibrary(next)
    }

    fun removeLibraryFolder(path: String) {
        val next = (libraryFolders - path).toImmutableList()
        libraryFolders = next
        rescanLibrary(next)
    }

    fun createPlaylist(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return

        val playlist = Playlist(id = UUID.randomUUID().toString(), name = trimmed)
        playlists = (playlists + playlist).toImmutableList()
        selectedPlaylistId = playlist.id
    }

    fun addSongToPlaylist(playlistId: String, song: Song) {
        playlists = playlists.map { playlist ->
            if (playlist.id != playlistId || playlist.songs.any { it.id == song.id }) {
                playlist
            } else {
                playlist.copy(songs = playlist.songs + song)
            }
        }.toImmutableList()
    }

    fun removeSongFromPlaylist(playlistId: String, song: Song) {
        playlists = playlists.map { playlist ->
            if (playlist.id != playlistId) playlist
            else playlist.copy(songs = playlist.songs.filterNot { it.id == song.id })
        }.toImmutableList()
    }

    fun deletePlaylist(playlistId: String) {
        playlists = playlists.filterNot { it.id == playlistId }.toImmutableList()
        if (selectedPlaylistId == playlistId) {
            selectedPlaylistId = playlists.firstOrNull()?.id
        }
    }

    fun downloadSong(song: Song) {
        if (LocalLibrary.isLocal(song) || song.id in downloadingIds || cache.isCached(song)) {
            return
        }

        downloadingIds = downloadingIds + song.id
        error = null

        scope.launch {
            val result = service.resolveAudioStream(song.id)
            val stream = result.getOrNull()

            if (stream == null) {
                error = result.exceptionOrNull()?.message
                    ?: "Could not resolve ${song.title} for download"
            } else {
                runCatching { cache.download(song.id, stream) }
                    .onFailure { error = it.message ?: "Download failed for ${song.title}" }
            }

            downloadingIds = downloadingIds - song.id
        }
    }

    LaunchedEffect(Unit) {
        if (libraryFolders.isNotEmpty()) rescanLibrary()
    }

    fun search(override: String? = null) {
        val trimmed = (override ?: query).trim()
        if (trimmed.isEmpty() || searching) return

        query = trimmed
        searching = true
        searchPerformed = true
        error = null

        scope.launch {
            service.searchSongs(trimmed)
                .onSuccess { songs = it.toImmutableList() }
                .onFailure { error = it.message ?: "Search failed" }
            searching = false
        }
    }

    fun playSong(song: Song, source: List<Song>) {
        resolveJob.value?.cancel()
        clearRecovery()
        userPaused = false
        radio.onTrackStarted(song)
        val nextQueue = source.ifEmpty { listOf(song) }
        val nextIndex = nextQueue.indexOfFirst { it.id == song.id }.takeIf { it >= 0 } ?: 0
        val sameQueue = queue.size == nextQueue.size &&
            queue.map(Song::id) == nextQueue.map(Song::id)
        shuffleOrder = if (!shuffle) {
            emptyList()
        } else if (sameQueue && shuffleOrder.size == nextQueue.size && nextIndex in shuffleOrder) {
            shuffleOrder
        } else {
            PlaybackOrder.shuffledOrder(nextQueue.size, nextIndex)
        }
        queue = nextQueue.toImmutableList()
        queueIndex = nextIndex
        resolvingId = song.id
        error = null

        if (LocalLibrary.isLocal(song)) {
            val stream = LocalLibrary.streamFor(song)
            if (stream == null) {
                error = "Local file is missing: ${song.title}"
                resolvingId = null
                return
            }
            resolveJob.value = scope.launch {
                player.play(stream, song)
                resolvingId = null
            }
            return
        }

        val cached = cache.streamFor(song)
        if (cached != null) {
            resolveJob.value = scope.launch {
                player.play(cached, song)
                resolvingId = null
            }
            return
        }

        resolveJob.value = scope.launch {
            val result = service.resolveAudioStream(song.id)
            val stream = result.getOrNull()

            if (stream != null) {
                player.play(stream, song)
            } else {
                error = PlaybackErrors.operationMessage(
                    result.exceptionOrNull()?.message,
                    "Could not resolve this song"
                )
            }
            resolvingId = null
        }
    }

    fun playIndex(index: Int) {
        queue.getOrNull(index)?.let { playSong(it, queue) }
    }

    fun appendAndPlay(song: Song) {
        val nextQueue = if (queue.none { it.id == song.id }) {
            (queue + song).toImmutableList()
        } else {
            queue
        }
        playSong(song, nextQueue)
    }

    fun addToQueue(song: Song) {
        if (queue.none { it.id == song.id }) {
            queue = (queue + song).toImmutableList()
        }
    }

    fun refreshRecommendations(seed: Song? = playback.song ?: queue.getOrNull(queueIndex)) {
        if (seed == null || loadingRecommendations || startingRadio) return

        loadingRecommendations = true
        scope.launch {
            recommendations = radio.upcoming(8, seed)
                .filterNot { candidate -> queue.any { it.id == candidate.id } }
                .toImmutableList()
            loadingRecommendations = false
        }
    }

    fun startRadio(song: Song) {
        if (startingRadio) return

        startingRadio = true
        error = null

        scope.launch {
            val picks = radio.start(song)
            startingRadio = false

            if (picks.isEmpty()) {
                error = "Could not build a radio mix for this track"
                return@launch
            }

            val mix = (listOf(song) + picks)
                .distinctBy(Song::id)
                .toImmutableList()
            playSong(song, mix)
            refreshRecommendations(song)
        }
    }

    fun toggleShuffle() {
        val next = !shuffle
        shuffle = next
        shuffleOrder = if (next) {
            PlaybackOrder.shuffledOrder(
                size = queue.size,
                currentIndex = queueIndex.takeIf { it in queue.indices }
            )
        } else {
            emptyList()
        }
    }

    fun cycleRepeatMode() {
        repeatMode = repeatMode.next()
    }

    fun requestNext(manual: Boolean, fromEnded: Boolean = false) {
        if (queue.isNotEmpty()) {
            if (fromEnded && repeatMode == RepeatMode.One) {
                playIndex(queueIndex)
                return
            }

            val nextIndex = if (shuffle) {
                if (shuffleOrder.size != queue.size || queueIndex !in shuffleOrder) {
                    shuffleOrder = PlaybackOrder.shuffledOrder(
                        size = queue.size,
                        currentIndex = queueIndex.takeIf { it in queue.indices }
                    )
                }
                PlaybackOrder.nextIndex(
                    currentIndex = queueIndex,
                    order = shuffleOrder,
                    repeatMode = repeatMode,
                    fromEnded = fromEnded
                )
            } else {
                when {
                    queueIndex + 1 in queue.indices -> queueIndex + 1
                    repeatMode == RepeatMode.All -> 0
                    else -> null
                }
            }

            if (nextIndex != null) {
                playIndex(nextIndex)
                return
            }
        }

        val current = playback.song ?: queue.getOrNull(queueIndex) ?: return
        if (!autoplay && !manual) return
        if (advancing) return

        advancing = true
        scope.launch {
            val next = radio.next(current)
            advancing = false

            if (next != null) {
                appendAndPlay(next)
                refreshRecommendations()
            } else if (manual) {
                error = "No radio suggestions available right now"
            }
        }
    }

    fun stopPlayback() {
        clearRecovery()
        userPaused = false
        player.stop()
    }

    fun seekPlayback(positionMs: Long) {
        clearRecovery()
        player.seekTo(positionMs)
    }

    fun pausePlayback() {
        clearRecovery()
        userPaused = true
        player.pause()
    }

    fun resumePlayback() {
        clearRecovery()
        userPaused = false
        player.resume()
    }

    fun playPrevious() {
        val active = playback.status == PlaybackState.Status.PLAYING ||
            playback.status == PlaybackState.Status.PAUSED

        if (active && playback.positionMs > 3_000) {
            seekPlayback(0)
            return
        }

        val previous = if (shuffle && shuffleOrder.isNotEmpty()) {
            PlaybackOrder.previousIndex(queueIndex, shuffleOrder)
        } else {
            queueIndex - 1
        }
        if (previous != null && previous in queue.indices) {
            playIndex(previous)
        } else {
            seekPlayback(0)
        }
    }

    fun togglePlayback() {
        when {
            playback.isPlaying -> pausePlayback()
            playback.isPaused -> resumePlayback()
            playback.song != null -> playback.song?.let { playSong(it, queue) }
        }
    }

    LaunchedEffect(playback.status, playback.song?.id, playback.recoverable, resolvingId, queueIndex) {
        val song = playback.song
        val isCurrentSong = song != null && song.id == queue.getOrNull(queueIndex)?.id
        if (
            playback.status == PlaybackState.Status.ERROR &&
            playback.recoverable &&
            song != null &&
            resolvingId == null &&
            !recovering &&
            isCurrentSong
        ) {
            recovery.start(
                song = song,
                positionMs = playback.positionMs,
                transient = true,
                stayPaused = userPaused
            )
        }
    }

    LaunchedEffect(playback.status, playback.song?.id) {
        val songId = playback.song?.id
        if (playback.status == PlaybackState.Status.PLAYING && songId != null) {
            delay(PlaybackRecovery.STABLE_PLAYBACK_MS)
            recovery.markHealthy(songId)
        }
    }

    LaunchedEffect(playback.status) {
        if (playback.status == PlaybackState.Status.ENDED) {
            requestNext(manual = false, fromEnded = true)
        }
    }

    LaunchedEffect(playback.song?.id) {
        val song = playback.song
        lyrics = null
        lyricsLoading = song != null

        if (song != null) {
            lyrics = lyricsService.load(song, playback.durationMs).getOrNull()
        }

        lyricsLoading = false
    }

    LaunchedEffect(playback.song?.id) {
        val song = playback.song ?: return@LaunchedEffect
        recommendations = persistentListOf()
        refreshRecommendations(song)
    }

    // Warm the radio pool before the current queue runs dry so the next
    // track can start without waiting for network round-trips.
    LaunchedEffect(autoplay, queueIndex, queue.size) {
        if (!autoplay || queue.isEmpty()) return@LaunchedEffect
        if (queueIndex >= queue.size - 3) {
            refreshRecommendations(playback.song ?: queue.getOrNull(queueIndex))
        }
    }

    val mpris = remember { MprisService(player) }

    SideEffect {
        mpris.controls = MprisControls(
            canNext = queueIndex + 1 in queue.indices || repeatMode == RepeatMode.All || autoplay,
            canPrevious = queueIndex > 0 || playback.song != null,
            play = ::togglePlayback,
            pause = ::pausePlayback,
            toggle = ::togglePlayback,
            stop = ::stopPlayback,
            next = { requestNext(manual = true) },
            previous = ::playPrevious,
            seek = ::seekPlayback,
            raise = ::raiseWindow,
            quit = onExit
        )
    }

    DisposableEffect(mpris) {
        val result = mpris.start()
        val job = scope.launch { mprisReady = result.await() }
        onDispose {
            job.cancel()
            mpris.close()
        }
    }

    val currentTrayToggle = rememberUpdatedState { togglePlayback() }
    val currentTrayNext = rememberUpdatedState { requestNext(manual = true) }
    val currentTrayPrevious = rememberUpdatedState { playPrevious() }
    val currentTrayShow = rememberUpdatedState(onShowWindow)
    val currentTrayQuit = rememberUpdatedState(onExit)
    val currentTrayAvailability = rememberUpdatedState(onTrayAvailability)

    DisposableEffect(Unit) {
        val tray = runCatching {
            installStylusTray(
                onToggle = { currentTrayToggle.value() },
                onNext = { currentTrayNext.value() },
                onPrevious = { currentTrayPrevious.value() },
                onShow = { currentTrayShow.value() },
                onQuit = { currentTrayQuit.value() }
            )
        }.getOrNull()

        currentTrayAvailability.value(tray != null)

        onDispose {
            tray?.let { icon ->
                runCatching { java.awt.SystemTray.getSystemTray().remove(icon) }
            }
            currentTrayAvailability.value(false)
        }
    }

    MaterialTheme(colorScheme = theme.colorScheme()) {
        Surface(modifier = modifier.fillMaxSize(), color = theme.background) {
            Row(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.weight(1f)) {
                    Header(
                        theme = theme,
                        mprisReady = mprisReady,
                        sidebarVisible = sidebarVisible,
                        onToggleSidebar = { sidebarVisible = !sidebarVisible },
                        onSelectTheme = ::selectTheme
                    )

                    NavigationTabs(
                        theme = theme,
                        selectedView = view,
                        onSelectView = { view = it }
                    )

                    if (view == DesktopView.Search) {
                        SearchRow(
                            query = query,
                            onQueryChange = { query = it },
                            search = { search() },
                            searching = searching
                        )
                    }

                    error?.let {
                        Text(
                            text = it,
                            color = theme.error,
                            modifier = Modifier.padding(horizontal = 28.dp, vertical = 8.dp)
                        )
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        when (view) {
                            DesktopView.Search -> when {
                                searching -> Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = theme.accent)
                                }

                                songs.isNotEmpty() -> SongList(
                                    theme = theme,
                                    songs = songs,
                                    currentSongId = playback.song?.id,
                                    resolvingId = resolvingId,
                                    playlists = playlists,
                                    isCached = cache::isCached,
                                    isDownloading = { it.id in downloadingIds },
                                    onPlay = { playSong(it, songs) },
                                    onAdd = ::addToQueue,
                                    onRadio = ::startRadio,
                                    onDownload = ::downloadSong,
                                    onAddToPlaylist = ::addSongToPlaylist
                                )

                                else -> EmptyState(
                                    theme = theme,
                                    searchPerformed = searchPerformed,
                                    queue = queue,
                                    onSuggestion = { search(it) },
                                    onResumeQueue = { playIndex(0) }
                                )
                            }

                            DesktopView.Library -> LibraryPane(
                                theme = theme,
                                songs = localSongs,
                                folders = libraryFolders,
                                scanning = scanningLibrary,
                                currentSongId = playback.song?.id,
                                resolvingId = resolvingId,
                                playlists = playlists,
                                isCached = cache::isCached,
                                isDownloading = { it.id in downloadingIds },
                                onAddFolder = ::addLibraryFolder,
                                onRemoveFolder = ::removeLibraryFolder,
                                onRescan = { rescanLibrary() },
                                onPlay = { playSong(it, localSongs) },
                                onAddToQueue = ::addToQueue,
                                onRadio = ::startRadio,
                                onDownload = ::downloadSong,
                                onAddToPlaylist = ::addSongToPlaylist
                            )

                            DesktopView.Playlists -> PlaylistsPane(
                                theme = theme,
                                playlists = playlists,
                                selectedPlaylistId = selectedPlaylistId,
                                currentSongId = playback.song?.id,
                                resolvingId = resolvingId,
                                isCached = cache::isCached,
                                isDownloading = { it.id in downloadingIds },
                                onSelectPlaylist = { selectedPlaylistId = it },
                                onCreatePlaylist = ::createPlaylist,
                                onDeletePlaylist = ::deletePlaylist,
                                onPlaySong = { song, source -> playSong(song, source) },
                                onAddToQueue = ::addToQueue,
                                onRadio = ::startRadio,
                                onDownload = ::downloadSong,
                                onAddToPlaylist = ::addSongToPlaylist,
                                onRemoveFromPlaylist = ::removeSongFromPlaylist
                            )
                        }
                    }

                    PlayerBar(
                        theme = theme,
                        playback = playback,
                        recoveryNotice = recoveryNotice,
                        recovering = recovering,
                        volume = volume,
                        onVolumeChange = { volume = it },
                        shuffle = shuffle,
                        repeatMode = repeatMode,
                        onToggleShuffle = ::toggleShuffle,
                        onCycleRepeat = ::cycleRepeatMode,
                        onToggle = ::togglePlayback,
                        onNext = { requestNext(manual = true) },
                        onPrevious = ::playPrevious,
                        onStop = ::stopPlayback,
                        onSeek = ::seekPlayback
                    )
                }

                AnimatedVisibility(
                    visible = sidebarVisible,
                    enter = fadeIn() + expandHorizontally(),
                    exit = fadeOut() + shrinkHorizontally()
                ) {
                    NowPlayingSidebar(
                        theme = theme,
                        playback = playback,
                        queue = queue,
                        queueIndex = queueIndex,
                        recommendations = recommendations,
                        recommendationsLoading = loadingRecommendations,
                        startingRadio = startingRadio,
                        lyrics = lyrics,
                        lyricsLoading = lyricsLoading,
                        autoplay = autoplay,
                        onToggleAutoplay = { autoplay = !autoplay },
                        onPlayQueueItem = ::playIndex,
                        onPlayRecommendation = ::appendAndPlay,
                        onAddToQueue = ::addToQueue,
                        onStartRadio = {
                            (playback.song ?: queue.getOrNull(queueIndex))?.let(::startRadio)
                        },
                        onRefreshRecommendations = { refreshRecommendations() }
                    )
                }
            }
        }
    }
}

@Composable
private fun Header(
    theme: StylusTheme,
    mprisReady: Boolean,
    sidebarVisible: Boolean,
    onToggleSidebar: () -> Unit,
    onSelectTheme: (StylusTheme) -> Unit
) {
    var themeMenuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.linearGradient(
                        listOf(theme.accent, theme.accent.copy(alpha = 0.35f))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Album,
                contentDescription = null,
                tint = theme.background
            )
        }

        Spacer(Modifier.width(12.dp))

        Column {
            Text(
                text = "Stylus",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = theme.onSurface
            )
            Text(
                text = "Personal music player",
                fontSize = 12.sp,
                color = theme.muted
            )
        }

        Spacer(Modifier.weight(1f))

        if (mprisReady) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF81C995))
            )
            Spacer(Modifier.width(6.dp))
            Text(text = "MPRIS", color = theme.muted, fontSize = 11.sp)
            Spacer(Modifier.width(18.dp))
        }

        Box {
            IconButton(onClick = { themeMenuExpanded = true }) {
                Icon(
                    imageVector = Icons.Rounded.Palette,
                    contentDescription = "Choose theme",
                    tint = theme.muted
                )
            }
            DropdownMenu(
                expanded = themeMenuExpanded,
                onDismissRequest = { themeMenuExpanded = false }
            ) {
                StylusTheme.entries.forEach { entry ->
                    DropdownMenuItem(
                        text = { Text(entry.label) },
                        onClick = {
                            onSelectTheme(entry)
                            themeMenuExpanded = false
                        },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(entry.accent)
                            )
                        },
                        trailingIcon = if (entry == theme) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = theme.accent
                                )
                            }
                        } else {
                            null
                        }
                    )
                }
            }
        }

        IconButton(onClick = onToggleSidebar) {
            Icon(
                imageVector = if (sidebarVisible) Icons.Rounded.Close else Icons.Rounded.QueueMusic,
                contentDescription = if (sidebarVisible) "Hide now playing" else "Show now playing",
                tint = theme.muted
            )
        }
    }
}

@Composable
private fun SearchRow(
    query: String,
    onQueryChange: (String) -> Unit,
    search: () -> Unit,
    searching: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .weight(1f)
                .onPreviewKeyEvent { event ->
                    if (event.key == Key.Enter && event.type == KeyEventType.KeyDown) {
                        search()
                        true
                    } else {
                        false
                    }
                },
            singleLine = true,
            label = { Text("Search YouTube Music") },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null)
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { search() })
        )

        Spacer(Modifier.width(12.dp))

        Button(
            onClick = search,
            enabled = !searching && query.isNotBlank()
        ) {
            Text("Search")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptyState(
    theme: StylusTheme,
    searchPerformed: Boolean,
    queue: ImmutableList<Song>,
    onSuggestion: (String) -> Unit,
    onResumeQueue: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(92.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(theme.accent.copy(alpha = 0.3f), theme.panelRaised)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (searchPerformed) Icons.Rounded.Search else Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = theme.accent,
                modifier = Modifier.size(40.dp)
            )
        }

        Spacer(Modifier.height(18.dp))

        Text(
            text = if (searchPerformed) "No songs found" else "Find your next favorite",
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            color = theme.onSurface,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = if (searchPerformed) {
                "Try a different search, or pick one of these."
            } else {
                "Search YouTube Music, or continue from your saved queue."
            },
            color = theme.muted,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(18.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            suggestionQueries.forEach { suggestion ->
                SuggestionChip(
                    onClick = { onSuggestion(suggestion) },
                    label = { Text(suggestion, fontSize = 12.sp) }
                )
            }
        }

        if (queue.isNotEmpty()) {
            Spacer(Modifier.height(18.dp))
            OutlinedButton(onClick = onResumeQueue) {
                Text("Resume queue (${queue.size})")
            }
        }
    }
}

@Composable
private fun PlayerBar(
    theme: StylusTheme,
    playback: PlaybackState,
    recoveryNotice: String?,
    recovering: Boolean,
    volume: Float,
    onVolumeChange: (Float) -> Unit,
    shuffle: Boolean,
    repeatMode: RepeatMode,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onStop: () -> Unit,
    onSeek: (Long) -> Unit
) {
    val song = playback.song
    val durationMs = playback.durationMs?.coerceAtLeast(1)
    var draggedPosition by remember { mutableStateOf<Float?>(null) }
    val sliderPosition = draggedPosition ?: playback.positionMs.toFloat()
    val sliderMax = (durationMs ?: 1).toFloat()
    val notice = recoveryNotice ?: playback.error

    Surface(color = theme.panel, modifier = Modifier.fillMaxWidth()) {
        BoxWithConstraints {
            val compactControls = maxWidth < 720.dp
            val tightControls = maxWidth < 480.dp
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp, vertical = 12.dp)
            ) {
                Slider(
                    value = sliderPosition.coerceIn(0f, sliderMax),
                    onValueChange = { draggedPosition = it },
                    onValueChangeFinished = {
                        draggedPosition?.let { onSeek(it.toLong()) }
                        draggedPosition = null
                    },
                    valueRange = 0f..sliderMax,
                    enabled = song != null && playback.status != PlaybackState.Status.ERROR
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Artwork(
                        song = song,
                        theme = theme,
                        modifier = Modifier.size(46.dp),
                        cornerRadius = 8.dp
                    )

                    Spacer(Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = song?.title ?: "Nothing playing",
                            color = theme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = song?.artistsText
                                ?: when (playback.status) {
                                    PlaybackState.Status.LOADING -> "Resolving stream…"
                                    PlaybackState.Status.ERROR -> "Playback error"
                                    PlaybackState.Status.ENDED -> "Track finished"
                                    else -> "Choose a song above"
                                },
                            color = theme.muted,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (!tightControls) {
                        Text(
                            text = "${formatDuration((sliderPosition / 1_000).toLong())} / " +
                                formatDuration(durationMs?.div(1_000)),
                            color = theme.muted,
                            fontSize = 12.sp
                        )

                        Spacer(Modifier.width(10.dp))
                    }

                    if (!compactControls) {
                        IconButton(onClick = onToggleShuffle, enabled = song != null) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = if (shuffle) "Shuffle on" else "Shuffle off",
                                tint = if (shuffle) theme.accent else theme.muted
                            )
                        }
                    }

                    IconButton(onClick = onPrevious, enabled = song != null) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous",
                            tint = theme.onSurface
                        )
                    }

                    IconButton(
                        onClick = onToggle,
                        enabled = playback.isPlaying || playback.isPaused || playback.song != null,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(theme.accent)
                    ) {
                        Icon(
                            imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playback.isPlaying) "Pause" else "Play",
                            tint = theme.background
                        )
                    }

                    IconButton(onClick = onNext, enabled = song != null) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            tint = theme.onSurface
                        )
                    }

                    if (!compactControls) {
                        IconButton(onClick = onCycleRepeat, enabled = song != null) {
                            Icon(
                                imageVector = if (repeatMode == RepeatMode.One) {
                                    Icons.Rounded.RepeatOne
                                } else {
                                    Icons.Rounded.Repeat
                                },
                                contentDescription = repeatMode.label,
                                tint = if (repeatMode == RepeatMode.Off) theme.muted else theme.accent
                            )
                        }

                        IconButton(onClick = onStop, enabled = song != null) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = "Stop",
                                tint = theme.muted
                            )
                        }
                    }

                    Spacer(Modifier.width(4.dp))

                    IconButton(
                        onClick = { onVolumeChange(if (volume > 0f) 0f else 1f) }
                    ) {
                        Icon(
                            imageVector = if (volume > 0f) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = if (volume > 0f) "Mute" else "Unmute",
                            tint = theme.muted
                        )
                    }

                    if (!compactControls) {
                        Slider(
                            value = volume,
                            onValueChange = onVolumeChange,
                            modifier = Modifier.width(90.dp),
                            valueRange = 0f..1f
                        )
                    }
                }

                if (notice != null) {
                    Text(
                        text = notice,
                        color = if (recoveryNotice != null && recovering) theme.accent else theme.error,
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

internal fun raiseWindow() {
    java.awt.Window.getWindows()
        .filterIsInstance<java.awt.Frame>()
        .firstOrNull { it.isVisible }
        ?.let { window ->
            window.isAlwaysOnTop = true
            window.toFront()
            window.requestFocus()
            window.isAlwaysOnTop = false
        }
}
