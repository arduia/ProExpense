package com.arduia.expense.ui.more

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Money
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-UI-6 R8–R10 (C12–C16, C22–C24) and the budget rows of the state matrix (T1–T5). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class BudgetScreenTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var budget by mutableStateOf<BudgetOnScreen>(BudgetOnScreen.Known(usd(250_000)))
    private val saves = mutableListOf<Money?>()
    private var answer: CompletableDeferred<Boolean>? = null
    private var isSaved = true
    private var left = 0

    private fun usd(cents: Long) = Money(Amount(cents), CurrencyCode("USD"))

    private val content: @androidx.compose.runtime.Composable () -> Unit = {
        ProExpenseTheme {
            MoreBudgetScreen(
                budget = budget,
                homeCurrency = CurrencyCode("USD"),
                onSave = { money ->
                    saves += money
                    val isDone = answer?.await() ?: isSaved
                    if (isDone) budget = BudgetOnScreen.Known(money)
                    isDone
                },
                onBack = { left++ },
            )
        }
    }

    private fun tap(vararg texts: String) =
        texts.forEach {
            rule.onNodeWithText(it).performClick()
            rule.waitForIdle()
        }

    private fun toggle() {
        rule.onNode(isToggleable()).performClick()
        rule.waitForIdle()
    }

    private fun backspace(times: Int) =
        repeat(times) {
            rule.onNodeWithContentDescription("Backspace", ignoreCase = true).performClick()
        }

    private fun systemBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    private fun assertAmountStep(amount: String?) {
        rule.onNodeWithText("7").assertDoesNotExist()
        if (amount == null) {
            rule.onNode(isToggleable()).assertIsOff()
            rule.onNodeWithText("Edit budget").assertDoesNotExist()
        } else {
            rule.onNode(isToggleable()).assertIsOn()
            rule.onNodeWithText(amount).assertIsDisplayed()
            rule.onNodeWithText("Edit budget").assertIsDisplayed()
        }
    }

    private fun assertKeypad(
        title: String,
        amount: String,
    ) {
        rule.onNodeWithText(title).assertIsDisplayed()
        rule.onNodeWithText(amount).assertIsDisplayed()
        rule.onNodeWithText("7").assertIsDisplayed()
        rule.onNode(isToggleable()).assertDoesNotExist()
    }

    // C12, C13
    @Test
    fun edit_andSave_returnsToTheNewAmount() {
        rule.setContent(content)
        assertAmountStep("\$2,500.00")
        tap("Edit budget")
        assertKeypad("Edit budget", "\$2,500")
        backspace(3)
        tap("7", "5", "0", "Save")
        assertEquals(listOf(usd(275_000)), saves)
        assertAmountStep("\$2,750.00")
        assertEquals(0, left)
    }

    // C14
    @Test
    fun edit_andBack_changesNothing_onScreenAndSystemBackAlike() {
        rule.setContent(content)
        tap("Edit budget", "9")
        systemBack()
        assertAmountStep("\$2,500.00")
        tap("Edit budget")
        assertKeypad("Edit budget", "\$2,500")
        rule.onNodeWithContentDescription("Back").performClick()
        rule.waitForIdle()
        assertAmountStep("\$2,500.00")
        assertEquals(emptyList<Money?>(), saves)
        assertEquals(0, left)
        systemBack()
        assertEquals(1, left)
    }

    // C15
    @Test
    fun atZero_saveIsDisabled() {
        rule.setContent(content)
        tap("Edit budget")
        backspace(4)
        rule.onNodeWithText("Save").assertIsNotEnabled()
        tap("Save")
        assertEquals(emptyList<Money?>(), saves)
    }

    // C16
    @Test
    fun withoutABudget_opensOnTheKeypad_andBackLeaves() {
        budget = BudgetOnScreen.Known(null)
        rule.setContent(content)
        assertKeypad("Set a budget", "\$0")
        rule.onNodeWithText("Resets automatically on the 1st of each month").assertIsDisplayed()
        systemBack()
        assertEquals(1, left)
        assertEquals(emptyList<Money?>(), saves)
    }

    @Test
    fun theFirstBudget_isShownAfterSave_andIsThenEditedInTwoSteps() {
        budget = BudgetOnScreen.Known(null)
        rule.setContent(content)
        tap("9", "0", "Save")
        assertAmountStep("\$90.00")
        assertEquals(0, left)
        tap("Edit budget")
        systemBack()
        assertAmountStep("\$90.00")
        assertEquals(0, left)
    }

    // C22
    @Test
    fun switchedOff_andOnAgain_opensAnEmptyKeypad_andBackLeavesItOff() {
        rule.setContent(content)
        toggle()
        assertEquals(listOf<Money?>(null), saves)
        assertAmountStep(null)
        toggle()
        assertKeypad("Set a budget", "\$0")
        systemBack()
        assertAmountStep(null)
        assertEquals(0, left)
        assertEquals(1, saves.size)
    }

    // C23
    @Test
    fun aFailedSave_keepsTheTypedAmount_andSaysSo() {
        isSaved = false
        rule.setContent(content)
        tap("Edit budget")
        backspace(3)
        rule.onNodeWithText("7").performClick()
        rule.onNodeWithText("Save").performClick()
        rule.waitForIdle()
        rule.onNodeWithText(NOT_SAVED).assertExists()
        assertKeypad("Edit budget", "\$27")
        systemBack()
        assertAmountStep("\$2,500.00")
    }

    @Test
    fun aFailedSwitchOff_putsTheSwitchBack_andSaysSo() {
        answer = CompletableDeferred()
        rule.setContent(content)
        toggle()
        assertAmountStep(null)
        answer?.complete(false)
        rule.waitForIdle()
        assertAmountStep("\$2,500.00")
        rule.onNodeWithText(NOT_SAVED).assertExists()
    }

    @Test
    fun whileSaving_aSecondTapDoesNothing_andTheOldAmountIsNeverShown() {
        answer = CompletableDeferred()
        rule.setContent(content)
        tap("Edit budget", "0", "Save", "Save")
        assertEquals(1, saves.size)
        assertKeypad("Edit budget", "\$25,000")
        answer?.complete(true)
        rule.waitForIdle()
        assertAmountStep("\$25,000.00")
    }

    // C24
    @Test
    fun untilTheBudgetIsKnown_nothingPretendsToBeIt() {
        budget = BudgetOnScreen.Reading
        rule.setContent(content)
        rule.onNodeWithText("Monthly budget").assertIsDisplayed()
        rule.onNodeWithText("7").assertDoesNotExist()
        rule.onNode(isToggleable()).assertDoesNotExist()
        budget = BudgetOnScreen.Known(usd(250_000))
        rule.waitForIdle()
        assertAmountStep("\$2,500.00")
    }

    @Test
    fun theTypedAmount_survivesARestartOfTheApp() {
        val restoration = StateRestorationTester(rule)
        restoration.setContent(content)
        tap("Edit budget", "9")
        restoration.emulateSavedInstanceStateRestore()
        assertKeypad("Edit budget", "\$25,009")
        systemBack()
        assertAmountStep("\$2,500.00")
    }

    private companion object {
        const val NOT_SAVED = "Couldn’t save your budget. Try again."
    }
}
