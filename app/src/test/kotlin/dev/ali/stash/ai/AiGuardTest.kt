package dev.ali.stash.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiGuardTest {
    private val names = listOf("Food", "Games", "Transport", "Other")

    @Test fun categoryGuard() {
        assertEquals("Transport", AiGuard.acceptCategory(" \"transport.\" ", names))
        assertNull(AiGuard.acceptCategory("Travel", names))
        assertNull(AiGuard.acceptCategory("Food or Other", names))
        assertNull(AiGuard.acceptCategory(null, names))
    }

    @Test fun phraseGuardRejectsInventedNumbers() {
        val facts = listOf("$40", "$31", "$98", "10")
        assertTrue(AiGuard.acceptPhrase("Hmm, Other only has $31 left. That's about 10 days of laptop saving!", facts))
        assertFalse(AiGuard.acceptPhrase("Other only has $35 left.", facts))
        assertFalse(AiGuard.acceptPhrase("One. Two. Three.", facts))
        assertFalse(AiGuard.acceptPhrase("   ", facts))
        assertFalse(AiGuard.acceptPhrase(null, facts))
    }

    @Test fun decimalsAreOneNumber() {
        assertTrue(AiGuard.acceptPhrase("You'd still have $31.50 for Food.", listOf("$31.50")))
        assertFalse(AiGuard.acceptPhrase("You'd still have $31.50 for Food.", listOf("$31")))
    }

    @Test fun longerAnswersWhenAllowed() {
        assertTrue(AiGuard.acceptPhrase("One. Two. Three.", emptyList(), maxSentences = 3))
        assertFalse(AiGuard.acceptPhrase("One. Two. Three. Four.", emptyList(), maxSentences = 3))
    }

    @Test fun chatRepliesMayNotClaimActions() {
        assertTrue(AiGuard.claimsAction("I've increased your Supermarket limit."))
        assertTrue(AiGuard.claimsAction("Yes, that will fix it."))
        assertTrue(AiGuard.claimsAction("I updated the budget for you"))
        assertFalse(AiGuard.claimsAction("Oreos are a snack, so they go in Supermarket."))
        assertFalse(AiGuard.claimsAction("If you raise Supermarket, Food stays the same."))
    }
}
