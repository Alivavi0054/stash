package dev.ali.stash.ui.jar

import dev.ali.stash.FakeStashData
import dev.ali.stash.MainDispatcherRule
import dev.ali.stash.data.Currency
import dev.ali.stash.data.JarEntryEntity
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class JarViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val repo = FakeStashData()
    private val vm by lazy { JarViewModel(repo) }

    @Test fun showsMockupNumbers() = runTest {
        repo.addJarEntry(JarEntryEntity(amountMinor = 64000, currency = Currency.AZN, dateMillis = 0))
        val s = vm.state.value!!
        assertEquals("640 ₼", s.totalLabel)
        assertEquals("of 1,500 ₼ · $376.47 of $882.35", s.subLabel)
        assertEquals("42% · about 5 months to go", s.progressLabel)
        assertEquals(4, s.status.segmentsFilled)
    }

    @Test fun addValidatesAmount() = runTest {
        assertFalse(vm.add("abc", Currency.USD))
        assertEquals("Enter an amount like 20", vm.addError.value)
        assertTrue(vm.add("20", Currency.USD))
        assertEquals(2000L, repo.jar.single().amountMinor)
        assertEquals(Currency.USD, repo.jar.single().currency)
    }
}
