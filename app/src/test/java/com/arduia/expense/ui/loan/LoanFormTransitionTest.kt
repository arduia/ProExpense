package com.arduia.expense.ui.loan

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.arduia.expense.feature.loan.ui.LOAN_EMPTY_TAG
import com.arduia.expense.feature.loan.ui.LOAN_FORM_TAG
import com.arduia.expense.feature.loan.ui.LOAN_LIST_TAG
import com.arduia.expense.feature.loan.ui.LoanFlow
import com.arduia.expense.feature.loan.ui.preview.LoanListUiState
import com.arduia.expense.feature.loan.ui.preview.LoanSide
import com.arduia.expense.feature.loan.ui.preview.previewLoanLent
import com.arduia.expense.feature.loan.ui.preview.previewLoanNone
import com.arduia.expense.feature.loan.ui.preview.previewLoanOwe
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Every state between a tap and the settled page of Loans (US-LOAN-1 Scenarios 3–4, US-LOAN-2 Scenarios 3–6). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class LoanFormTransitionTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var lent by mutableStateOf(previewLoanLent)
    private var owe by mutableStateOf(previewLoanOwe)
    private var dismissed = 0
    private val saved = mutableListOf<LoanSide>()

    private val noneLent = previewLoanNone
    private val noneOwe = previewLoanNone.copy(side = LoanSide.Owe)

    private fun LoanListUiState.reading() = copy(isLoading = true)

    private fun show(startWithAdd: Boolean = false) = rule.setContent { Flow(startWithAdd) }

    @androidx.compose.runtime.Composable
    private fun Flow(startWithAdd: Boolean = false) =
        ProExpenseTheme {
            LoanFlow(
                onDismiss = { dismissed++ },
                lentState = lent,
                oweState = owe,
                onSaveRecord = { side, _, _, _, _, _ -> saved += side },
                startWithAdd = startWithAdd,
            )
        }

    private fun systemBack() = rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }

    private fun onScreenBack() = rule.onNodeWithContentDescription("Back").performClick()

    private fun has(tag: String) = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    private fun hasText(text: String) = rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    /** Runs [action] and reads the screen on every frame until it rests. */
    private fun <T> frames(
        read: () -> T,
        action: () -> Unit,
    ): List<T> {
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        action()
        val seen = mutableListOf<T>()
        repeat(FRAMES) {
            rule.mainClock.advanceTimeByFrame()
            seen += read()
        }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        return seen
    }

    private fun fillIn() {
        rule.onAllNodes(hasSetTextAction())[0].performTextInput("Mira")
        rule.onAllNodes(hasSetTextAction())[1].performTextInput("20")
        rule.waitForIdle()
    }

    @Test
    fun newLoan_bothBacks_returnToTheList() {
        show()
        listOf(::onScreenBack, ::systemBack).forEach { back ->
            rule.onNodeWithText("New loan").performClick()
            rule.waitForIdle()
            rule.onNodeWithTag(LOAN_FORM_TAG).assertIsDisplayed()
            rule.onNodeWithTag(LOAN_LIST_TAG).assertDoesNotExist()
            back()
            rule.waitForIdle()
            rule.onNodeWithTag(LOAN_LIST_TAG).assertIsDisplayed()
            rule.onNodeWithTag(LOAN_FORM_TAG).assertDoesNotExist()
        }
        assertEquals(0, dismissed)
        assertEquals(emptyList<LoanSide>(), saved)
    }

    @Test
    fun edit_bothBacks_returnToTheLoan_neverTheList() {
        show()
        rule.onNodeWithText("Maya").performClick()
        listOf(::onScreenBack, ::systemBack).forEach { back ->
            rule.onNodeWithText("Edit").performClick()
            rule.waitForIdle()
            rule.onNodeWithText("Edit record").assertIsDisplayed()
            val lists = frames({ has(LOAN_LIST_TAG) }) { back() }
            assertFalse(lists.any { it })
            rule.onNodeWithText("Mark as settled").assertIsDisplayed()
        }
    }

    @Test
    fun edit_namesTheSide_andOffersNoSwitch() {
        show()
        rule.onNodeWithText("I Owe").performClick()
        rule.onNodeWithText("David").performClick()
        rule.onNodeWithText("Edit").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("I Owe").assertIsDisplayed()
        rule.onNodeWithText("I Lent").assertDoesNotExist()
    }

    @Test
    fun openedFromHome_backLeaves_andTheListNeverShows() {
        show(startWithAdd = true)
        listOf(::onScreenBack, ::systemBack).forEachIndexed { index, back ->
            val lists = frames({ has(LOAN_LIST_TAG) }) { back() }
            assertFalse(lists.any { it })
            assertEquals(index + 1, dismissed)
        }
    }

    @Test
    fun save_tappedAgainWhileTheFormSlidesAway_savesOnce() {
        show()
        rule.onNodeWithText("I Owe").performClick()
        rule.onNodeWithText("New loan").performClick()
        rule.waitForIdle()
        fillIn()
        frames({ }) {
            rule.onNodeWithText("Save record").performClick()
            rule.mainClock.advanceTimeByFrame()
            rule.onNodeWithText("Save record").performClick()
        }
        assertEquals(listOf(LoanSide.Owe), saved)
        rule.onNodeWithText("David").assertIsDisplayed()
    }

    @Test
    fun firstLoanSaved_theListIsNeverCalledEmpty_whileTheLoanIsOnItsWay() {
        lent = noneLent
        owe = noneOwe
        show()
        rule.onNodeWithTag(LOAN_EMPTY_TAG).assertIsDisplayed()
        rule.onAllNodesWithText("New loan")[0].performClick()
        rule.waitForIdle()
        fillIn()
        val empties = frames({ has(LOAN_EMPTY_TAG) }) { rule.onNodeWithText("Save record").performClick() }
        // The list that was left behind is gone with the form, so any empty message now is a new claim.
        assertFalse(empties.any { it })
        lent = previewLoanLent
        rule.waitForIdle()
        rule.onNodeWithText("John").assertIsDisplayed()

        lent = noneLent
        rule.waitForIdle()
        rule.onNodeWithTag(LOAN_EMPTY_TAG).assertIsDisplayed()
    }

    @Test
    fun opening_saysNothingBeforeTheLoansAreRead() {
        lent = noneLent.reading()
        owe = noneOwe.reading()
        show()
        rule.onNodeWithTag(LOAN_EMPTY_TAG).assertDoesNotExist()
        val steps =
            frames({
                if (has(LOAN_EMPTY_TAG)) {
                    "empty"
                } else if (hasText("John")) {
                    "list"
                } else {
                    "reading"
                }
            }) {
                lent = previewLoanLent
                owe = previewLoanOwe
            }
        assertEquals(listOf("list"), steps.distinct().filter { it != "reading" })
    }

    @Test
    fun opening_withOnlyBorrowedLoans_showsIOwe_withoutShowingILentFirst() {
        lent = noneLent.reading()
        owe = noneOwe.reading()
        show()
        val steps =
            frames({
                if (has(LOAN_EMPTY_TAG)) {
                    "empty"
                } else if (hasText("David")) {
                    "owe"
                } else {
                    "reading"
                }
            }) {
                lent = noneLent
                owe = previewLoanOwe
            }
        assertEquals(listOf("owe"), steps.distinct().filter { it != "reading" })

        // The side stays when what decided it changes.
        lent = previewLoanLent
        owe = noneOwe
        rule.waitForIdle()
        rule.onNodeWithTag(LOAN_EMPTY_TAG).assertIsDisplayed()
        rule.onNodeWithText("You owe nothing").assertIsDisplayed()
        rule.onNodeWithText("I Lent").performClick()
        rule.onNodeWithText("John").assertIsDisplayed()
    }

    @Test
    fun backOnTheDueDatePicker_closesOnlyThePicker() {
        show()
        rule.onNodeWithText("New loan").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("None").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Due date").assertIsDisplayed()
        systemBack()
        rule.waitForIdle()
        rule.onNodeWithText("Due date").assertDoesNotExist()
        rule.onNodeWithTag(LOAN_FORM_TAG).assertIsDisplayed()
    }

    @Test
    fun turningThePhone_keepsTheFormAndWhatWasTyped() {
        val restoration = StateRestorationTester(rule)
        restoration.setContent { Flow() }
        rule.onNodeWithText("New loan").performClick()
        rule.waitForIdle()
        fillIn()
        restoration.emulateSavedInstanceStateRestore()
        rule.onNodeWithTag(LOAN_FORM_TAG).assertIsDisplayed()
        rule.onNodeWithText("Mira").assertIsDisplayed()
        rule.onNodeWithText("$20").assertIsDisplayed()
    }

    private companion object {
        const val FRAMES = 60
    }
}
