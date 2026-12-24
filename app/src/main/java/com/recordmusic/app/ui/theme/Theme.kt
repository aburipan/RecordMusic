package com.recordmusic.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val RecordColorScheme = darkColorScheme(
    primary = WarmGold,
    onPrimary = VinylBackground,
    secondary = WarmAmber,
    onSecondary = CreamText,
    tertiary = AccentTeal,
    background = VinylBackground,
    onBackground = CreamText,
    surface = VinylSurface,
    onSurface = CreamText,
    surfaceVariant = VinylSurfaceVariant,
    onSurfaceVariant = MutedCreamText,
    outline = VinylBorder,
    error = AccentCrimson
)

@Composable
fun RecordMusicTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = RecordColorScheme,
        typography = RecordTypography,
        content = content
    )
}
