package dev.ali.stash.wallet

import dev.ali.stash.data.Source
import dev.ali.stash.data.TransactionEntity
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WalletDedupeTest {
    private val t0 = 1_700_000_000_000
    private fun wallet(cents: Long, merchant: String, at: Long, key: String? = null) =
        TransactionEntity(amountCents = cents, merchant = merchant, categoryId = 1, source = Source.WALLET, timestampMillis = at, notificationKey = key)
    private val bolt = WalletResult.Payment(520, "Bolt")

    @Test fun sameKey() = assertTrue(WalletDedupe.isDuplicate("k", bolt, t0, listOf(wallet(999, "x", t0 - 999_999, key = "k"))))
    @Test fun sameAmountAndShopWithinTwoMinutes() = assertTrue(WalletDedupe.isDuplicate("new", bolt, t0, listOf(wallet(520, "BOLT", t0 - 90_000))))
    @Test fun threeMinutesApartIsNew() = assertFalse(WalletDedupe.isDuplicate("new", bolt, t0, listOf(wallet(520, "Bolt", t0 - 180_000))))
    @Test fun differentAmountIsNew() = assertFalse(WalletDedupe.isDuplicate("new", bolt, t0, listOf(wallet(600, "Bolt", t0 - 10_000))))
}
