package com.arduia.expense.ui.home

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.arduia.expense.R
import com.arduia.expense.data.BASE_SEGMENT
import com.arduia.expense.data.Result
import com.arduia.expense.data.SyncFile
import com.arduia.expense.domain.HomeShortcut
import com.arduia.expense.feature.loan.ui.LOAN_LIST_TAG
import com.arduia.expense.storage.ProExpenseStorage
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.WAIT_MILLIS
import com.arduia.expense.testing.WholeAppTest
import com.arduia.expense.ui.design.shortcutPillTag
import com.arduia.expense.ui.theme.ProArtboard
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Calendar

/** REQ-HOME-4 on the whole app with its real modules; only the encrypted database is swapped for a plain one. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class HomeInTheWholeAppTest : WholeAppTest() {
    private fun openHome(seed: suspend ProExpenseStorage.() -> Unit) {
        open(seed = seed)
        waitForHome()
    }

    private fun shown(text: String): SemanticsNodeInteraction {
        rule.onNodeWithTag("home_list").performScrollToNode(hasText(text))
        return rule.onNodeWithText(text)
    }

    private fun savedAmounts(): List<Long> {
        val saved = runBlocking { storage.financeRecordRepository.getAll() } as Result.Success
        return saved.data.map { it.homeCurrencyMoney.amount.valueInCents }
    }

    @Test
    fun home_readsRealEntriesBillsAndBudget_andLoggingABillMovesIt() {
        val now = Calendar.getInstance()
        openHome {
            budgetRepository.setMonthlyBudget(money(500_000))
            financeRecordRepository.upsert(testRecord("groceries", 1_420, now).copy(note = "Groceries"))
            repeatRuleRepository.upsert(
                testRule("rent", now.toLocalDate().toEpochDays().toLong(), money(65_000), anchorDay = 1)
                    .copy(note = "Rent"),
            )
        }
        waitFor("Rent")
        shown("Groceries").assertIsDisplayed()

        shown("Rent")
        rule.onAllNodesWithText("Log")[0].performClick()
        waitFor("Save")
        rule.onNodeWithText("Save").performClick()

        // REQ-UI-5 C1: the toast names what was saved, on Home.
        rule.waitUntilAtLeastOneExists(hasText("Expense saved · $650", substring = true), WAIT_MILLIS)
        rule.waitUntil(WAIT_MILLIS) { 65_000L in savedAmounts() }
        assertEquals(2, savedAmounts().size)
        rule.waitUntilExactlyOneExists(hasTestTag("home_list"), WAIT_MILLIS)
        rule.waitUntil(WAIT_MILLIS) { rule.onAllNodesWithText("Due today").fetchSemanticsNodes().isEmpty() }
    }

    // REQ-SYNC-3 C68: Home is open while the budget arrives from another phone.
    @Test
    fun home_showsABudgetFromAnotherPhoneAtOnce() {
        openHome { financeRecordRepository.upsert(testRecord("groceries", 1_420, Calendar.getInstance())) }
        val card = rule.activity.getString(R.string.home_safe_to_spend_eyebrow)
        assertTrue(rule.onAllNodesWithText(card, ignoreCase = true).fetchSemanticsNodes().isEmpty())

        val row = """["setting",{"id":"monthly_budget:USD","value":"500000","changed_at":9,"changed_by":"other"}]"""
        runBlocking { storage.syncRowRepository.merge(SyncFile("f", "other", BASE_SEGMENT), listOf(row)) }

        rule.waitUntil(WAIT_MILLIS) {
            rule.onAllNodesWithText(card, ignoreCase = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    // REQ-SYNC-3 C73: Home is open while the home currency is changed on another phone.
    @Test
    fun home_showsTheHomeCurrencyFromAnotherPhoneAtOnce() {
        openHome { budgetRepository.setMonthlyBudget(money(500_000)) }
        rule.waitUntil(WAIT_MILLIS) { shows("$") }

        val rows =
            listOf("home_currency" to "THB", "monthly_budget:THB" to "900000").map { (id, value) ->
                """["setting",{"id":"$id","value":"$value","changed_at":9999999999999,"changed_by":"other"}]"""
            }
        runBlocking { storage.syncRowRepository.merge(SyncFile("f", "other", BASE_SEGMENT), rows) }

        rule.waitUntil(WAIT_MILLIS) { shows("฿") && !shows("$") }
    }

    private fun shows(symbol: String): Boolean {
        val nodes = rule.onAllNodesWithText(symbol, substring = true)
        return nodes.fetchSemanticsNodes().isNotEmpty()
    }

    // US-HOME-11 Scenarios 1 and 5: the screen, no sheet; both backs go Home, which shows no name.
    @Test
    fun loans_opensTheScreen_clearsTheDot_andBackIsHomeWithoutANameOnIt() {
        val lent = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -40) }
        openHome {
            financeRecordRepository.upsert(testRecord("groceries", 1_420, Calendar.getInstance()))
            loanRepository.upsert(testLoan("loan", "Dewi", time = lent))
        }
        val dot = "Loans, one is late"
        rule.waitUntil(WAIT_MILLIS) { rule.onAllNodesWithContentDescription(dot).fetchSemanticsNodes().isNotEmpty() }
        assertTrue(rule.onAllNodesWithText("Dewi").fetchSemanticsNodes().isEmpty())
        val onScreenBack = {
            rule.onNodeWithContentDescription("Back").performClick()
            rule.waitForIdle()
        }

        listOf(onScreenBack, ::back).forEach { goBack ->
            rule.onNodeWithTag(shortcutPillTag(HomeShortcut.Debt.name)).performClick()
            waitFor("Dewi")
            rule.onNodeWithTag(LOAN_LIST_TAG).assertIsDisplayed()
            goBack()
            rule.waitUntilExactlyOneExists(hasTestTag("home_list"), WAIT_MILLIS)
            rule.waitUntil(WAIT_MILLIS) { rule.onAllNodesWithText("Dewi").fetchSemanticsNodes().isEmpty() }
            assertTrue(rule.onAllNodesWithContentDescription(dot).fetchSemanticsNodes().isEmpty())
        }
    }

    // US-HOME-11 Scenario 6: a badge beside the name, no card, and the row still opens the friend.
    @Test
    fun friends_marksWhoIsLateBesideTheName_withNoReminderCard() {
        val lent = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -40) }
        val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        openHome {
            financeRecordRepository.upsert(testRecord("groceries", 1_420, Calendar.getInstance()))
            loanRepository.upsert(testLoan("old", "Dewi", time = lent))
            loanRepository.upsert(testLoan("due", "Maya", time = lent).copy(dueEpochMillis = yesterday.timeInMillis))
            loanRepository.upsert(testLoan("new", "Sam", time = Calendar.getInstance()))
        }
        rule.onNodeWithTag(shortcutPillTag(HomeShortcut.Friends.name)).performClick()
        waitFor("Dewi")
        rule.onNode(hasText("Dewi") and hasText("Open 40 days") and hasText("1 loan")).assertIsDisplayed()
        rule.onNode(hasText("Maya") and hasText("Overdue") and hasText("1 loan")).assertIsDisplayed()
        rule.onNode(hasText("Sam") and hasText("1 loan") and !hasText("Open ", substring = true)).assertIsDisplayed()
        rule.onNodeWithText("Remind").assertDoesNotExist()
        rule.onNodeWithText("hasn't paid back", substring = true).assertDoesNotExist()

        rule.onNodeWithText("Maya").performClick()
        waitFor("Settle up")
    }

    // US-HOME-11 Scenario 8: no sheet in between, and both backs return to Home.
    @Test
    fun split_opensANewSplit_andBackIsHome() {
        openHome { financeRecordRepository.upsert(testRecord("groceries", 1_420, Calendar.getInstance())) }
        val onScreenBack = {
            rule.onNodeWithContentDescription("Back").performClick()
            rule.waitForIdle()
        }
        listOf(onScreenBack, ::back).forEach { goBack ->
            rule.waitUntilExactlyOneExists(hasTestTag(shortcutPillTag(HomeShortcut.Split.name)), WAIT_MILLIS)
            rule.onNodeWithTag(shortcutPillTag(HomeShortcut.Split.name)).performClick()
            waitFor("Next")
            rule.onNodeWithText("PEOPLE").assertIsDisplayed()
            goBack()
            rule.waitUntilExactlyOneExists(hasTestTag("home_list"), WAIT_MILLIS)
            rule.waitUntil(WAIT_MILLIS) { rule.onAllNodesWithText("Next").fetchSemanticsNodes().isEmpty() }
        }
    }

    @Test
    fun customizeLink_opensCustomizeHome_andBackReturns() {
        openHome { financeRecordRepository.upsert(testRecord("groceries", 1_420, Calendar.getInstance())) }
        rule.waitUntil(WAIT_MILLIS) {
            runCatching { shown("Customize Home").assertIsDisplayed() }.isSuccess
        }
        shown("Customize Home").performClick()
        waitFor("Reset to the standard Home")
        back()
        rule.waitUntilExactlyOneExists(hasScrollToNodeAction(), WAIT_MILLIS)
        rule.onNodeWithTag("home_list").assertIsDisplayed()
    }
}
