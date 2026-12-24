package com.recordmusic.app.viewmodel

import android.app.Application
import android.content.ComponentName
import android.graphics.Bitmap
import android.os.Bundle
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.recordmusic.app.data.Album
import com.recordmusic.app.data.DemoCatalog
import com.recordmusic.app.data.EqPreset
import com.recordmusic.app.data.MainDestination
import com.recordmusic.app.data.MusicRepository
import com.recordmusic.app.data.PreferencesManager
import com.recordmusic.app.data.RepeatModeState
import com.recordmusic.app.data.SleepTimerOption
import com.recordmusic.app.data.Song
import com.recordmusic.app.data.SortOrder
import com.recordmusic.app.data.UserPlaylist
import com.recordmusic.app.data.VinylStyle
import com.recordmusic.app.service.PlaybackService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

data class MusicUiState(
    val hasAudioPermission: Boolean = false,
    val isLoading: Boolean = false,
    val isDemoMode: Boolean = false,
    val allSongs: List<Song> = emptyList(),
    val albums: List<Album> = emptyList(),
    val queue: List<Song> = emptyList(),
    val currentIndex: Int = -1,
    val currentSong: Song? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeState = RepeatModeState.OFF,
    val playbackSpeed: Float = 1.0f,
    val vinylStyle: VinylStyle = VinylStyle.CLASSIC,
    val eqPreset: EqPreset = EqPreset.WARM_VINYL,
    val sleepTimerOption: SleepTimerOption = SleepTimerOption.OFF,
    val sleepRemainingSec: Long? = null,
    val favoriteIds: Set<Long> = emptySet(),
    val playlists: List<UserPlaylist> = emptyList(),
    val searchQuery: String = "",
    val sortOrder: SortOrder = SortOrder.TITLE,
    val destination: MainDestination = MainDestination.PLAYER,
    val artworkMap: Map<Long, ImageBitmap?> = emptyMap(),
    val transitionDirection: Int = 1,
    val transitionVersion: Int = 0,
    val statusMessage: String? = null
) {
    val filteredSortedSongs: List<Song>
        get() {
            val q = searchQuery.trim().lowercase()
            val filtered = if (q.isEmpty()) {
                allSongs
            } else {
                allSongs.filter {
                    it.title.lowercase().contains(q) ||
                        it.artist.lowercase().contains(q) ||
                        it.album.lowercase().contains(q)
                }
            }
            return when (sortOrder) {
                SortOrder.TITLE -> filtered.sortedBy { it.title.lowercase() }
                SortOrder.ARTIST -> filtered.sortedBy { it.artist.lowercase() }
                SortOrder.DATE_ADDED -> filtered.sortedByDescending { it.dateAddedSec }
                SortOrder.DURATION -> filtered.sortedByDescending { it.durationMs }
            }
        }

    val favoriteSongs: List<Song>
        get() = allSongs.filter { favoriteIds.contains(it.id) }
}

class MusicViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = MusicRepository(application)
    private val prefs = PreferencesManager(application)

    private val _uiState = MutableStateFlow(
        MusicUiState(
            favoriteIds = prefs.loadFavorites(),
            playlists = prefs.loadPlaylists(),
            vinylStyle = prefs.loadVinylStyle(),
            eqPreset = prefs.loadEqPreset()
        )
    )
    val uiState: StateFlow<MusicUiState> = _uiState.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var pendingEndOfTrackStop = false
    private var pendingTransitionDirection: Int? = null

    private val artworkCache = object : LruCache<Long, ImageBitmap>(40) {}
    private val loadingArtIds = mutableSetOf<Long>()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (_uiState.value.isDemoMode) return
            _uiState.update { it.copy(isPlaying = isPlaying) }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (_uiState.value.isDemoMode) return
            val player = controller ?: return
            if (pendingEndOfTrackStop && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                pendingEndOfTrackStop = false
                player.pause()
                _uiState.update {
                    it.copy(
                        sleepTimerOption = SleepTimerOption.OFF,
                        sleepRemainingSec = null,
                        statusMessage = "スリープタイマーで再生を停止しました"
                    )
                }
                return
            }

            val newIdx = player.currentMediaItemIndex
            val oldIdx = _uiState.value.currentIndex
            val queue = _uiState.value.queue
            if (newIdx in queue.indices) {
                val song = queue[newIdx]
                val direction = pendingTransitionDirection ?: when {
                    oldIdx < 0 -> 1
                    newIdx >= oldIdx -> 1
                    else -> -1
                }
                pendingTransitionDirection = null
                _uiState.update { state ->
                    state.copy(
                        currentIndex = newIdx,
                        currentSong = song,
                        durationMs = player.duration.takeIf { d -> d > 0L } ?: song.durationMs,
                        positionMs = player.currentPosition.coerceAtLeast(0L),
                        transitionDirection = if (newIdx != oldIdx) direction else state.transitionDirection,
                        transitionVersion = if (newIdx != oldIdx) state.transitionVersion + 1 else state.transitionVersion
                    )
                }
                ensureArtworkLoaded(song)
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (_uiState.value.isDemoMode) return
            val player = controller ?: return
            if (playbackState == Player.STATE_READY) {
                _uiState.update {
                    it.copy(
                        durationMs = player.duration.takeIf { d -> d > 0L }
                            ?: it.currentSong?.durationMs ?: 0L
                    )
                }
            }
        }
    }

    init {
        connectController()
        startProgressLoop()
    }

    private fun connectController() {
        val context = getApplication<Application>()
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener({
            try {
                val ctrl = future.get()
                controller = ctrl
                ctrl.addListener(playerListener)
                ctrl.setPlaybackParameters(PlaybackParameters(_uiState.value.playbackSpeed))
                sendEqPresetToService(_uiState.value.eqPreset)
            } catch (_: Exception) {
                // Service connection failed; user can retry or use demo mode
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun onPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(hasAudioPermission = granted) }
        if (granted) {
            scanDeviceMusic()
        }
    }

    fun scanDeviceMusic() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val songs = repository.loadDeviceSongs()
            if (songs.isNotEmpty()) {
                val albums = buildAlbums(songs)
                val firstSong = songs.first()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isDemoMode = false,
                        allSongs = songs,
                        albums = albums,
                        queue = if (it.queue.isEmpty() || it.isDemoMode) songs else it.queue,
                        currentIndex = if (it.currentSong == null || it.isDemoMode) 0 else it.currentIndex,
                        currentSong = if (it.currentSong == null || it.isDemoMode) firstSong else it.currentSong,
                        durationMs = if (it.currentSong == null || it.isDemoMode) firstSong.durationMs else it.durationMs,
                        positionMs = if (it.currentSong == null || it.isDemoMode) 0L else it.positionMs,
                        statusMessage = "${songs.size}曲の音楽を読み込みました"
                    )
                }
                preloadInitialArtwork(songs.take(20))
            } else {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        allSongs = emptyList(),
                        albums = emptyList(),
                        statusMessage = "端末内に音楽ファイルが見つかりませんでした（デモ盤でアニメーションを試せます）"
                    )
                }
            }
        }
    }

    fun activateDemoMode() {
        controller?.pause()
        val demoSongs = DemoCatalog.songs
        val demoAlbums = buildAlbums(demoSongs)
        _uiState.update {
            it.copy(
                isDemoMode = true,
                allSongs = demoSongs,
                albums = demoAlbums,
                queue = demoSongs,
                currentIndex = 0,
                currentSong = demoSongs.first(),
                isPlaying = true,
                positionMs = 0L,
                durationMs = demoSongs.first().durationMs,
                transitionDirection = 1,
                transitionVersion = it.transitionVersion + 1,
                destination = MainDestination.PLAYER,
                statusMessage = "デモ盤（アニメーション体験モード・無音）を開始しました"
            )
        }
    }

    fun playSongFromList(song: Song, sourceList: List<Song>) {
        if (sourceList.isEmpty()) return
        val index = sourceList.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
        val prevSong = _uiState.value.currentSong
        val prevIdx = _uiState.value.currentIndex
        val direction = if (index < prevIdx && prevSong != null) -1 else 1

        if (song.isDemo) {
            _uiState.update {
                it.copy(
                    isDemoMode = true,
                    queue = sourceList,
                    currentIndex = index,
                    currentSong = song,
                    isPlaying = true,
                    positionMs = 0L,
                    durationMs = song.durationMs,
                    transitionDirection = direction,
                    transitionVersion = if (prevSong?.id != song.id) it.transitionVersion + 1 else it.transitionVersion,
                    destination = MainDestination.PLAYER
                )
            }
            return
        }

        val player = controller
        val mediaItems = sourceList.map { it.toMediaItem() }
        _uiState.update {
            it.copy(
                isDemoMode = false,
                queue = sourceList,
                currentIndex = index,
                currentSong = song,
                positionMs = 0L,
                durationMs = song.durationMs,
                isPlaying = true,
                transitionDirection = direction,
                transitionVersion = if (prevSong?.id != song.id) it.transitionVersion + 1 else it.transitionVersion,
                destination = MainDestination.PLAYER
            )
        }
        ensureArtworkLoaded(song)

        if (player != null) {
            player.setMediaItems(mediaItems, index, 0L)
            player.prepare()
            player.play()
        }
    }

    fun playAlbum(album: Album) {
        if (album.songs.isEmpty()) return
        playSongFromList(album.songs.first(), album.songs)
    }

    fun playQueueIndex(index: Int) {
        val queue = _uiState.value.queue
        if (index !in queue.indices) return
        val song = queue[index]
        val prevIdx = _uiState.value.currentIndex
        val direction = if (index < prevIdx) -1 else 1

        if (song.isDemo || _uiState.value.isDemoMode) {
            _uiState.update {
                it.copy(
                    currentIndex = index,
                    currentSong = song,
                    positionMs = 0L,
                    durationMs = song.durationMs,
                    isPlaying = true,
                    transitionDirection = direction,
                    transitionVersion = it.transitionVersion + 1
                )
            }
            return
        }

        controller?.let { player ->
            player.seekToDefaultPosition(index)
            player.play()
        }
        _uiState.update {
            it.copy(
                currentIndex = index,
                currentSong = song,
                positionMs = 0L,
                durationMs = song.durationMs,
                isPlaying = true,
                transitionDirection = direction,
                transitionVersion = it.transitionVersion + 1
            )
        }
        ensureArtworkLoaded(song)
    }

    fun removeFromQueue(index: Int) {
        val currentQueue = _uiState.value.queue.toMutableList()
        if (index !in currentQueue.indices || currentQueue.size <= 1) return
        val currentIdx = _uiState.value.currentIndex
        currentQueue.removeAt(index)

        if (!_uiState.value.isDemoMode) {
            controller?.removeMediaItem(index)
        }

        val newIdx = when {
            index < currentIdx -> currentIdx - 1
            index == currentIdx -> currentIdx.coerceAtMost(currentQueue.lastIndex)
            else -> currentIdx
        }
        _uiState.update {
            it.copy(
                queue = currentQueue,
                currentIndex = newIdx,
                currentSong = currentQueue.getOrNull(newIdx)
            )
        }
    }

    fun togglePlayPause() {
        val state = _uiState.value
        val current = state.currentSong ?: return
        if (state.isDemoMode || current.isDemo) {
            _uiState.update { it.copy(isPlaying = !it.isPlaying) }
            return
        }

        val player = controller ?: return
        if (player.mediaItemCount == 0 && state.queue.isNotEmpty()) {
            playSongFromList(current, state.queue)
            return
        }
        if (player.isPlaying) {
            player.pause()
        } else {
            player.play()
        }
    }

    fun skipNext() {
        val state = _uiState.value
        if (state.queue.isEmpty()) return
        if (state.isDemoMode) {
            val nextIdx = if (state.shuffleEnabled && state.queue.size > 1) {
                pickRandomOtherIndex(state.queue.size, state.currentIndex)
            } else {
                (state.currentIndex + 1) % state.queue.size
            }
            val nextSong = state.queue[nextIdx]
            _uiState.update {
                it.copy(
                    currentIndex = nextIdx,
                    currentSong = nextSong,
                    positionMs = 0L,
                    durationMs = nextSong.durationMs,
                    transitionDirection = 1,
                    transitionVersion = it.transitionVersion + 1
                )
            }
            return
        }

        val player = controller ?: return
        pendingTransitionDirection = 1
        if (player.hasNextMediaItem()) {
            player.seekToNextMediaItem()
        } else if (state.queue.isNotEmpty()) {
            player.seekToDefaultPosition(0)
        }
    }

    fun skipPrevious() {
        val state = _uiState.value
        if (state.queue.isEmpty()) return
        // Restart song if > 3 seconds in
        if (state.positionMs > 3_000L) {
            seekTo(0L)
            return
        }
        if (state.isDemoMode) {
            val prevIdx = if (state.currentIndex <= 0) state.queue.lastIndex else state.currentIndex - 1
            val prevSong = state.queue[prevIdx]
            _uiState.update {
                it.copy(
                    currentIndex = prevIdx,
                    currentSong = prevSong,
                    positionMs = 0L,
                    durationMs = prevSong.durationMs,
                    transitionDirection = -1,
                    transitionVersion = it.transitionVersion + 1
                )
            }
            return
        }

        val player = controller ?: return
        pendingTransitionDirection = -1
        if (player.hasPreviousMediaItem()) {
            player.seekToPreviousMediaItem()
        } else {
            player.seekToDefaultPosition(state.queue.lastIndex)
        }
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceIn(0L, _uiState.value.durationMs.coerceAtLeast(1L))
        _uiState.update { it.copy(positionMs = clamped) }
        if (!_uiState.value.isDemoMode) {
            controller?.seekTo(clamped)
        }
    }

    fun toggleShuffle() {
        val next = !_uiState.value.shuffleEnabled
        _uiState.update { it.copy(shuffleEnabled = next) }
        controller?.shuffleModeEnabled = next
    }

    fun cycleRepeatMode() {
        val next = when (_uiState.value.repeatMode) {
            RepeatModeState.OFF -> RepeatModeState.ALL
            RepeatModeState.ALL -> RepeatModeState.ONE
            RepeatModeState.ONE -> RepeatModeState.OFF
        }
        _uiState.update { it.copy(repeatMode = next) }
        controller?.repeatMode = when (next) {
            RepeatModeState.OFF -> Player.REPEAT_MODE_OFF
            RepeatModeState.ALL -> Player.REPEAT_MODE_ALL
            RepeatModeState.ONE -> Player.REPEAT_MODE_ONE
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        _uiState.update { it.copy(playbackSpeed = speed) }
        controller?.setPlaybackParameters(PlaybackParameters(speed))
    }

    fun toggleVinylStyle() {
        val next = if (_uiState.value.vinylStyle == VinylStyle.CLASSIC) {
            VinylStyle.PICTURE
        } else {
            VinylStyle.CLASSIC
        }
        prefs.saveVinylStyle(next)
        _uiState.update { it.copy(vinylStyle = next) }
    }

    fun setEqPreset(preset: EqPreset) {
        prefs.saveEqPreset(preset)
        _uiState.update { it.copy(eqPreset = preset) }
        sendEqPresetToService(preset)
    }

    private fun sendEqPresetToService(preset: EqPreset) {
        val args = Bundle().apply {
            putString(PlaybackService.EXTRA_EQ_PRESET_ID, preset.id)
        }
        controller?.sendCustomCommand(PlaybackService.COMMAND_SET_EQ_PRESET, args)
    }

    fun setSleepTimer(option: SleepTimerOption) {
        sleepTimerJob?.cancel()
        pendingEndOfTrackStop = false

        when (option) {
            SleepTimerOption.OFF -> {
                _uiState.update { it.copy(sleepTimerOption = option, sleepRemainingSec = null) }
            }
            SleepTimerOption.END_OF_TRACK -> {
                pendingEndOfTrackStop = true
                _uiState.update {
                    it.copy(
                        sleepTimerOption = option,
                        sleepRemainingSec = null,
                        statusMessage = "現在の曲が終わったら停止します"
                    )
                }
            }
            else -> {
                val totalSeconds = (option.minutes ?: 15) * 60L
                _uiState.update {
                    it.copy(
                        sleepTimerOption = option,
                        sleepRemainingSec = totalSeconds,
                        statusMessage = "${option.label}後に再生を停止します"
                    )
                }
                sleepTimerJob = viewModelScope.launch {
                    var remaining = totalSeconds
                    while (remaining > 0L && isActive) {
                        delay(1_000L)
                        remaining -= 1L
                        _uiState.update { it.copy(sleepRemainingSec = remaining) }
                    }
                    if (isActive) {
                        controller?.pause()
                        _uiState.update {
                            it.copy(
                                isPlaying = false,
                                sleepTimerOption = SleepTimerOption.OFF,
                                sleepRemainingSec = null,
                                statusMessage = "スリープタイマーで再生を停止しました"
                            )
                        }
                    }
                }
            }
        }
    }

    fun toggleFavorite(songId: Long) {
        val updated = _uiState.value.favoriteIds.toMutableSet()
        if (!updated.add(songId)) updated.remove(songId)
        prefs.saveFavorites(updated)
        _uiState.update { it.copy(favoriteIds = updated) }
    }

    fun createPlaylist(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val newPlaylist = UserPlaylist(
            id = UUID.randomUUID().toString(),
            name = trimmed,
            songIds = emptyList()
        )
        val updated = _uiState.value.playlists + newPlaylist
        prefs.savePlaylists(updated)
        _uiState.update {
            it.copy(
                playlists = updated,
                statusMessage = "プレイリスト「$trimmed」を作成しました"
            )
        }
    }

    fun deletePlaylist(playlistId: String) {
        val updated = _uiState.value.playlists.filterNot { it.id == playlistId }
        prefs.savePlaylists(updated)
        _uiState.update { it.copy(playlists = updated) }
    }

    fun addSongToPlaylist(playlistId: String, songId: Long) {
        val updated = _uiState.value.playlists.map { pl ->
            if (pl.id == playlistId && !pl.songIds.contains(songId)) {
                pl.copy(songIds = pl.songIds + songId)
            } else pl
        }
        prefs.savePlaylists(updated)
        _uiState.update {
            it.copy(
                playlists = updated,
                statusMessage = "プレイリストに追加しました"
            )
        }
    }

    fun removeSongFromPlaylist(playlistId: String, songId: Long) {
        val updated = _uiState.value.playlists.map { pl ->
            if (pl.id == playlistId) {
                pl.copy(songIds = pl.songIds.filterNot { id -> id == songId })
            } else pl
        }
        prefs.savePlaylists(updated)
        _uiState.update { it.copy(playlists = updated) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setSortOrder(order: SortOrder) {
        _uiState.update { it.copy(sortOrder = order) }
    }

    fun navigateTo(destination: MainDestination) {
        _uiState.update { it.copy(destination = destination) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun ensureArtworkLoaded(song: Song) {
        if (song.isDemo) return
        val cached = artworkCache.get(song.id)
        if (cached != null) {
            if (!_uiState.value.artworkMap.containsKey(song.id)) {
                _uiState.update { it.copy(artworkMap = it.artworkMap + (song.id to cached)) }
            }
            return
        }
        if (!loadingArtIds.add(song.id)) return

        viewModelScope.launch {
            val bitmap: Bitmap? = repository.loadAlbumArt(song)
            val imageBitmap = bitmap?.asImageBitmap()
            if (imageBitmap != null) {
                artworkCache.put(song.id, imageBitmap)
            }
            _uiState.update { state ->
                state.copy(artworkMap = state.artworkMap + (song.id to imageBitmap))
            }
            loadingArtIds.remove(song.id)
        }
    }

    private fun preloadInitialArtwork(songs: List<Song>) {
        songs.forEach { ensureArtworkLoaded(it) }
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = viewModelScope.launch {
            while (isActive) {
                val state = _uiState.value
                if (state.isDemoMode && state.isPlaying && state.durationMs > 0L) {
                    val step = (200L * state.playbackSpeed).toLong().coerceAtLeast(100L)
                    val nextPos = state.positionMs + step
                    if (nextPos >= state.durationMs) {
                        if (pendingEndOfTrackStop) {
                            pendingEndOfTrackStop = false
                            _uiState.update {
                                it.copy(
                                    isPlaying = false,
                                    positionMs = 0L,
                                    sleepTimerOption = SleepTimerOption.OFF,
                                    sleepRemainingSec = null,
                                    statusMessage = "スリープタイマーで再生を停止しました"
                                )
                            }
                        } else if (state.repeatMode == RepeatModeState.ONE) {
                            _uiState.update { it.copy(positionMs = 0L) }
                        } else {
                            skipNext()
                        }
                    } else {
                        _uiState.update { it.copy(positionMs = nextPos) }
                    }
                } else if (!state.isDemoMode) {
                    val player = controller
                    if (player != null && player.isPlaying) {
                        _uiState.update {
                            it.copy(
                                positionMs = player.currentPosition.coerceAtLeast(0L),
                                durationMs = player.duration.takeIf { d -> d > 0L } ?: it.durationMs
                            )
                        }
                    }
                }
                delay(200L)
            }
        }
    }

    private fun buildAlbums(songs: List<Song>): List<Album> {
        return songs.groupBy { it.albumId }
            .map { (albumId, albumSongs) ->
                val sorted = albumSongs.sortedWith(
                    compareBy<Song> { if (it.trackNumber <= 0) Int.MAX_VALUE else it.trackNumber }
                        .thenBy { it.title.lowercase() }
                )
                Album(
                    id = albumId,
                    title = sorted.first().album,
                    artist = sorted.first().artist,
                    songs = sorted,
                    isDemo = sorted.first().isDemo,
                    demoPaletteIndex = sorted.first().demoPaletteIndex
                )
            }
            .sortedBy { it.title.lowercase() }
    }

    private fun pickRandomOtherIndex(size: Int, current: Int): Int {
        if (size <= 1) return 0
        var candidate = (0 until size).random()
        if (candidate == current) candidate = (candidate + 1) % size
        return candidate
    }

    private fun Song.toMediaItem(): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setArtworkUri(MusicRepository.albumArtUriFor(albumId))
            .build()
        return MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(contentUri)
            .setMediaMetadata(metadata)
            .build()
    }

    override fun onCleared() {
        progressJob?.cancel()
        sleepTimerJob?.cancel()
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onCleared()
    }
}
