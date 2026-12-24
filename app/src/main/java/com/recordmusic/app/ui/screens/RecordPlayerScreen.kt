package com.recordmusic.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.recordmusic.app.data.EqPreset
import com.recordmusic.app.data.SleepTimerOption
import com.recordmusic.app.data.VinylStyle
import com.recordmusic.app.ui.components.AddToPlaylistDialog
import com.recordmusic.app.ui.components.CreatePlaylistDialog
import com.recordmusic.app.ui.components.EqualizerDialog
import com.recordmusic.app.ui.components.QueueBottomSheet
import com.recordmusic.app.ui.components.SeekBarSection
import com.recordmusic.app.ui.components.SleepTimerDialog
import com.recordmusic.app.ui.components.SpeedDialog
import com.recordmusic.app.ui.components.TransportControls
import com.recordmusic.app.ui.components.TurntableView
import com.recordmusic.app.ui.components.UtilityControlRow
import com.recordmusic.app.ui.theme.AccentCrimson
import com.recordmusic.app.ui.theme.CreamText
import com.recordmusic.app.ui.theme.MutedCreamText
import com.recordmusic.app.ui.theme.SubtleText
import com.recordmusic.app.ui.theme.VinylBackground
import com.recordmusic.app.ui.theme.VinylBorder
import com.recordmusic.app.ui.theme.VinylSurfaceVariant
import com.recordmusic.app.ui.theme.WarmGold
import com.recordmusic.app.viewmodel.MusicUiState

