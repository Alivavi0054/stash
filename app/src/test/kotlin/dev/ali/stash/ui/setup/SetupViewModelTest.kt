package dev.ali.stash.ui.setup

import dev.ali.stash.FakeStashData
import dev.ali.stash.MainDispatcherRule
import dev.ali.stash.data.Currency
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SetupViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val store = FakeStashData()
    private val vm by lazy { SetupViewModel(store) }

    @Test fun showsExpectedUsd() = runTest {
        vm.setMonthlySent("300")
        assertEquals("≈ $176.47", vm.state.value.expectedUsdLabel)
    }

    @Test fun invalidLimitBlocksFinish() = runTest {
        vm.setLimit(2, "abc")
        vm.finish()
        assertEquals("Enter an amount like 88", vm.state.value.limitErrors[2])
        assertFalse(store.settingsNow.setupDone)
    }

    @Test fun finishSavesAndSeedsJar() = runTest {
        vm.setSaved("640")
        vm.finish()
        assertTrue(store.settingsNow.setupDone)
        assertEquals(64000L, store.jar.single().amountMinor)
        assertEquals(Currency.AZN, store.jar.single().currency)
    }

    @Test fun finishWritesEditedValues() = runTest {
        vm.setLimit(2, "100")
        vm.setPayday(15)
        vm.setGoal("2000")
        vm.finish()
        assertEquals(10000L, store.categoriesFlow.value.single { it.id == 2L }.limitCents)
        assertEquals(15, store.settingsNow.paydayDay)
        assertEquals(200000L, store.settingsNow.goalMinor)
        assertTrue(store.jar.isEmpty())
    }
}
