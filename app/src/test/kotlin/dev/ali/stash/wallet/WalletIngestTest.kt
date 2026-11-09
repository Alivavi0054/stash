package dev.ali.stash.wallet

import dev.ali.stash.FakeStashData
import dev.ali.stash.budget.CategoryStatus
import dev.ali.stash.data.Source
import dev.ali.stash.data.TransactionEntity
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeAlertSink : AlertSink {
    val newMerchants = mutableListOf<Pair<Long, String>>()
    val alerts = mutableListOf<Pair<String, Int>>()
    override fun newMerchant(txId: Long, merchant: String, amountCents: Long, categoryName: String) { newMerchants += txId to merchant }
    override fun budgetAlert(status: CategoryStatus, threshold: Int) { alerts += status.category.name to threshold }
}

class WalletIngestTest {
    private val repo = FakeStashData()
    private val sink = FakeAlertSink()
    private var aiCategory: Long? = null
    private val ingest = WalletIngest(repo, { aiCategory }, sink)
    private val wallet = WALLET_PACKAGES.first()

    private suspend fun pay(title: String, text: String, key: String = "k${System.nanoTime()}", at: Long = repo.now()) =
        ingest.onNotification(key, wallet, title, text, null, at)

    @Test fun knownMerchantLogsWithoutReview() = runTest {
        repo.rules["bolt"] = 4L
        pay("Bolt", "$5.20 with Visa")
        val t = repo.added.single()
        assertEquals(4L, t.categoryId)
        assertEquals(Source.WALLET, t.source)
        assertFalse(t.needsReview)
        assertTrue(sink.newMerchants.isEmpty())
    }

    @Test fun newMerchantUsesAiAndAsks() = runTest {
        aiCategory = 2L
        pay("Bolt", "$5.20")
        assertTrue(repo.added.single().needsReview)
        assertEquals(2L, repo.added.single().categoryId)
        assertEquals("Bolt", sink.newMerchants.single().second)
    }

    @Test fun duplicateIgnored() = runTest {
        pay("Bolt", "$5.20", key = "k")
        pay("Bolt", "$5.20", key = "k")
        assertEquals(1, repo.added.size)
    }

    @Test fun declinedNotLogged() = runTest {
        pay("Bolt", "Payment declined · $5.20")
        assertTrue(repo.added.isEmpty())
    }

    @Test fun unreadableGoesToReview() = runTest {
        pay("Google Wallet", "$5.20")
        val t = repo.added.single()
        assertTrue(t.needsReview)
        assertEquals(0L, t.amountCents)
        assertEquals("Google Wallet: $5.20", t.note)
    }

    @Test fun crossingEightyAlertsOnce() = runTest {
        repo.rules["steam"] = 3L
        repo.addTransaction(TransactionEntity(amountCents = 2200, merchant = "x", categoryId = 3, source = Source.MANUAL, timestampMillis = repo.now() - 86_400_000))
        pay("Steam", "$2.00")
        assertEquals(listOf("Games" to 80), sink.alerts)
        pay("Steam", "$0.50")
        assertEquals(1, sink.alerts.size)
    }

    @Test fun walletMatchingRecentBuyFromAskIsNotCountedTwice() = runTest {
        repo.addTransaction(TransactionEntity(amountCents = 1000, merchant = "burger", categoryId = 2, source = Source.MANUAL, timestampMillis = repo.now() - 600_000))
        pay("McDonald's", "$10.00 with Visa")
        assertEquals(1, repo.added.size)
    }

    @Test fun recordsLastWalletEvent() = runTest {
        pay("Bolt", "$5.20")
        assertEquals(repo.now(), repo.settingsNow.lastWalletEventMillis)
    }
}
