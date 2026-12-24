package com.recordmusic.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.recordmusic.app.data.EqPreset
import com.recordmusic.app.data.SleepTimerOption
import com.recordmusic.app.data.Song
import com.recordmusic.app.data.UserPlaylist
import com.recordmusic.app.ui.theme.CreamText
import com.recordmusic.app.ui.theme.MutedCreamText
import com.recordmusic.app.ui.theme.VinylSurface
import com.recordmusic.app.ui.theme.VinylSurfaceVariant
import com.recordmusic.app.ui.theme.WarmGold

@Composable
fun EqualizerDialog(
    currentPreset: EqPreset,
    onSelectPreset: (EqPreset) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VinylSurface,
        title = { Text("イコライザー", color = CreamText) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "レコードらしい温かみのある音色や、好みに合わせた音質を選べます。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedCreamText
                )
                Spacer(modifier = Modifier.height(8.dp))
                EqPreset.entries.forEach { preset ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                onSelectPreset(preset)
                                onDismiss()
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = preset == currentPreset,
                            onClick = {
                                onSelectPreset(preset)
                                onDismiss()
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (preset == currentPreset) WarmGold else CreamText
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("閉じる", color = WarmGold)
            }
        }
    )
}

@Composable
fun SpeedDialog(
    currentSpeed: Float,
    onSelectSpeed: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VinylSurface,
        title = { Text("再生速度（回転スピード）", color = CreamText) },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                speeds.forEach { speed ->
                    FilterChip(
                        selected = kotlin.math.abs(currentSpeed - speed) < 0.01f,
                        onClick = {
                            onSelectSpeed(speed)
                            onDismiss()
                        },
                        label = { Text("${speed}x") }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("閉じる", color = WarmGold)
            }
        }
    )
}

@Composable
fun SleepTimerDialog(
    currentOption: SleepTimerOption,
    remainingSec: Long?,
    onSelectOption: (SleepTimerOption) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VinylSurface,
        title = { Text("スリープタイマー", color = CreamText) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (remainingSec != null && remainingSec > 0L) {
                    Text(
                        text = "残り時間: ${formatSeconds(remainingSec)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = WarmGold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
                SleepTimerOption.entries.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                onSelectOption(option)
                                onDismiss()
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = option == currentOption,
                            onClick = {
                                onSelectOption(option)
                                onDismiss()
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (option == currentOption) WarmGold else CreamText
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("閉じる", color = WarmGold)
            }
        }
    )
}

@Composable
fun CreatePlaylistDialog(
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VinylSurface,
        title = { Text("新しいプレイリスト", color = CreamText) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                label = { Text("プレイリスト名") },
                placeholder = { Text("例：夜に聴くレコード") }
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isNotBlank()) {
                        onCreate(name)
                        onDismiss()
                    }
                }
            ) {
                Text("作成", color = WarmGold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("キャンセル", color = MutedCreamText)
            }
        }
    )
}

@Composable
fun AddToPlaylistDialog(
    song: Song,
    playlists: List<UserPlaylist>,
    onAddToPlaylist: (String) -> Unit,
    onCreateNew: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VinylSurface,
        title = {
            Text(
                text = "「${song.title}」を追加",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = CreamText
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(VinylSurfaceVariant)
                        .clickable {
                            onDismiss()
                            onCreateNew()
                        }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = WarmGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("新しいプレイリストを作成", color = WarmGold)
                }

                if (playlists.isEmpty()) {
                    Text(
                        text = "まだプレイリストがありません。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedCreamText
                    )
                } else {
                    playlists.forEach { playlist ->
                        val alreadyIn = playlist.songIds.contains(song.id)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (!alreadyIn) onAddToPlaylist(playlist.id)
                                    onDismiss()
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(playlist.name, color = CreamText)
                                Text(
                                    "${playlist.songIds.size}曲",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedCreamText
                                )
                            }
                            if (alreadyIn) {
                                Icon(Icons.Rounded.Check, contentDescription = "追加済み", tint = WarmGold)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("閉じる", color = WarmGold)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueBottomSheet(
    queue: List<Song>,
    currentIndex: Int,
    onSelectIndex: (Int) -> Unit,
    onRemoveIndex: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = VinylSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = "再生キュー（${queue.size}曲）",
                style = MaterialTheme.typography.titleLarge,
                color = CreamText,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                itemsIndexed(queue, key = { idx, s -> "${s.id}_$idx" }) { index, song ->
                    val isCurrent = index == currentIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isCurrent) VinylSurfaceVariant else VinylSurface)
                            .clickable {
                                onSelectIndex(index)
                                onDismiss()
                            }
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = if (isCurrent) WarmGold else MutedCreamText
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = song.title,
                                color = if (isCurrent) WarmGold else CreamText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${song.artist} ・ ${formatDurationMs(song.durationMs)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedCreamText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (queue.size > 1) {
                            IconButton(onClick = { onRemoveIndex(index) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "キューから削除",
                                    tint = MutedCreamText
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
