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
}
