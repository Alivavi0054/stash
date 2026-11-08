package dev.ali.stash.ai

import dev.ali.stash.FakeStashData
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FakeAssistant(override var isReady: Boolean = true, var category: String? = null, var next: String? = null) : Assistant {
    var calls = 0
    override suspend fun suggestCategory(merchant: String, categoryNames: List<String>): String? { calls++; return category }
    override suspend fun phrase(prompt: String): String? { calls++; return next }
}

class CategorizerTest {
    private val repo = FakeStashData()

    @Test fun ruleWinsWithoutCallingAi() = runTest {
        repo.rules["bolt"] = 4L
        val ai = FakeAssistant(category = "Food")
        assertEquals(4L, Categorizer(repo, ai).categorize("BOLT #12"))
        assertEquals(0, ai.calls)
    }

    @Test fun aiSuggestionMapsToId() = runTest {
        assertEquals(3L, Categorizer(repo, FakeAssistant(category = "games")).categorize("Steam"))
    }

    @Test fun aiNotReadyOrNonsense() = runTest {
        assertNull(Categorizer(repo, FakeAssistant(isReady = false, category = "Games")).categorize("Steam"))
        assertNull(Categorizer(repo, FakeAssistant(category = "Snacks")).categorize("Steam"))
    }
}
