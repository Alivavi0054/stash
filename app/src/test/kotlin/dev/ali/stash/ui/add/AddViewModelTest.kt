package dev.ali.stash.ui.add

import dev.ali.stash.FakeStashData
import dev.ali.stash.MainDispatcherRule
import dev.ali.stash.data.OTHER_CATEGORY_ID
import dev.ali.stash.data.Source
import dev.ali.stash.data.TransactionEntity
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AddViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val repo = FakeStashData()

    @Test fun rejectsTextWithoutAmount() = runTest {
        val vm = AddViewModel(repo)
        vm.onText("lunch")
        assertFalse(vm.save())
        assertEquals("Add an amount, like 12 lunch", vm.state.value.error)
        assertTrue(repo.added.isEmpty())
    }

    @Test fun savesManualTransaction() = runTest {
        val vm = AddViewModel(repo)
        vm.onText("12 lunch")
        vm.selectCategory(2)
        assertTrue(vm.save())
        val t = repo.added.single()
        assertEquals(1200L, t.amountCents)
        assertEquals(Source.MANUAL, t.source)
        assertEquals("lunch", t.merchant)
        assertEquals(2L, t.categoryId)
    }

    @Test fun defaultsToOtherWithCategoryNameAsMerchant() = runTest {
        val vm = AddViewModel(repo)
        vm.onText("7")
        assertTrue(vm.save())
        assertEquals(OTHER_CATEGORY_ID, repo.added.single().categoryId)
        assertEquals("Other", repo.added.single().merchant)
    }

    @Test fun suggestionPreselectsUntilUserPicks() = runTest {
        val vm = AddViewModel(repo, suggest = { if (it == "bolt") 4L else null })
        vm.onText("5 bolt")
        main.dispatcher.scheduler.advanceTimeBy(301)
        assertEquals(4L, vm.state.value.selectedCategoryId)
        vm.selectCategory(2)
        vm.onText("5 bolt ")
        main.dispatcher.scheduler.advanceTimeBy(301)
        assertEquals(2L, vm.state.value.selectedCategoryId)
    }

    @Test fun editsAndDeletesExisting() = runTest {
        val id = repo.addTransaction(TransactionEntity(amountCents = 1200, merchant = "lunch", note = "lunch", categoryId = 2, source = Source.MANUAL, timestampMillis = repo.now()))
        val vm = AddViewModel(repo)
        vm.load(id)
        assertEquals("12 lunch", vm.state.value.text)
        vm.onText("15 lunch")
        assertTrue(vm.save())
        assertEquals(1500L, repo.added.single().amountCents)
        assertEquals(1, repo.added.size)
        vm.delete()
        assertTrue(repo.added.isEmpty())
    }

    @Test fun editingWalletKeepsMerchantAndClearsReview() = runTest {
        val id = repo.addTransaction(TransactionEntity(amountCents = 520, merchant = "Bolt", categoryId = 1, source = Source.WALLET, timestampMillis = repo.now(), needsReview = true))
        val vm = AddViewModel(repo)
        vm.load(id)
        vm.selectCategory(4)
        assertTrue(vm.save())
        val t = repo.added.single()
        assertEquals("Bolt", t.merchant)
        assertEquals(4L, t.categoryId)
        assertFalse(t.needsReview)
    }
}
