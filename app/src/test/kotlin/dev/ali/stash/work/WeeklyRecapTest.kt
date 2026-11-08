package dev.ali.stash.work

import dev.ali.stash.budget.Allowance
import dev.ali.stash.budget.cat
import dev.ali.stash.budget.tx
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeeklyRecapTest {
    private val cats = listOf(cat(2, "Food", 8800).copy(emoji = "🍔"), cat(5, "Supermarket", 5000).copy(emoji = "🛒"))

    @Test fun summarisesTheWeek() {
        assertEquals(
            "This week you spent $43.20. Most went to 🍔 Food ($30). You can spend about $4.26 a day for the rest of the month.",
            WeeklyRecap.text(listOf(tx(2, 3000), tx(5, 1320)), cats, Allowance(426, 23)),
        )
    }

    @Test fun quietWeekGetsNoNotification() {
        assertNull(WeeklyRecap.text(emptyList(), cats, Allowance(426, 23)))
    }

    @Test fun recapOnlyOnSundaysOncePerDay() {
        val sunday = java.time.LocalDate.of(2026, 11, 8)
        assertEquals(true, WeeklyRecap.isDue(sunday, lastSentEpochDay = 0))
        assertEquals(false, WeeklyRecap.isDue(sunday, lastSentEpochDay = sunday.toEpochDay()))
        assertEquals(false, WeeklyRecap.isDue(sunday.plusDays(1), lastSentEpochDay = 0))
    }
}
