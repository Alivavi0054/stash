package dev.ali.stash.budget

import dev.ali.stash.money.periodFor
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PaceTest {
    private val today = LocalDate.of(2026, 11, 8)
    private val period = periodFor(today, 1) // Nov 1 – Dec 1

    @Test fun dailyAllowanceSplitsWhatIsLeft() {
        assertEquals(Allowance(426, 23), Pace.dailyAllowance(9800, today, period))
    }

    @Test fun nothingLeftMeansZero() {
        assertEquals(Allowance(0, 23), Pace.dailyAllowance(-500, today, period))
    }

    @Test fun lastDayCountsAsOneDay() {
        assertEquals(Allowance(9800, 1), Pace.dailyAllowance(9800, LocalDate.of(2026, 11, 30), period))
    }

    @Test fun runOutDateFromSpendingSpeed() {
        // $41 of $88 spent in 8 days → about $5.13 a day → $47 left lasts 9 more days
        assertEquals(LocalDate.of(2026, 11, 17), Pace.runOutDate(4100, 8800, today, period))
    }

    @Test fun noWarningWhenItLastsThePeriod() {
        assertNull(Pace.runOutDate(1000, 8800, today, period))
        assertNull(Pace.runOutDate(0, 8800, today, period))
    }

    @Test fun alreadyOverRunsOutToday() {
        assertEquals(today, Pace.runOutDate(9000, 8800, today, period))
    }
}
