package com.arduia.expense.ui.logging

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.arduia.expense.feature.logging.ui.QuickLogFlow
import com.arduia.expense.feature.logging.ui.preview.ExpenseEntryState
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// US-PLN-1 Scenario 23 (C23) — REQ-PLN-1 E5: an expense recorded for a plan item keeps amount and note.
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class LockedItemExpenseTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun savedAfterKeyTap(locked: Boolean): ExpenseEntryState? {
        var saved: ExpenseEntryState? = null
        rule.setContent {
            ProExpenseTheme {
                QuickLogFlow(
                    onDismiss = {},
                    startState = ExpenseEntryState(rawAmount = "850", note = "Catering"),
                    onSaved = { saved = it },
                    persistDraft = false,
                    amountAndNoteLocked = locked,
                )
            }
        }
        rule.onNodeWithText("5").performClick()
        rule.onNodeWithText("Save").performClick()
        rule.waitForIdle()
        return saved
    }

    @Test
    fun locked_amount_ignores_keys() {
        assertEquals("850", savedAfterKeyTap(locked = true)?.rawAmount)
    }

    @Test
    fun ordinary_expense_amount_stays_editable() {
        assertEquals("8505", savedAfterKeyTap(locked = false)?.rawAmount)
    }

    private fun noteHasSetText(locked: Boolean): Boolean {
        rule.setContent {
            ProExpenseTheme {
                QuickLogFlow(
                    onDismiss = {},
                    startState = ExpenseEntryState(rawAmount = "850", note = "Catering"),
                    persistDraft = false,
                    amountAndNoteLocked = locked,
                )
            }
        }
        rule.onNodeWithText("Next >").performClick()
        return SemanticsActions.SetText in rule.onNodeWithText("Catering").fetchSemanticsNode().config
    }

    @Test
    fun locked_note_is_read_only() {
        assertEquals(false, noteHasSetText(locked = true))
    }

    @Test
    fun ordinary_note_stays_editable() {
        assertEquals(true, noteHasSetText(locked = false))
    }
}
