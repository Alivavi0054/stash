package dev.ali.stash.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.ali.stash.budget.BudgetEngine
import dev.ali.stash.data.CategoryEntity
import dev.ali.stash.data.Source
import dev.ali.stash.data.TransactionEntity
import dev.ali.stash.money.periodFor
import dev.ali.stash.ui.home.HomeContent
import dev.ali.stash.ui.home.HomeState
import dev.ali.stash.ui.theme.StashTheme
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeScreenTest {
    @get:Rule val rule = createComposeRule()

    private fun mockupState(): HomeState {
        fun c(id: Long, name: String, emoji: String, color: String, limit: Long, sort: Int) =
            CategoryEntity(id, name, emoji, color, limit, sort)
        fun t(cat: Long, cents: Long, merchant: String) =
            TransactionEntity(id = cents, amountCents = cents, merchant = merchant, categoryId = cat, source = Source.WALLET, timestampMillis = 0)
        val cats = listOf(c(2, "Food", "🍔", "tomato", 8800, 0), c(3, "Games", "🎮", "sunflower", 2900, 1), c(4, "Transport", "🚕", "mint", 2400, 2), c(1, "Other", "🛍", "sky", 3500, 3))
        val txs = listOf(t(2, 4100, "Cafe"), t(3, 2700, "Steam"), t(4, 600, "Bolt"), t(1, 400, "Store"))
        val today = LocalDate.of(2026, 11, 8)
        return HomeState(
            summary = BudgetEngine.summarize(cats, txs, 17600),
            recent = txs,
            reviewCount = 0,
            paydayLogged = true,
            feesCents = null,
            listenerEnabled = true,
            today = today,
            period = periodFor(today, 1),
        )
    }

    @Test fun showsMoneyLeftAndWarning() {
        rule.setContent { StashTheme { HomeContent(mockupState(), {}, {}) } }
        rule.onNodeWithText("$98").assertIsDisplayed()
        rule.onNodeWithText("$27 / $29").assertExists()
        rule.onNodeWithText("Only $2 left for the month").assertExists()
    }

    @Test fun showsReviewAndPaydayChips() {
        rule.setContent { StashTheme { HomeContent(mockupState().copy(reviewCount = 2, paydayLogged = false, listenerEnabled = false), {}, {}) } }
        rule.onNodeWithText("Needs a look (2)").assertExists()
        rule.onNodeWithText("Log payday").assertExists()
        rule.onNodeWithText("Turn on Wallet logging").assertExists()
    }

    @Test fun showsDailyAllowanceAndPace() {
        rule.setContent { StashTheme { HomeContent(mockupState(), {}, {}) } }
        rule.onNodeWithText("≈ $4.26 a day for 23 days").assertExists()
        rule.onNodeWithText("At this pace, runs out Nov 17").assertExists()
    }
}