@Composable
fun RecordPlayerScreen(
    state: MusicUiState,
    onRequestPermission: () -> Unit,
    onScanMusic: () -> Unit,
    onActivateDemo: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onToggleVinylStyle: () -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onSelectEqPreset: (EqPreset) -> Unit,
    onSelectSleepTimer: (SleepTimerOption) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onAddSongToPlaylist: (String, Long) -> Unit,
    onSelectQueueIndex: (Int) -> Unit,
    onRemoveQueueIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var showEqDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showAddPlaylistDialog by remember { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }

    val song = state.currentSong
    val artwork = song?.let { state.artworkMap[it.id] }
    val progress = if (state.durationMs > 0L) {
        (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Album,
                    contentDescription = null,
                    tint = WarmGold,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "RecordMusic",
                        style = MaterialTheme.typography.titleLarge,
                        color = CreamText
                    )
                    if (state.isDemoMode) {
                        Text(
                            text = "デモ盤プレビュー中（無音）",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmGold
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                // Switch between classic center-jacket vinyl & full picture disc
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(VinylSurfaceVariant)
                        .border(1.dp, VinylBorder, RoundedCornerShape(20.dp))
                        .clickable { onToggleVinylStyle() }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Style,
                        contentDescription = "盤面スタイル切替",
                        tint = WarmGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (state.vinylStyle == VinylStyle.CLASSIC) "クラシック" else "ピクチャー",
                        style = MaterialTheme.typography.labelSmall,
                        color = CreamText
                    )
                }

                if (state.hasAudioPermission) {
                    IconButton(onClick = onScanMusic) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "音楽を再読み込み",
                            tint = MutedCreamText
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Main turntable with animated vinyl & tonearm
        TurntableView(
            song = song,
            artwork = artwork,
            isPlaying = state.isPlaying,
            progress = progress,
            playbackSpeed = state.playbackSpeed,
            vinylStyle = state.vinylStyle,
            transitionDirection = state.transitionDirection,
            transitionVersion = state.transitionVersion,
            onSwipeNext = onSkipNext,
            onSwipePrevious = onSkipPrevious,
            modifier = Modifier
                .fillMaxWidth()
                .height(332.dp)
        )

        if (song == null) {
            Spacer(modifier = Modifier.height(16.dp))
            EmptyPlayerCard(
                hasPermission = state.hasAudioPermission,
                isLoading = state.isLoading,
                onRequestPermission = onRequestPermission,
                onScanMusic = onScanMusic,
                onActivateDemo = onActivateDemo
            )
        } else {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "← レコードを左右にスワイプして切替 →",
                style = MaterialTheme.typography.labelSmall,
                color = SubtleText
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Track info + Favorite
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = CreamText,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee()
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${song.artist} ・ ${song.album}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedCreamText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val isFav = state.favoriteIds.contains(song.id)
                IconButton(onClick = { onToggleFavorite(song.id) }) {
                    Icon(
                        imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isFav) "お気に入り解除" else "お気に入り登録",
                        tint = if (isFav) AccentCrimson else MutedCreamText,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Seek bar
            SeekBarSection(
                positionMs = state.positionMs,
                durationMs = state.durationMs,
                onSeekTo = onSeekTo
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Playback controls
            TransportControls(
                isPlaying = state.isPlaying,
                shuffleEnabled = state.shuffleEnabled,
                repeatMode = state.repeatMode,
                onToggleShuffle = onToggleShuffle,
                onSkipPrevious = onSkipPrevious,
                onTogglePlayPause = onTogglePlayPause,
                onSkipNext = onSkipNext,
                onCycleRepeat = onCycleRepeat
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Utility strip (speed, EQ, timer, playlist add, queue)
            UtilityControlRow(
                playbackSpeed = state.playbackSpeed,
                eqPreset = state.eqPreset,
                sleepTimerOption = state.sleepTimerOption,
                sleepRemainingSec = state.sleepRemainingSec,
                onOpenSpeed = { showSpeedDialog = true },
                onOpenEqualizer = { showEqDialog = true },
                onOpenSleepTimer = { showSleepDialog = true },
                onOpenAddToPlaylist = { showAddPlaylistDialog = true },
                onOpenQueue = { showQueueSheet = true }
            )

            if (state.isDemoMode && !state.hasAudioPermission) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(onClick = onRequestPermission) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("端末内の音楽を読み込む")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showEqDialog) {
        EqualizerDialog(
            currentPreset = state.eqPreset,
            onSelectPreset = onSelectEqPreset,
            onDismiss = { showEqDialog = false }
        )
    }
    if (showSpeedDialog) {
        SpeedDialog(
            currentSpeed = state.playbackSpeed,
            onSelectSpeed = onSelectSpeed,
            onDismiss = { showSpeedDialog = false }
        )
    }
    if (showSleepDialog) {
        SleepTimerDialog(
            currentOption = state.sleepTimerOption,
            remainingSec = state.sleepRemainingSec,
            onSelectOption = onSelectSleepTimer,
            onDismiss = { showSleepDialog = false }
        )
    }
    if (showAddPlaylistDialog && song != null) {
        AddToPlaylistDialog(
            song = song,
            playlists = state.playlists,
            onAddToPlaylist = { playlistId -> onAddSongToPlaylist(playlistId, song.id) },
            onCreateNew = { showCreatePlaylistDialog = true },
            onDismiss = { showAddPlaylistDialog = false }
        )
    }
    if (showCreatePlaylistDialog) {
        CreatePlaylistDialog(
            onCreate = onCreatePlaylist,
            onDismiss = { showCreatePlaylistDialog = false }
        )
    }
    if (showQueueSheet) {
        QueueBottomSheet(
            queue = state.queue,
            currentIndex = state.currentIndex,
            onSelectIndex = onSelectQueueIndex,
            onRemoveIndex = onRemoveQueueIndex,
            onDismiss = { showQueueSheet = false }
        )
    }
}

@Composable
private fun EmptyPlayerCard(
    hasPermission: Boolean,
    isLoading: Boolean,
    onRequestPermission: () -> Unit,
    onScanMusic: () -> Unit,
    onActivateDemo: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(VinylSurfaceVariant)
            .border(1.dp, VinylBorder, RoundedCornerShape(20.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = when {
                isLoading -> "音楽ファイルを読み込み中です…"
                !hasPermission -> "端末内の音楽をレコードで再生"
                else -> "音楽ファイルが見つかりませんでした"
            },
            style = MaterialTheme.typography.titleMedium,
            color = CreamText,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = when {
                !hasPermission -> "ストレージ内の音楽を読み込む権限を許可すると、アルバムジャケット付きで再生できます。"
                else -> "Musicフォルダ等にMP3やFLACを追加して再読み込みしてください。すぐに動きを試したい場合はデモ盤も利用できます。"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MutedCreamText,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!hasPermission) {
                Button(
                    onClick = onRequestPermission,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WarmGold,
                        contentColor = VinylBackground
                    )
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("音楽を許可")
                }
            } else {
                Button(
                    onClick = onScanMusic,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WarmGold,
                        contentColor = VinylBackground
                    )
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("再スキャン")
                }
            }

            OutlinedButton(onClick = onActivateDemo) {
                Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("デモ盤を試す")
            }
        }
    }
}
