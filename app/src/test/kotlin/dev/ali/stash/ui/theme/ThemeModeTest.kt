package dev.ali.stash.ui.theme

import dev.ali.stash.data.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeModeTest {
    @Test fun systemFollowsThePhone() {
        assertEquals(true, useDarkTheme(ThemeMode.SYSTEM, systemDark = true))
        assertEquals(false, useDarkTheme(ThemeMode.SYSTEM, systemDark = false))
    }

    @Test fun explicitChoiceWins() {
        assertEquals(true, useDarkTheme(ThemeMode.DARK, systemDark = false))
        assertEquals(false, useDarkTheme(ThemeMode.LIGHT, systemDark = true))
    }

    @Test fun everyFamilyHasADarkVersion() {
        StashPalettes.Light.families.keys.forEach { assertEquals(it, true, StashPalettes.Dark.families.containsKey(it)) }
    }

    @Test fun paletteForEachChoice() {
        assertEquals(StashPalettes.Light, paletteFor(ThemeMode.LIGHT, systemDark = true))
        assertEquals(StashPalettes.Dark, paletteFor(ThemeMode.DARK, systemDark = false))
        assertEquals(StashPalettes.Dark, paletteFor(ThemeMode.SYSTEM, systemDark = true))
        assertEquals(StashPalettes.Nothing, paletteFor(ThemeMode.NOTHING, systemDark = false))
    }

    @Test fun nothingIsMonochromeWithOneRedAccent() {
        val n = StashPalettes.Nothing
        assertEquals(true, n.nothing)
        assertEquals(androidx.compose.ui.graphics.Color.Black, n.background)
        n.families.values.forEach { assertEquals(androidx.compose.ui.graphics.Color.White, it.bar) }
        assertEquals(androidx.compose.ui.graphics.Color(0xFFD71921), n.accent)
        assertEquals(true, useDarkTheme(ThemeMode.NOTHING, systemDark = false))
    }
}
