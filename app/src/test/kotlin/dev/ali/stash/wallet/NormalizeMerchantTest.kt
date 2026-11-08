package dev.ali.stash.wallet

import org.junit.Assert.assertEquals
import org.junit.Test

class NormalizeMerchantTest {
    @Test fun normalizesMerchant() {
        assertEquals("starbucks", normalizeMerchant("  STARBUCKS   #1234 "))
        assertEquals("7-eleven", normalizeMerchant("7-Eleven 0042"))
        assertEquals("bolt", normalizeMerchant("Bolt"))
    }
}
