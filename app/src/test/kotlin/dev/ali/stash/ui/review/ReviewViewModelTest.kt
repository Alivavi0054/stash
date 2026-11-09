package dev.ali.stash.ui.review

import dev.ali.stash.FakeStashData
import dev.ali.stash.MainDispatcherRule
import dev.ali.stash.data.Source
import dev.ali.stash.data.TransactionEntity
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ReviewViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val repo = FakeStashData()
    private val vm by lazy { ReviewViewModel(repo) }

    @Test fun pickingACategoryConfirmsAndRemembersTheShop() = runTest {
        val id = repo.addTransaction(TransactionEntity(amountCents = 520, merchant = "Bolt #22", categoryId = 1, source = Source.WALLET, timestampMillis = repo.now(), needsReview = true))
        assertEquals(1, vm.state.value.items.size)
        vm.pick(id, 4)
        val t = repo.added.single()
        assertEquals(4L, t.categoryId)
        assertFalse(t.needsReview)
        assertEquals(4L, repo.rules["bolt"])
        assertTrue(vm.state.value.items.isEmpty())
    }

    @Test fun unreadableRowNeedsAnAmountFirst() = runTest {
        val id = repo.addTransaction(TransactionEntity(amountCents = 0, merchant = "Google Wallet", note = "Google Wallet: $5.20", categoryId = 1, source = Source.WALLET, timestampMillis = repo.now(), needsReview = true))
        vm.pick(id, 4)
        assertTrue(repo.added.single().needsReview)
        assertEquals("Add the amount first", vm.state.value.error)
    }

    @Test fun deleteRemovesIt() = runTest {
        val id = repo.addTransaction(TransactionEntity(amountCents = 520, merchant = "Bolt", categoryId = 1, source = Source.WALLET, timestampMillis = repo.now(), needsReview = true))
        vm.delete(id)
        assertTrue(repo.added.isEmpty())
    }
}
