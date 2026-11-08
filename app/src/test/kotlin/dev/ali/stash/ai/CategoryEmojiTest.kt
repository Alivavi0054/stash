package dev.ali.stash.ai

import org.junit.Assert.assertEquals
import org.junit.Test

class CategoryEmojiTest {
    @Test fun shopsGetACart() {
        assertEquals("🛒", CategoryEmoji.guess("Supermarket"))
        assertEquals("🛒", CategoryEmoji.guess("Groceries"))
        assertEquals("🏋️", CategoryEmoji.guess("Gym"))
        assertEquals("✨", CategoryEmoji.guess("Stuff"))
    }
}
