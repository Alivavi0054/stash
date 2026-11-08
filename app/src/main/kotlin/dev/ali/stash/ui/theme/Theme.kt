package dev.ali.stash.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Fixed light scheme on purpose: dynamic colour would turn the app grey on Nothing OS.
private val StashScheme = lightColorScheme(
    primary = StashColors.ink,
    onPrimary = StashColors.background,
    primaryContainer = StashColors.family("sunflower").container,
    onPrimaryContainer = StashColors.family("sunflower").text,
    secondary = StashColors.family("tomato").bar,
    onSecondary = Color.White,
    secondaryContainer = StashColors.family("sunflower").container,
    onSecondaryContainer = StashColors.family("sunflower").text,
    tertiary = StashColors.family("mint").bar,
    onTertiary = Color.White,
    tertiaryContainer = StashColors.family("mint").container,
    onTertiaryContainer = StashColors.family("mint").text,
    surfaceTint = StashColors.ink,
    inversePrimary = StashColors.family("sunflower").bar,
    surfaceContainerHighest = StashColors.track,
    surfaceContainerLowest = Color.White,
    outlineVariant = StashColors.track,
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
