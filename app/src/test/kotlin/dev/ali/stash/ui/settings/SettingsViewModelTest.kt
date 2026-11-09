package dev.ali.stash.ui.settings

import dev.ali.stash.FakeStashData
import dev.ali.stash.MainDispatcherRule
import dev.ali.stash.data.Currency
import dev.ali.stash.data.OTHER_CATEGORY_ID
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SettingsViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val repo = FakeStashData()
    private val vm by lazy { SettingsViewModel(repo) }

    @Test fun showsCurrentRate() = runTest {
        assertEquals("1.70", vm.state.value.rateText)
    }

    @Test fun rateRoundTrip() = runTest {
        vm.setRate("1.72") // 300 ₼ is then $174.42, so the $176 of default limits must shrink first
        vm.setLimit(2, "80")
        assertTrue(vm.save())
        assertEquals(172L, repo.settingsNow.rateQepikPerUsd)
    }

    @Test fun rejectsSillyRate() = runTest {
        vm.setRate("0")
        assertFalse(vm.save())
        assertEquals("Enter a rate between 1.00 and 10.00", vm.state.value.rateError)
        assertEquals(170L, repo.settingsNow.rateQepikPerUsd)
    }

    @Test fun cannotDeleteOther() = runTest {
        assertFalse(vm.state.value.categories.single { it.id == OTHER_CATEGORY_ID }.deletable)
        assertTrue(vm.state.value.categories.single { it.id == 2L }.deletable)
    }

    @Test fun editsLimitGoalAndAddsCategory() = runTest {
        vm.setLimit(2, "60")
        vm.setGoal("900")
        vm.setGoalCurrency(Currency.USD)
        vm.addCategory()
        val newId = vm.state.value.categories.last().id
        vm.setName(newId, "Gym")
        vm.setLimit(newId, "20")
        assertTrue(vm.save())
        assertEquals(6000L, repo.categoriesFlow.value.single { it.id == 2L }.limitCents)
        assertEquals(90000L, repo.settingsNow.goalMinor)
        assertEquals(Currency.USD, repo.settingsNow.goalCurrency)
        assertEquals(2000L, repo.categoriesFlow.value.single { it.name == "Gym" }.limitCents)
    }

    @Test fun blankCategoryNameBlocksSave() = runTest {
        vm.setName(2, " ")
        assertFalse(vm.save())
        assertEquals("Give it a name", vm.state.value.categories.single { it.id == 2L }.error)
    }

    @Test fun deletingMovesToOther() = runTest {
        vm.delete(3)
        assertTrue(repo.categoriesFlow.value.none { it.id == 3L })
    }

    @Test fun limitsCannotExceedMonthlyMoney() = runTest {
        vm.setLimit(2, "150")
        assertFalse(vm.save())
        assertEquals("Your limits add up to $238, more than the $176.47 you get. Lower some first.", vm.state.value.totalError)
        assertEquals(8800L, repo.categoriesFlow.value.single { it.id == 2L }.limitCents)
    }

    @Test fun themeChoiceIsSavedRightAway() = runTest {
        vm.setTheme(dev.ali.stash.data.ThemeMode.DARK)
        assertEquals(dev.ali.stash.data.ThemeMode.DARK, repo.settingsNow.themeMode)
    }

    @Test fun checkInsDefaultToTwoAndSaveRightAway() = runTest {
        assertEquals(listOf(750, 1200), vm.state.value.checkInMinutes)
        vm.moveCheckIn(0, +30)
        assertEquals(listOf(780, 1200), repo.settingsNow.checkInMinutes)
        vm.setCheckInsOn(false)
        assertEquals(false, repo.settingsNow.checkInsOn)
    }

    @Test fun canAddAThirdButNeverGoBelowTwo() = runTest {
        vm.addCheckIn()
        assertEquals(listOf(750, 1020, 1200), repo.settingsNow.checkInMinutes)
        vm.removeCheckIn(1)
        assertEquals(listOf(750, 1200), repo.settingsNow.checkInMinutes)
        vm.removeCheckIn(0)
        assertEquals(listOf(750, 1200), repo.settingsNow.checkInMinutes)
    }

    @Test fun timesWrapAroundMidnight() = runTest {
        vm.moveCheckIn(1, +300) // 20:00 + 5h
        assertEquals(listOf(60, 750), repo.settingsNow.checkInMinutes) // 01:00 sorts first
    }
}
