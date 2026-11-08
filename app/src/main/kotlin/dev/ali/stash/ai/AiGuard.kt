package dev.ali.stash.ai

/** Rejects model output that could mislead about money. */
object AiGuard {
    private val number = Regex("""\d+(?:[.,]\d+)*""")
    private val sentenceEnd = Regex("""[.!?](\s|$)""")

    fun acceptCategory(raw: String?, names: List<String>): String? {
        val cleaned = raw?.trim()?.trim('"', '\'', '`', '*')?.trimEnd('.', '!', ',', ':', ';')?.trim() ?: return null
        return names.firstOrNull { it.equals(cleaned, ignoreCase = true) }
    }

    fun acceptPhrase(raw: String?, facts: List<String>, maxSentences: Int = 2): Boolean {
        if (raw.isNullOrBlank()) return false
        if (raw.split(sentenceEnd).count { it.isNotBlank() } > maxSentences) return false
        val allowed = facts.flatMap { f -> number.findAll(f).map { it.value } }.toSet()
        return number.findAll(raw).all { it.value in allowed }
    }
}
