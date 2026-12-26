package com.arduia.expense.ui.more

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import com.arduia.expense.data.BudgetRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Money
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.FeatureUiRegistry
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.koin.compose.KoinApplication
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-NAV-1 C2 (R3, R4): back from a More sub-screen returns to the More hub, not Home. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class MoreFlowBackTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun systemBack() = rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }

    private var tabChanges = 0

    private fun setMore(budget: BudgetRepository = FakeBudgetRepository()) {
        rule.setContent {
            KoinApplication(application = { modules(moreFlowTestModule(budget = budget)) }) {
                ProExpenseTheme {
                    MoreFlow(
                        features = FeatureUiRegistry(),
                        selectedTab = HomeNavTab.More,
                        onTabSelected = { tabChanges++ },
                        onAddClick = {},
                        onLoanClick = {},
                        onSharedClick = {},
                        pinConfigured = false,
                    )
                }
            }
        }
    }

    private fun open(row: String) {
        rule.onNodeWithText(row).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
    }

    @Test
    fun c2_languageStep_systemBack_returnsToHub() {
        setMore()
        open("Language")
        rule.onNodeWithText("ไทย").assertIsDisplayed()

        systemBack()
        rule.waitForIdle()

        rule.onNodeWithText("ไทย").assertDoesNotExist()
        rule.onNodeWithText("Language").assertIsDisplayed()
        assert(tabChanges == 0) { "back from a sub-step must not switch tabs" }
    }

    // REQ-UI-6 C13, C14: back leaves the keypad first, then the budget, then nothing of it is left behind.
    @Test
    fun budget_editStep_backReturnsToTheAmount_andThenToHub() {
        setMore()
        open("Monthly budget")
        listOf("9", "0", "0", "Save").forEach {
            rule.onNodeWithText(it).performClick()
            rule.waitForIdle()
        }
        rule.onNodeWithText("$900.00").assertIsDisplayed()
        rule.onNodeWithText("Edit budget").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("7").assertIsDisplayed()

        systemBack()
        rule.waitForIdle()
        rule.onNodeWithText("7").assertDoesNotExist()
        rule.onNodeWithText("$900.00").assertIsDisplayed()

        systemBack()
        rule.waitForIdle()
        rule.onNodeWithText("Edit budget").assertDoesNotExist()
        rule.onNodeWithText("Language").assertIsDisplayed()
        assert(tabChanges == 0) { "back from the budget must not switch tabs" }
    }

    // REQ-UI-6 C24: a budget that could not be read is read again when its screen opens, never taken for "off".
    @Test
    fun budget_thatCouldNotBeRead_isReadAgainWhenItsScreenOpens() {
        val saved = Money(Amount(250_000), CurrencyCode("USD"))
        val answers = ArrayDeque(listOf(Result.Error("unreadable"), Result.Success(saved)))
        setMore(
            object : BudgetRepository {
                override suspend fun getMonthlyBudget(): Result<Money?> = answers.removeFirst()

                override suspend fun setMonthlyBudget(money: Money?): Result<Unit> = Result.Success(Unit)
            },
        )
        rule.waitForIdle()
        open("Monthly budget")
        rule.onNodeWithText("$2,500.00").assertIsDisplayed()
        rule.onNodeWithText("Edit budget").assertIsDisplayed()
    }
}
