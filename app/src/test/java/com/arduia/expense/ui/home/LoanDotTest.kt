package com.arduia.expense.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * REQ-HOME-4 C27, R26: the dot on Loan shows for a late loan, clears when the sheet opens, and returns only for
 * another.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class LoanDotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val now = at(25)

    private fun host() =
        HomeHost(
            HomeLayoutStore(rule.activity),
            mutableStateOf<String?>(null),
            mutableStateOf(false),
        )

    @Test
    fun c27_loanTurnsLateAtThirtyDays_orWhenItIsDue() {
        val old = testLoan("old", "Dewi", time = at(24, java.util.Calendar.APRIL))
        val recent = testLoan("recent", "Sam", time = at(1))
        val due = testLoan("due", "Aiko", time = at(20)).copy(dueEpochMillis = at(25, hour = 20).timeInMillis)
        val borrowed =
            old.copy(
                id =
                    com.arduia.expense.domain
                        .LoanId("borrowed"),
                direction = LoanDirection.I_OWE,
            )
        assertEquals(setOf("old", "due"), lateLoanIds(ledgerOf(old, recent, due, borrowed), now))
        assertNull(lateLoanIds(null, now))
    }

    @Test
    fun c27_openingTheSheetClearsTheDot_untilAnotherLoanIsLate() {
        val late = testLoan("old", "Dewi", time = at(1, java.util.Calendar.APRIL))
        val host = host()
        rule.setContent {
            ProExpenseTheme {
                HomeMoneySheetHost(host, ledgerOf(late), CurrencyCode("USD"), now, object : MoneySheetActions {})
            }
        }
        rule.waitForIdle()
        assertTrue(host.showsLoanDot(setOf("old")))

        host.isLoanSheetOpen = true
        rule.waitForIdle()
        assertFalse(host.showsLoanDot(setOf("old")))
        assertFalse("still clear after a restart", host().showsLoanDot(setOf("old")))
        assertTrue(host.showsLoanDot(setOf("old", "new")))
    }

    @Test
    fun theDotIsReadOut() {
        rule.setContent { ProExpenseTheme { HomeScreenContent(previewHomeNoBudget, HomeActions()) } }
        rule.onNodeWithContentDescription("Loans, one is late").assertIsDisplayed()
    }
}
