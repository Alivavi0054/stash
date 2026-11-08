package dev.ali.stash.money

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PeriodTest {
    @Test fun normalPayday() {
        assertEquals(Period(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 1)), periodFor(LocalDate.of(2026, 11, 8), 1))
    }

    @Test fun paydayAfterShortMonthEnd() { // Review Focus 3
        assertEquals(Period(LocalDate.of(2027, 1, 31), LocalDate.of(2027, 2, 28)), periodFor(LocalDate.of(2027, 2, 15), 31))
        assertEquals(Period(LocalDate.of(2027, 2, 28), LocalDate.of(2027, 3, 31)), periodFor(LocalDate.of(2027, 2, 28), 31))
    }

    @Test fun periodsTileWithoutGapOrOverlap() {
        var d = LocalDate.of(2026, 1, 1)
        while (d.year < 2028) {
            val p = periodFor(d, 30)
            assertTrue(p.contains(d))
            assertEquals(p.endExclusive, periodFor(p.endExclusive, 30).start)
            d = d.plusDays(1)
        }
    }
}
