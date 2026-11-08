package dev.ali.stash.ai

import dev.ali.stash.data.StashData
import dev.ali.stash.wallet.normalizeMerchant
import kotlinx.coroutines.flow.first

/** Shop rule first, then the on-device model, else null (the owner picks). */
class Categorizer(private val repo: StashData, private val assistant: Assistant) {
    suspend fun categorize(merchant: String): Long? {
        repo.shopRule(normalizeMerchant(merchant))?.let { return it }
        if (!assistant.isReady) return null
        val cats = repo.categories().first()
        val names = cats.map { it.name }
        val name = AiGuard.acceptCategory(assistant.suggestCategory(merchant, names), names) ?: return null
        return cats.first { it.name == name }.id
    }
}
