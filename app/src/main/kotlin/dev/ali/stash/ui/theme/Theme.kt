package dev.ali.stash.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import dev.ali.stash.data.ThemeMode

fun useDarkTheme(mode: ThemeMode, systemDark: Boolean): Boolean = when (mode) {
    ThemeMode.SYSTEM -> systemDark
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

// Fixed schemes on purpose: dynamic colour would turn the app grey on Nothing OS.
private fun schemeFor(p: StashPalette, dark: Boolean) = (if (dark) darkColorScheme() else lightColorScheme()).copy(
    primary = p.ink,
    onPrimary = p.background,
    primaryContainer = p.families.getValue("sunflower").container,
    onPrimaryContainer = p.families.getValue("sunflower").text,
    secondary = p.families.getValue("tomato").bar,
    onSecondary = Color.White,
    secondaryContainer = p.families.getValue("sunflower").container,
    onSecondaryContainer = p.families.getValue("sunflower").text,
    tertiary = p.families.getValue("mint").bar,
    onTertiary = Color.White,
    tertiaryContainer = p.families.getValue("mint").container,
    onTertiaryContainer = p.families.getValue("mint").text,
    background = p.background,
    onBackground = p.ink,
    surface = p.background,
    onSurface = p.ink,
    surfaceVariant = p.track,
    onSurfaceVariant = p.muted,
    surfaceTint = p.ink,
    inversePrimary = p.families.getValue("sunflower").bar,
    surfaceContainerLowest = p.card,
    surfaceContainerLow = p.card,
    surfaceContainer = p.card,
    surfaceContainerHigh = p.card,
    surfaceContainerHighest = p.track,
    outline = p.muted,
    outlineVariant = p.track,
)

@Composable
fun StashTheme(dark: Boolean = false, content: @Composable () -> Unit) {
    val palette = if (dark) StashPalettes.Dark else StashPalettes.Light
    CompositionLocalProvider(LocalStashPalette provides palette) {
        MaterialTheme(colorScheme = schemeFor(palette, dark), typography = Typography, shapes = StashShapes, content = content)
    }
}
