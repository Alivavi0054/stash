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
    ThemeMode.DARK, ThemeMode.NOTHING -> true
}

fun paletteFor(mode: ThemeMode, systemDark: Boolean): StashPalette = when {
    mode == ThemeMode.NOTHING -> StashPalettes.Nothing
    useDarkTheme(mode, systemDark) -> StashPalettes.Dark
    else -> StashPalettes.Light
}

// Fixed schemes on purpose: dynamic colour would turn the app grey on Nothing OS.
private fun schemeFor(p: StashPalette, dark: Boolean) = schemeBase(p, dark).let { s ->
    // Nothing cards are already #141414, so tonal buttons need the lighter track grey to stay visible.
    if (p.nothing) s.copy(primaryContainer = p.track, secondaryContainer = p.track, tertiaryContainer = p.track, onSecondaryContainer = p.ink, onPrimaryContainer = p.ink) else s
}

private fun schemeBase(p: StashPalette, dark: Boolean) = (if (dark) darkColorScheme() else lightColorScheme()).copy(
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
fun StashTheme(palette: StashPalette = StashPalettes.Light, content: @Composable () -> Unit) {
    val dark = palette != StashPalettes.Light
    CompositionLocalProvider(LocalStashPalette provides palette) {
        MaterialTheme(
            colorScheme = schemeFor(palette, dark),
            typography = if (palette.nothing) NothingTypography else Typography,
            shapes = StashShapes,
            content = content,
        )
    }
}
