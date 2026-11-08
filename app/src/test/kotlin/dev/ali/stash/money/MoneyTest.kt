package dev.ali.stash.money

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyTest {
    @Test fun conversions() {
        assertEquals(17647L, qepikToUsdCents(30000, 170)) // 300 ₼ ≈ $176.47
        assertEquals(6800L, usdToQepik(4000, 170)) // $40 = 68 ₼
    }

    @Test fun formatting() {
        assertEquals("$98", formatUsd(9800))
        assertEquals("$5.20", formatUsd(520))
        assertEquals("-$5.20", formatUsd(-520))
        assertEquals("$1,234.50", formatUsd(123450))
        assertEquals("1,500 ₼", formatAzn(150000))
        assertEquals("640 ₼", formatAzn(64000))
    }

    @Test fun parsesManualInput() {
        assertEquals(AmountInput(1200, "lunch"), parseAmountInput("12 lunch"))
        assertEquals(AmountInput(1250, "lunch"), parseAmountInput("lunch $12.50"))
        assertEquals(AmountInput(1250, ""), parseAmountInput("12.5"))
        assertEquals(AmountInput(123450, "tv"), parseAmountInput("1,234.50 tv"))
    }

    @Test fun rejectsInvalidManualInput() { // Review Focus 4
        listOf("", "lunch", "0", "-5", "5.999", "0.00 x").forEach { assertNull(it, parseAmountInput(it)) }
    }

    @Test fun parsesPlainFieldAmounts() {
        assertEquals(8800L, parsePlainAmount("88"))
        assertEquals(1250L, parsePlainAmount(" 12.5 "))
        assertEquals(0L, parsePlainAmount("0"))
        assertEquals(150000L, parsePlainAmount("1,500"))
        listOf("", "abc", "88 food", "-5", "1.234").forEach { assertNull(it, parsePlainAmount(it)) }
    }

    @Test fun formatsPlainFieldText() {
        assertEquals("88", formatPlain(8800))
        assertEquals("12.50", formatPlain(1250))
        assertEquals("1.70", formatPlain(170))
    }
}
