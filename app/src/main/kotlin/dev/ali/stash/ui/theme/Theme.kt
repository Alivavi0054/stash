package dev.ali.stash.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Fixed light scheme on purpose: dynamic colour would turn the app grey on Nothing OS.
private val StashScheme = lightColorScheme(
    primary = StashColors.ink,
    onPrimary = StashColors.background,
    secondary = StashColors.family("tomato").bar,
    onSecondary = Color.White,
    background = StashColors.background,
    onBackground = StashColors.ink,
    surface = StashColors.background,
    onSurface = StashColors.ink,
    surfaceVariant = StashColors.track,
    onSurfaceVariant = StashColors.muted,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    outline = StashColors.muted,
)

@Composable
fun StashTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = StashScheme, typography = Typography, shapes = StashShapes, content = content)
}
