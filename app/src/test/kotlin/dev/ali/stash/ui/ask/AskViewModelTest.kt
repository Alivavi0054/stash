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
import org.junit.Assert.assertFalse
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
        assertTrue(vm.state.value.error!!.startsWith("Try"))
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

    @Test fun removeCategoryNeedsApply() = runTest {
        vm.ask("i dont need transportation")
        assertEquals("Remove 🚕 Transport?", vm.state.value.proposal!!.title)
        assertTrue(repo.categoriesFlow.value.any { it.name == "Transport" })
        vm.apply()
        assertTrue(repo.categoriesFlow.value.none { it.name == "Transport" })
        assertEquals("Removed Transport", vm.state.value.confirmation)
    }

    @Test fun addCategoryWithEmojiAndFreeColour() = runTest {
        vm.ask("add a category for gym, $20")
        assertEquals("Add 🏋️ Gym, $20 a month?", vm.state.value.proposal!!.title)
        vm.apply()
        val gym = repo.categoriesFlow.value.single { it.name == "Gym" }
        assertEquals(2000L, gym.limitCents)
        assertEquals("🏋️", gym.emoji)
        assertTrue(gym.colorKey !in setOf("tomato", "sunflower", "mint", "sky"))
    }

    @Test fun setLimit() = runTest {
        vm.ask("make food 100")
        assertEquals(listOf("🍔 Food  $88 → $100", "🎮 Games  $29 → $25", "🚕 Transport  $24 → $20", "🛍 Other  $35 → $30"), vm.state.value.proposal!!.lines)
        vm.apply()
        assertEquals(10000L, repo.categoriesFlow.value.single { it.name == "Food" }.limitCents)
    }

    @Test fun savingPlanPreviewAndApply() = runTest {
        vm.ask("edit the catogrys for the best most saving")
        val p = vm.state.value.proposal!!
        assertEquals("Saving plan", p.title)
        assertTrue(p.lines.contains("🍔 Food  $88 → $70"))
        assertEquals("≈ $36 more for the laptop each month", p.footer)
        vm.apply()
        assertEquals(7000L, repo.categoriesFlow.value.single { it.name == "Food" }.limitCents)
    }

    @Test fun cancelChangesNothing() = runTest {
        vm.ask("make food 100")
        vm.cancel()
        assertEquals(null, vm.state.value.proposal)
        assertEquals(8800L, repo.categoriesFlow.value.single { it.name == "Food" }.limitCents)
    }

    @Test fun otherCannotBeRemoved() = runTest {
        vm.ask("remove other")
        assertEquals("Other can't be removed. It catches everything else.", vm.state.value.error)
    }

    @Test fun unknownGetsHelp() = runTest {
        vm.ask("hello there")
        assertTrue(vm.state.value.error!!.startsWith("Try"))
    }

    @Test fun aiHandlesOddPhrasing() = runTest {
        assistant.next = """{"action":"add","name":"coffee","amount":15}"""
        vm.ask("i wanna keep tabs on coffee, like 15 bucks")
        assertEquals("Add ☕ Coffee, $15 a month?", vm.state.value.proposal!!.title)
    }

    @Test fun answersFreeQuestionsWithAi() = runTest {
        assistant.next = "Hershey's is a snack, so it goes in Food. You have $88 for Food this month."
        vm.ask("when I buy Hershey's from the supermarket, does it count as food or supermarket?")
        assertEquals("Hershey's is a snack, so it goes in Food. You have $88 for Food this month.", vm.state.value.chatReply)
        assertEquals(null, vm.state.value.error)
        assertEquals(null, vm.state.value.answer)
    }

    @Test fun freeAnswerWithInventedNumberFallsBackToHelp() = runTest {
        assistant.next = "Put it in Food, you have $500 left."
        vm.ask("does candy count as food?")
        assertEquals(null, vm.state.value.chatReply)
        assertTrue(vm.state.value.error!!.startsWith("Try"))
    }

    @Test fun moveKeepsTotalAndNeedsApply() = runTest {
        vm.ask("decrease food and increase games")
        val p = vm.state.value.proposal!!
        assertEquals("Move $17 from Food to Games?", p.title)
        assertEquals(listOf("🍔 Food  $88 → $71", "🎮 Games  $29 → $46"), p.lines)
        vm.apply()
        assertEquals(7100L, repo.categoriesFlow.value.single { it.name == "Food" }.limitCents)
        assertEquals(4600L, repo.categoriesFlow.value.single { it.name == "Games" }.limitCents)
    }

    @Test fun cannotMoveMoreThanTheLimit() = runTest {
        vm.ask("move 100 from games to food")
        assertEquals("Games only has $29 to move.", vm.state.value.error)
    }

    @Test fun raiseWithoutAmountAddsTwentyPercentAndTakesFromOthers() = runTest {
        vm.ask("make food higher")
        val p = vm.state.value.proposal!!
        assertEquals("Raise Food's limit?", p.title)
        assertEquals(listOf("🍔 Food  $88 → $106", "🎮 Games  $29 → $23", "🚕 Transport  $24 → $19", "🛍 Other  $35 → $28"), p.lines)
        assertEquals("Total $176 of the $176.47 you get", p.footer)
        vm.apply()
        assertEquals(10600L, repo.categoriesFlow.value.single { it.name == "Food" }.limitCents)
    }

    @Test fun chatThatClaimsAnActionIsRejected() = runTest {
        assistant.next = "Sure, I've increased Food for you."
        vm.ask("does candy count as food?")
        assertEquals(null, vm.state.value.chatReply)
    }

    private suspend fun useOwnersCategories() {
        repo.deleteCategory(3)
        repo.deleteCategory(4)
        repo.upsertCategory(repo.categoriesFlow.value.single { it.id == 2L }.copy(limitCents = 9500))
        repo.upsertCategory(repo.categoriesFlow.value.single { it.id == 1L }.copy(limitCents = 3800))
        repo.upsertCategory(dev.ali.stash.data.CategoryEntity(id = 5, name = "Supermarket", emoji = "🛒", colorKey = "mint", limitCents = 3000, sortOrder = 2))
    }

    @Test fun raisingSupermarketTakesFromFoodAndOther() = runTest {
        useOwnersCategories()
        vm.ask("make supermarket 100")
        val p = vm.state.value.proposal!!
        assertEquals(listOf("🛒 Supermarket  $30 → $100", "🍔 Food  $95 → $54", "🛍 Other  $38 → $21"), p.lines)
        assertEquals("Total $175 of the $176.47 you get", p.footer)
        vm.apply()
        val byName = repo.categoriesFlow.value.associate { it.name to it.limitCents }
        assertEquals(mapOf("Food" to 5400L, "Other" to 2100L, "Supermarket" to 10000L), byName)
    }

    @Test fun teachSavesAShopRule() = runTest {
        useOwnersCategories()
        vm.ask("oreos count as supermarket")
        assertEquals("Count oreos as 🛒 Supermarket?", vm.state.value.proposal!!.title)
        vm.apply()
        assertEquals(5L, repo.rules["oreos"])
        assertEquals("Got it: oreos go in Supermarket", vm.state.value.confirmation)
    }

    @Test fun fitPlanFixesOverBudget() = runTest {
        useOwnersCategories()
        repo.upsertCategory(repo.categoriesFlow.value.single { it.id == 5L }.copy(limitCents = 10000))
        vm.ask("fit my limits to my money")
        assertEquals("Fit to your money", vm.state.value.proposal!!.title)
        assertEquals("Total $174 of the $176.47 you get", vm.state.value.proposal!!.footer)
        vm.apply()
        assertTrue(repo.categoriesFlow.value.sumOf { it.limitCents } <= 17647)
    }

    @Test fun undoRestoresLimits() = runTest {
        vm.ask("make food 100")
        vm.apply()
        assertTrue(vm.state.value.canUndo)
        vm.undo()
        assertEquals(mapOf("Food" to 8800L, "Games" to 2900L, "Transport" to 2400L, "Other" to 3500L), repo.categoriesFlow.value.associate { it.name to it.limitCents })
        assertEquals("Undone", vm.state.value.confirmation)
        assertFalse(vm.state.value.canUndo)
    }

    @Test fun undoRemovesAnAddedCategory() = runTest {
        vm.ask("add a category for gym 20")
        vm.apply()
        vm.undo()
        assertTrue(repo.categoriesFlow.value.none { it.name == "Gym" })
        assertEquals(17600L, repo.categoriesFlow.value.sumOf { it.limitCents })
    }

    @Test fun removeCannotBeUndone() = runTest {
        vm.ask("remove games")
        vm.apply()
        assertFalse(vm.state.value.canUndo)
    }
}
