package dev.ali.stash.ai

/** On-device model. Only suggests categories and rewrites wording; money is always computed in Kotlin. */
interface Assistant {
    val isReady: Boolean
    suspend fun suggestCategory(merchant: String, categoryNames: List<String>): String?
    suspend fun phrase(prompt: String): String?
}
