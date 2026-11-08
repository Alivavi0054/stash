package dev.ali.stash.ui.payday

import dev.ali.stash.FakeStashData
import dev.ali.stash.MainDispatcherRule
import dev.ali.stash.data.Currency
import dev.ali.stash.data.PaydayEntity
import dev.ali.stash.data.Source
import dev.ali.stash.data.TransactionEntity
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PaydayViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val repo = FakeStashData(todayDate = LocalDate.of(2026, 12, 1))
    private val vm by lazy { PaydayViewModel(repo) }

    @Test fun prefillsExpectedDollars() = runTest {
        assertEquals("176.47", vm.state.value.receivedText)
    }

    @Test fun paydayFeesAndJar() = runTest {
        vm.onReceived("172.40")
        assertEquals(407L, vm.state.value.feesCents)
        assertTrue(vm.save())
        assertEquals(17240L, repo.paydays.value["2026-12-01"]!!.receivedCents)
        assertEquals(listOf(20000L), repo.jar.filter { it.currency == Currency.AZN }.map { it.amountMinor })
        assertTrue("no leftover without a logged previous period", repo.jar.none { it.currency == Currency.USD })
    }

    @Test fun leftoverMovesAsUsd() = runTest {
        repo.savePayday(PaydayEntity("2026-11-01", receivedCents = 17200, expectedCents = 17647))
        val nov10 = LocalDate.of(2026, 11, 10).atTime(12, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
        repo.addTransaction(TransactionEntity(amountCents = 14900, merchant = "x", categoryId = 1, source = Source.MANUAL, timestampMillis = nov10))
        assertEquals(2300L, vm.state.value.leftoverCents)
        assertTrue(vm.save())
        assertEquals(2300L, repo.jar.single { it.currency == Currency.USD }.amountMinor)
    }

    @Test fun badReceivedAmount() = runTest {
        vm.onReceived("abc")
        assertFalse(vm.save())
        assertEquals("Enter the dollars that arrived, like 172.40", vm.state.value.error)
        assertTrue(repo.paydays.value.isEmpty())
    }

    @Test fun optOutOfJarEntries() = runTest {
        vm.setParentsSaved(false)
        assertTrue(vm.save())
        assertTrue(repo.jar.isEmpty())
    }
}
