package com.arduia.expense.ui.logging

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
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

// REQ-UI-5 R3, R7 / US-LOG-1: a failed save keeps the form, and says so again on every failed try.
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class FailedSaveTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun everyFailedTry_saysSo_andKeepsTheForm() {
        var failedSaves by mutableIntStateOf(0)
        val tried = mutableListOf<String>()
        rule.setContent {
            ProExpenseTheme {
                QuickLogFlow(
                    onDismiss = {},
                    startState = ExpenseEntryState(rawAmount = "850"),
                    onSaved = {
                        tried += it.rawAmount
                        failedSaves++
                    },
                    persistDraft = false,
                    failedSaves = failedSaves,
                )
            }
        }
        repeat(2) {
            rule.onNodeWithText("Save").performClick()
            rule.onNodeWithText(MESSAGE).assertIsDisplayed()
            rule.mainClock.advanceTimeBy(LONGER_THAN_THE_TOAST)
            rule.onAllNodesWithText(MESSAGE).assertCountEquals(0)
        }
        assertEquals(listOf("850", "850"), tried)
    }

    private companion object {
        const val MESSAGE = "Couldn't save. Try again."
        const val LONGER_THAN_THE_TOAST = 6_000L
    }
}
