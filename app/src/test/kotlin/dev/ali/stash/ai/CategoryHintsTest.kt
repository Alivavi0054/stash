package dev.ali.stash.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryHintsTest {
    @Test fun knownNamesGetMeaning() {
        assertTrue(CategoryHints.hint("Food")!!.contains("restaurants"))
        assertTrue(CategoryHints.hint("Supermarket")!!.contains("Target"))
        assertTrue(CategoryHints.hint("Groceries")!!.contains("Foodland"))
        assertNull(CategoryHints.hint("Gym stuff"))
    }

    @Test fun describesCategoriesForTheModel() {
        assertEquals("Food (restaurants, fast food like McDonald's, cafes, eating out); Gym", CategoryHints.describe(listOf("Food", "Gym")))
    }
}
