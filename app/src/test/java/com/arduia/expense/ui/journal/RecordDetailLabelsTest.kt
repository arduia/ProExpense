package com.arduia.expense.ui.journal

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.RecordType
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProArtboard
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** REQ-HIS-3 C1 to C4, C12, C17: what an entry's page says is what was recorded. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
@Category(ComposeUiTests::class)
class RecordDetailLabelsTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val lunch = journalRecord("r1", "Lunch with M.")

    // Opened as from a plan, which can show an entry of any date.
    private fun open(record: FinanceRecord): JournalTabHarness {
        val journal = JournalTabHarness(rule, FakeJournalRecords(record))
        journal.openFromPlan("r1")
        return journal
    }

    private fun isShown(text: String) = rule.onNodeWithText(text).assertExists()

    private fun money(
        cents: Long,
        currency: String,
    ) = Money(Amount(cents), CurrencyCode(currency))

    @Test
    fun anEntryInTheHomeCurrency_hasNoHomeLine() {
        open(lunch)
        listOf("Expense", "$12.40", "Food", "Lunch with M.").forEach(::isShown)
        rule.onAllNodesWithText("≈", substring = true).assertCountEquals(0)
        // The current year goes without saying.
        rule.onAllNodesWithText("${journalToday.year}", substring = true).assertCountEquals(0)
    }

    @Test
    fun aForeignEntry_showsItsRecordedHomeAmountAndRate() {
        open(lunch.copy(money = money(4500, "EUR"), homeCurrencyMoney = money(4860, "USD")))
        isShown("€45")
        isShown("≈ $48.60 · 1 EUR = 1.08 USD")
    }

    @Test
    fun aVerySmallRate_keepsItsDigits() {
        open(lunch.copy(money = money(5_000_000, "IDR"), homeCurrencyMoney = money(305, "USD")))
        rule.onNodeWithText("1 IDR = 0.000061 USD", substring = true).assertExists()
    }

    @Test
    fun anIncome_saysSo() {
        open(lunch.copy(type = RecordType.INCOME))
        isShown("Income")
        isShown("+$12.40")
        rule.onAllNodesWithText("Expense").assertCountEquals(0)
    }

    @Test
    fun anOlderEntry_saysItsYear() {
        open(journalRecord("r1", "Lunch", LocalDate(2024, 5, 20)))
        isShown("Mon · May 20, 2024 · 12:00 PM")
    }
}
