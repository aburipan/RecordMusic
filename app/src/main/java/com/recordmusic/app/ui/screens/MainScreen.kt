package com.recordmusic.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.recordmusic.app.data.MainDestination
import com.recordmusic.app.ui.components.MiniPlayerBar
import com.recordmusic.app.ui.theme.CreamText
import com.recordmusic.app.ui.theme.MutedCreamText
import com.recordmusic.app.ui.theme.VinylBackground
import com.recordmusic.app.ui.theme.VinylSurface
import com.recordmusic.app.ui.theme.VinylSurfaceVariant
import com.recordmusic.app.ui.theme.WarmGold
import com.recordmusic.app.viewmodel.MusicViewModel

@Composable
fun MainScreen(viewModel: MusicViewModel) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val permissionsToRequest = remember {
        buildList {
            add(audioPermission)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val audioGranted = results[audioPermission] == true ||
            ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        viewModel.onPermissionResult(audioGranted)
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        viewModel.onPermissionResult(granted)
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    val requestPermissionAction = { permissionLauncher.launch(permissionsToRequest) }

    Scaffold(
        containerColor = VinylBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            Column {
                val activeSong = state.currentSong
                if (state.destination != MainDestination.PLAYER && activeSong != null) {
                    val progress = if (state.durationMs > 0L) {
                        (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    MiniPlayerBar(
                        song = activeSong,
                        artwork = state.artworkMap[activeSong.id],
                        isPlaying = state.isPlaying,
                        progress = progress,
                        onOpenPlayer = { viewModel.navigateTo(MainDestination.PLAYER) },
                        onTogglePlayPause = viewModel::togglePlayPause,
                        onSkipNext = viewModel::skipNext
                    )
                }

                NavigationBar(containerColor = VinylSurface) {
                    MainDestination.entries.forEach { dest ->
                        val selected = state.destination == dest
                        val icon = when (dest) {
                            MainDestination.PLAYER -> Icons.Rounded.Album
                            MainDestination.SONGS -> Icons.Rounded.MusicNote
                            MainDestination.ALBUMS -> Icons.Rounded.LibraryMusic
                            MainDestination.PLAYLISTS -> Icons.AutoMirrored.Rounded.QueueMusic
                        }
                        NavigationBarItem(
                            selected = selected,
                            onClick = { viewModel.navigateTo(dest) },
                            icon = { Icon(icon, contentDescription = dest.label) },
                            label = { Text(dest.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = WarmGold,
                                selectedTextColor = WarmGold,
                                indicatorColor = VinylSurfaceVariant,
                                unselectedIconColor = MutedCreamText,
                                unselectedTextColor = CreamText.copy(alpha = 0.65f)
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(VinylSurface, VinylBackground, VinylBackground)
                    )
                )
                .padding(innerPadding)
        ) {
            Crossfade(
                targetState = state.destination,
                animationSpec = tween(220),
                label = "mainTabs"
            ) { destination ->
                when (destination) {
                    MainDestination.PLAYER -> RecordPlayerScreen(
                        state = state,
                        onRequestPermission = requestPermissionAction,
                        onScanMusic = viewModel::scanDeviceMusic,
                        onActivateDemo = viewModel::activateDemoMode,
                        onTogglePlayPause = viewModel::togglePlayPause,
                        onSkipNext = viewModel::skipNext,
                        onSkipPrevious = viewModel::skipPrevious,
                        onSeekTo = viewModel::seekTo,
                        onToggleShuffle = viewModel::toggleShuffle,
                        onCycleRepeat = viewModel::cycleRepeatMode,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onToggleVinylStyle = viewModel::toggleVinylStyle,
                        onSelectSpeed = viewModel::setPlaybackSpeed,
                        onSelectEqPreset = viewModel::setEqPreset,
                        onSelectSleepTimer = viewModel::setSleepTimer,
                        onCreatePlaylist = viewModel::createPlaylist,
                        onAddSongToPlaylist = viewModel::addSongToPlaylist,
                        onSelectQueueIndex = viewModel::playQueueIndex,
                        onRemoveQueueIndex = viewModel::removeFromQueue
                    )
                    MainDestination.SONGS -> SongsLibraryScreen(
                        state = state,
                        onSearchChange = viewModel::updateSearchQuery,
                        onSortChange = viewModel::setSortOrder,
                        onPlaySong = viewModel::playSongFromList,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onAddSongToPlaylist = viewModel::addSongToPlaylist,
                        onCreatePlaylist = viewModel::createPlaylist,
                        onRequestArtwork = viewModel::ensureArtworkLoaded
                    )
                    MainDestination.ALBUMS -> AlbumsLibraryScreen(
                        state = state,
                        onPlayAlbum = viewModel::playAlbum,
                        onPlaySong = viewModel::playSongFromList,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onRequestArtwork = viewModel::ensureArtworkLoaded
                    )
                    MainDestination.PLAYLISTS -> PlaylistsLibraryScreen(
                        state = state,
                        onCreatePlaylist = viewModel::createPlaylist,
                        onDeletePlaylist = viewModel::deletePlaylist,
                        onRemoveSongFromPlaylist = viewModel::removeSongFromPlaylist,
                        onPlaySong = viewModel::playSongFromList,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onRequestArtwork = viewModel::ensureArtworkLoaded
                    )
                }
            }
        }
    }
}
