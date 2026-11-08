package dev.ali.stash.ai

/** What common category names mean, so the model sorts things the way the owner does. */
object CategoryHints {
    private val table = listOf(
        listOf("supermarket", "grocer") to "groceries and snacks from stores like Foodland and Target",
        listOf("food", "restaurant", "eating out") to "restaurants, fast food like McDonald's, cafes, eating out",
        listOf("game") to "video games, Steam, in-game purchases",
        listOf("transport", "travel") to "buses, rides, gas",
        listOf("other") to "anything that doesn't fit the other categories",
    )

    fun hint(name: String): String? {
        val n = name.lowercase()
        return table.firstOrNull { (keys, _) -> keys.any { it in n } }?.second
    }

    fun describe(names: List<String>): String = names.joinToString("; ") { n -> hint(n)?.let { "$n ($it)" } ?: n }
}
