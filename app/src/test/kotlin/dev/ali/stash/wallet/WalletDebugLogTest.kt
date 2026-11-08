package dev.ali.stash.wallet

import org.junit.Assert.assertEquals
import org.junit.Test

class WalletDebugLogTest {
    @Test fun formatsOneLinePerNotification() {
        val line = WalletDebugLog.format("com.google.android.apps.walletnfcrel", "Bolt", "$5.20 with Visa •••• 1234", null, 1_700_000_000_000)
        assertEquals("1700000000000\tcom.google.android.apps.walletnfcrel\tBolt\t$5.20 with Visa •••• 1234\t", line)
    }

    @Test fun newlinesAndTabsAreEscaped() {
        val line = WalletDebugLog.format("p", "a\tb", "c\nd", null, 1)
        assertEquals("1\tp\ta\\tb\tc\\nd\t", line)
    }
}
