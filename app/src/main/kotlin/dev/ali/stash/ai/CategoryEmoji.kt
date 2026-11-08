package dev.ali.stash.ai

/** Picks a friendly emoji for a new category name; ✨ when nothing fits. */
object CategoryEmoji {
    private val table = listOf(
        listOf("supermarket", "grocer", "market", "foodland", "target") to "🛒",
        listOf("gym", "fitness", "sport", "workout") to "🏋️",
        listOf("coffee", "cafe", "boba", "tea") to "☕",
        listOf("cloth", "shoe", "outfit") to "👕",
        listOf("school", "book", "suppl", "study") to "📚",
        listOf("snack", "candy") to "🍿",
        listOf("music", "spotify", "concert") to "🎧",
        listOf("gift", "present") to "🎁",
        listOf("phone", "data", "mobile") to "📱",
        listOf("subscri", "netflix", "stream") to "📺",
        listOf("fun", "party", "going out", "movie") to "🎉",
        listOf("health", "medic", "pharm") to "💊",
        listOf("hair", "beauty", "skin") to "💇",
        listOf("laundry", "wash") to "🧺",
        listOf("food", "lunch", "dinner", "eat") to "🍔",
        listOf("game", "gaming") to "🎮",
        listOf("travel", "trip", "flight") to "✈️",
        listOf("sav", "laptop") to "💰",
    )

    fun guess(name: String): String {
        val n = name.lowercase()
        return table.firstOrNull { (keys, _) -> keys.any { it in n } }?.second ?: "✨"
    }
}
