package dev.ali.stash.ui.ask

import dev.ali.stash.FakeStashData
import dev.ali.stash.MainDispatcherRule
import dev.ali.stash.ai.Categorizer
import dev.ali.stash.ai.FakeAssistant
import dev.ali.stash.budget.Verdict
import dev.ali.stash.data.Source
import dev.ali.stash.data.TransactionEntity
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class AskViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val repo = FakeStashData()
    private val assistant = FakeAssistant()
    private val vm by lazy { AskViewModel(repo, Categorizer(repo, assistant), assistant) }

    @Before fun spendFourDollarsInOther() = runTest {
        repo.addTransaction(TransactionEntity(amountCents = 400, merchant = "x", categoryId = 1, source = Source.MANUAL, timestampMillis = repo.now()))
    }

    @Test fun usesTemplateWhenAiInventsNumbers() = runTest {
        assistant.next = "Other has $35 left."
        vm.ask("headphones 40")
        vm.pickCategory(1)
        assertTrue(vm.state.value.answer!!, vm.state.value.answer!!.startsWith("Not from Other"))
        assertEquals(Verdict.TIGHT, vm.state.value.verdict)
    }

    @Test fun usesAiWhenGuardPasses() = runTest {
        assistant.next = "Other only has $31 left, so maybe wait."
        vm.ask("headphones 40")
        vm.pickCategory(1)
        assertEquals("Other only has $31 left, so maybe wait.", vm.state.value.answer)
    }

    @Test fun noAmountShowsError() = runTest {
        vm.ask("headphones")
        assertEquals("Add a price, like headphones 40", vm.state.value.error)
    }

    @Test fun reminderSaved() = runTest {
        vm.ask("headphones 40")
        vm.pickCategory(1)
        vm.remindOnPayday()
        assertEquals(setOf("headphones $40"), repo.settingsNow.reminders)
    }

    @Test fun knownShopSkipsCategoryPicker() = runTest {
        repo.rules["headphones"] = 1L
        vm.ask("headphones 40")
        assertEquals(false, vm.state.value.needsCategory)
        assertEquals(Verdict.TIGHT, vm.state.value.verdict)
    }

    @Test fun buyLogsSpendingInCheckedCategory() = runTest {
        vm.ask("10 burger")
        vm.pickCategory(2)
        assertEquals(Verdict.OK, vm.state.value.verdict)
        vm.buy()
        val t = repo.added.last()
        assertEquals(1000L, t.amountCents)
        assertEquals(2L, t.categoryId)
        assertEquals("burger", t.merchant)
        assertEquals(Source.MANUAL, t.source)
        assertEquals("Logged $10 in Food", vm.state.value.confirmation)
        assertEquals(null, vm.state.value.answer)
    }
}
