package dev.ali.stash.checkin

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CheckInTest {
    private val times = listOf(750, 1200) // 12:30, 20:00

    @Test fun nextIsLaterToday() {
        assertEquals(LocalDateTime.of(2026, 11, 8, 12, 30), CheckIn.next(LocalDateTime.of(2026, 11, 8, 9, 0), times))
        assertEquals(LocalDateTime.of(2026, 11, 8, 20, 0), CheckIn.next(LocalDateTime.of(2026, 11, 8, 12, 30), times))
    }

    @Test fun afterTheLastOneItsTomorrow() {
        assertEquals(LocalDateTime.of(2026, 11, 9, 12, 30), CheckIn.next(LocalDateTime.of(2026, 11, 8, 21, 0), times))
    }

    @Test fun orderOfTimesDoesNotMatter() {
        assertEquals(LocalDateTime.of(2026, 11, 8, 12, 30), CheckIn.next(LocalDateTime.of(2026, 11, 8, 9, 0), listOf(1200, 750)))
    }

    @Test fun noTimesMeansNoAlarm() {
        assertNull(CheckIn.next(LocalDateTime.of(2026, 11, 8, 9, 0), emptyList()))
    }

    @Test fun middayMessage() {
        val m = CheckIn.message(minuteOfDay = 750, spentTodayCents = 300, todayBudgetCents = 744, loggedToday = true)
        assertEquals("How's today going?", m.title)
        assertEquals("You've spent \$3 today. About \$4.44 left for today.", m.text)
    }

    @Test fun eveningWithNothingLogged() {
        val m = CheckIn.message(minuteOfDay = 1200, spentTodayCents = 0, todayBudgetCents = 744, loggedToday = false)
        assertEquals("Log today's spending", m.title)
        assertEquals("Nothing logged today. Did you buy anything? Your budget for today was about \$7.44.", m.text)
    }

    @Test fun overTodaysBudget() {
        val m = CheckIn.message(minuteOfDay = 1200, spentTodayCents = 1000, todayBudgetCents = 744, loggedToday = true)
        assertTrue(m.text, m.text.contains("\$2.56 over"))
    }

    @Test fun formatsTimes() {
        assertEquals("12:30", CheckIn.label(750))
        assertEquals("20:00", CheckIn.label(1200))
        assertEquals("08:05", CheckIn.label(485))
    }
}
