package com.recordmusic.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.recordmusic.app.data.EqPreset
import com.recordmusic.app.data.RepeatModeState
import com.recordmusic.app.data.SleepTimerOption
import com.recordmusic.app.ui.theme.CreamText
import com.recordmusic.app.ui.theme.MutedCreamText
import com.recordmusic.app.ui.theme.SubtleText
import com.recordmusic.app.ui.theme.VinylBackground
import com.recordmusic.app.ui.theme.VinylBorder
import com.recordmusic.app.ui.theme.VinylSurfaceVariant
import com.recordmusic.app.ui.theme.WarmAmber
import com.recordmusic.app.ui.theme.WarmGold

@Composable
fun SeekBarSection(
    positionMs: Long,
    durationMs: Long,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val safeDuration = durationMs.coerceAtLeast(1L)
    var isDragging by remember { mutableStateOf(false) }
    var dragRatio by remember { mutableFloatStateOf(0f) }

    val displayRatio = if (isDragging) {
        dragRatio
    } else {
        (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    }
    val displayPosMs = (displayRatio * safeDuration).toLong()

    Column(modifier = modifier.fillMaxWidth()) {
        Slider(
            value = displayRatio,
            onValueChange = {
                isDragging = true
                dragRatio = it
            },
            onValueChangeFinished = {
                isDragging = false
                onSeekTo((dragRatio * safeDuration).toLong())
            },
            colors = SliderDefaults.colors(
                thumbColor = WarmGold,
                activeTrackColor = WarmGold,
                inactiveTrackColor = VinylBorder
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatDurationMs(displayPosMs),
                style = MaterialTheme.typography.labelMedium,
                color = MutedCreamText
            )
            Text(
                text = formatDurationMs(durationMs),
                style = MaterialTheme.typography.labelMedium,
                color = SubtleText
            )
        }
    }
}

@Composable
fun TransportControls(
    isPlaying: Boolean,
    shuffleEnabled: Boolean,
    repeatMode: RepeatModeState,
    onToggleShuffle: () -> Unit,
    onSkipPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onCycleRepeat: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        IconButton(onClick = onToggleShuffle) {
            Icon(
                imageVector = Icons.Rounded.Shuffle,
                contentDescription = "シャッフル",
                tint = if (shuffleEnabled) WarmGold else MutedCreamText,
                modifier = Modifier.size(24.dp)
            )
        }

        IconButton(
            onClick = onSkipPrevious,
            modifier = Modifier.size(52.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = "前の曲",
                tint = CreamText,
                modifier = Modifier.size(36.dp)
            )
        }

        // Tactile warm brass play/pause dial button
        Box(
            modifier = Modifier
                .size(72.dp)
                .shadow(12.dp, CircleShape, ambientColor = WarmAmber, spotColor = WarmGold)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFFF0C27C), WarmGold, WarmAmber)
                    )
                )
                .clickable { onTogglePlayPause() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "一時停止" else "再生",
                tint = VinylBackground,
                modifier = Modifier.size(38.dp)
            )
        }

        IconButton(
            onClick = onSkipNext,
            modifier = Modifier.size(52.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = "次の曲",
                tint = CreamText,
                modifier = Modifier.size(36.dp)
            )
        }

        IconButton(onClick = onCycleRepeat) {
            val icon = if (repeatMode == RepeatModeState.ONE) {
                Icons.Rounded.RepeatOne
            } else {
                Icons.Rounded.Repeat
            }
            val tint = if (repeatMode == RepeatModeState.OFF) MutedCreamText else WarmGold
            Icon(
                imageVector = icon,
                contentDescription = repeatMode.label,
                tint = tint,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun UtilityControlRow(
    playbackSpeed: Float,
    eqPreset: EqPreset,
    sleepTimerOption: SleepTimerOption,
    sleepRemainingSec: Long?,
    onOpenSpeed: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenAddToPlaylist: () -> Unit,
    onOpenQueue: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(VinylSurfaceVariant.copy(alpha = 0.72f))
            .border(1.dp, VinylBorder, RoundedCornerShape(16.dp))
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val speedActive = kotlin.math.abs(playbackSpeed - 1.0f) > 0.01f
        UtilityPillButton(
            icon = Icons.Rounded.Speed,
            label = if (speedActive) "${playbackSpeed}x" else "速度",
            active = speedActive,
            onClick = onOpenSpeed
        )
        UtilityPillButton(
            icon = Icons.Rounded.Equalizer,
            label = if (eqPreset == EqPreset.FLAT) "EQ" else "EQ・音質",
            active = eqPreset != EqPreset.FLAT,
            onClick = onOpenEqualizer
        )
        val timerActive = sleepTimerOption != SleepTimerOption.OFF
        val timerLabel = when {
            sleepRemainingSec != null && sleepRemainingSec > 0L -> "${(sleepRemainingSec + 59) / 60}分"
            sleepTimerOption == SleepTimerOption.END_OF_TRACK -> "曲終了"
            else -> "タイマー"
        }
        UtilityPillButton(
            icon = Icons.Rounded.Timer,
            label = timerLabel,
            active = timerActive,
            onClick = onOpenSleepTimer
        )
        UtilityPillButton(
            icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
            label = "追加",
            active = false,
            onClick = onOpenAddToPlaylist
        )
        UtilityPillButton(
            icon = Icons.AutoMirrored.Rounded.QueueMusic,
            label = "キュー",
            active = false,
            onClick = onOpenQueue
        )
    }
}

@Composable
private fun UtilityPillButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) WarmGold else MutedCreamText,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) WarmGold else MutedCreamText,
            maxLines = 1
        )
    }
}
