package dev.ali.stash.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class ColorFamily(val container: Color, val bar: Color, val text: Color)

data class StashPalette(
    val background: Color,
    val card: Color,
    val ink: Color,
    val muted: Color,
    val track: Color,
    val jarEmpty: Color,
    val onInkMuted: Color,
    val families: Map<String, ColorFamily>,
    /** The one strong colour: + button, over-budget warnings. */
    val accent: Color = Color(0xFFFF6B4A),
    /** Nothing style: dot-matrix numbers, dotted bars, spaced capital labels, grey emoji. */
    val nothing: Boolean = false,
)

object StashPalettes {
    val Light = StashPalette(
        background = Color(0xFFFFF8F0),
        card = Color.White,
        ink = Color(0xFF1F1A17),
        muted = Color(0xFF6B5E55),
        track = Color(0xFFF1E6DA),
        jarEmpty = Color(0xFF3A322D),
        onInkMuted = Color(0xFFCFC3B8),
        families = mapOf(
            "tomato" to ColorFamily(Color(0xFFFFD9CF), Color(0xFFFF6B4A), Color(0xFF7A2410)),
            "sunflower" to ColorFamily(Color(0xFFFFE9A8), Color(0xFFF2A900), Color(0xFF5C4100)),
            "mint" to ColorFamily(Color(0xFFC9F2E4), Color(0xFF22B58C), Color(0xFF08523F)),
            "sky" to ColorFamily(Color(0xFFD6E6FF), Color(0xFF3D7BFF), Color(0xFF123B8F)),
            "coral" to ColorFamily(Color(0xFFFFE0D6), Color(0xFFF07B5A), Color(0xFF7A3320)),
            "teal" to ColorFamily(Color(0xFFCDEFEF), Color(0xFF1FA3A3), Color(0xFF0B4F4F)),
        ),
    )

    val Nothing: StashPalette get() = NothingPalette

    /** Near-black like Nothing OS; category colours become dark tints with bright bars. */
    val Dark = StashPalette(
        background = Color(0xFF0B0B0C),
        card = Color(0xFF1C1C1E),
        ink = Color(0xFFF2F2F2),
        muted = Color(0xFF9A9A9F),
        track = Color(0xFF2C2C2E),
        jarEmpty = Color(0xFFD0D0D0),
        onInkMuted = Color(0xFF5A5A5E),
        families = mapOf(
            "tomato" to ColorFamily(Color(0xFF3B1D17), Color(0xFFFF6B4A), Color(0xFFFFB4A1)),
            "sunflower" to ColorFamily(Color(0xFF3A2E0A), Color(0xFFF2A900), Color(0xFFFFD970)),
            "mint" to ColorFamily(Color(0xFF0F3328), Color(0xFF22B58C), Color(0xFF8EE6C8)),
            "sky" to ColorFamily(Color(0xFF142846), Color(0xFF3D7BFF), Color(0xFFA9C7FF)),
            "coral" to ColorFamily(Color(0xFF3B2219), Color(0xFFF07B5A), Color(0xFFFFB59C)),
            "teal" to ColorFamily(Color(0xFF0F3333), Color(0xFF1FA3A3), Color(0xFF8FE0E0)),
        ),
    )
}

/** Nothing OS look: pure black, monochrome cards, white dots, one red accent. */
private val nothingCard = ColorFamily(Color(0xFF141414), Color.White, Color.White)

val NothingPalette = StashPalette(
    background = Color.Black,
    card = Color(0xFF141414),
    ink = Color.White,
    muted = Color(0xFF8E8E8E),
    track = Color(0xFF2A2A2A),
    jarEmpty = Color(0xFF333333),
    onInkMuted = Color(0xFF6E6E6E),
    families = StashPalettes.Light.families.mapValues { nothingCard },
    accent = Color(0xFFD71921),
    nothing = true,
)

val LocalStashPalette = staticCompositionLocalOf { StashPalettes.Light }

/** The current palette's colours; switches with the light/dark theme. */
object StashColors {
    val familyKeys: List<String> = StashPalettes.Light.families.keys.toList()

    val background: Color @Composable @ReadOnlyComposable get() = LocalStashPalette.current.background
    val card: Color @Composable @ReadOnlyComposable get() = LocalStashPalette.current.card
    val ink: Color @Composable @ReadOnlyComposable get() = LocalStashPalette.current.ink
    val muted: Color @Composable @ReadOnlyComposable get() = LocalStashPalette.current.muted
    val track: Color @Composable @ReadOnlyComposable get() = LocalStashPalette.current.track
    val jarEmpty: Color @Composable @ReadOnlyComposable get() = LocalStashPalette.current.jarEmpty
    val onInkMuted: Color @Composable @ReadOnlyComposable get() = LocalStashPalette.current.onInkMuted
    val accent: Color @Composable @ReadOnlyComposable get() = LocalStashPalette.current.accent
    val isNothing: Boolean @Composable @ReadOnlyComposable get() = LocalStashPalette.current.nothing

    @Composable @ReadOnlyComposable
    fun family(key: String): ColorFamily = LocalStashPalette.current.families.let { it[key] ?: it.getValue("sky") }
}
