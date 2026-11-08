package dev.ali.stash.ui.theme

import androidx.compose.ui.graphics.Color

data class ColorFamily(val container: Color, val bar: Color, val text: Color)

object StashColors {
    val background = Color(0xFFFFF8F0)
    val ink = Color(0xFF1F1A17)
    val muted = Color(0xFF6B5E55)
    val track = Color(0xFFF1E6DA)
    val jarEmpty = Color(0xFF3A322D)

    private val families = mapOf(
        "tomato" to ColorFamily(Color(0xFFFFD9CF), Color(0xFFFF6B4A), Color(0xFF7A2410)),
        "sunflower" to ColorFamily(Color(0xFFFFE9A8), Color(0xFFF2A900), Color(0xFF5C4100)),
        "mint" to ColorFamily(Color(0xFFC9F2E4), Color(0xFF22B58C), Color(0xFF08523F)),
        "sky" to ColorFamily(Color(0xFFD6E6FF), Color(0xFF3D7BFF), Color(0xFF123B8F)),
        "coral" to ColorFamily(Color(0xFFFFE0D6), Color(0xFFF07B5A), Color(0xFF7A3320)),
        "teal" to ColorFamily(Color(0xFFCDEFEF), Color(0xFF1FA3A3), Color(0xFF0B4F4F)),
    )

    val familyKeys: List<String> = families.keys.toList()

    fun family(key: String): ColorFamily = families[key] ?: families.getValue("sky")
}
