package dev.ali.stash.work

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyDecisionTest {
    @Test fun notifyOnlyWhenUnlogged() {
        assertTrue(shouldNotifyPayday(LocalDate.of(2026, 12, 1), 1, false, null))
        assertFalse(shouldNotifyPayday(LocalDate.of(2026, 12, 1), 1, true, null))
        assertFalse(shouldNotifyPayday(LocalDate.of(2026, 12, 2), 1, false, LocalDate.of(2026, 12, 2)))
        assertTrue(shouldNotifyPayday(LocalDate.of(2026, 12, 3), 1, false, LocalDate.of(2026, 12, 2)))
    }
}
