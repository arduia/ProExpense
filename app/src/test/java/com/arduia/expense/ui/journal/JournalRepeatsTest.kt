package com.arduia.expense.ui.journal

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.arduia.expense.domain.RepeatFrequency
import com.arduia.expense.feature.history.ui.JournalFlow
import com.arduia.expense.feature.history.ui.JournalFlowActions
import com.arduia.expense.feature.history.ui.JournalFlowUi
import com.arduia.expense.feature.history.ui.JournalRepeatControl
import com.arduia.expense.feature.history.ui.JournalRepeatUi
import com.arduia.expense.feature.history.ui.preview.previewJournalWeek
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private class FakeRepeatControl : JournalRepeatControl {
    val state = MutableStateFlow(JournalRepeatUi(null))
    val sets = mutableListOf<Pair<String, RepeatFrequency?>>()

    override fun observe(recordId: String): Flow<JournalRepeatUi> = state

    override suspend fun set(
        recordId: String,
        frequency: RepeatFrequency?,
    ) {
        sets += recordId to frequency
        state.value = JournalRepeatUi(frequency, frequency?.let { "Jun 25" })
    }
}

/** REQ-PRD-1 R4 — Journal detail Repeats (spec 06 ❽ ❾). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class JournalRepeatsTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val control = FakeRepeatControl()

    private fun render(rowId: String = "t1") {
        rule.setContent {
            ProExpenseTheme {
                JournalFlow(
                    ui = JournalFlowUi(list = previewJournalWeek),
                    actions = JournalFlowActions(),
                    selectedTab = HomeNavTab.Journal,
                    onTabSelected = {},
                    onAddClick = {},
                    initialSelectedRowId = rowId,
                    repeatControl = control,
                )
            }
        }
    }

    private fun openMenu() = rule.onNodeWithContentDescription("More").performClick()

    private fun openRepeats() {
        openMenu()
        rule.onNodeWithTag("journal_repeats_row").performClick()
    }

    // US-HIS-9 Scenario 6, REQ-HIS-3 C11: a repeating entry says so on its page, and the menu agrees.
    @Test
    fun repeats_isOnThePageAndInTheMenu_withTheSameChoice() {
        control.state.value = JournalRepeatUi(RepeatFrequency.MONTHLY, "Jun 25")
        render()
        rule.onAllNodesWithText("Monthly · Next: Jun 25").assertCountEquals(1)
        openMenu()
        rule.onAllNodesWithText("Monthly · Next: Jun 25").assertCountEquals(2)
    }

    // REQ-HIS-3 R9: an entry that does not repeat has no Repeats row; the menu offers it.
    @Test
    fun anEntryThatDoesNotRepeat_offersItInTheMenuOnly() {
        render()
        rule.onAllNodesWithText("Repeats").assertCountEquals(0)
        openMenu()
        rule.onNodeWithTag("journal_repeats_row").assertIsDisplayed()
    }

    // US-HIS-9 Scenario 1: choosing Monthly saves at once and the row shows the next date.
    @Test
    fun choosingMonthly_savesAndShowsTheNextDate() {
        render()
        openRepeats()
        rule.onNodeWithTag("journal_repeats_option_MONTHLY").performClick()
        rule.waitForIdle()

        assertEquals(listOf("t1" to RepeatFrequency.MONTHLY), control.sets)
        rule.onNodeWithText("Next: Jun 25. In short months it falls on the last day.").assertIsDisplayed()
    }

    // ❾: Stop repeating stops the rule and closes the sheet.
    @Test
    fun stopRepeating_stopsAndClosesTheSheet() {
        control.state.value = JournalRepeatUi(RepeatFrequency.MONTHLY, "Jun 25")
        render()
        openRepeats()
        rule.onNodeWithText("Stop repeating").performClick()
        rule.waitForIdle()

        assertEquals(listOf("t1" to null), control.sets)
        rule.onAllNodesWithText("Stop repeating").assertCountEquals(0)
    }

    // ❾: back closes the sheet first; the detail stays.
    @Test
    fun back_closesTheSheetBeforeTheDetail() {
        render()
        openRepeats()
        rule.waitForIdle()
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()

        rule.onAllNodesWithTag("journal_repeats_option_MONTHLY").assertCountEquals(0)
        rule.onNodeWithText("Log again").assertIsDisplayed()
    }

    // US-HIS-9 Scenario 3: only expenses repeat, so an income's menu has no Repeats.
    @Test
    fun nonExpenseRows_haveNoRepeats() {
        render(rowId = "y2")
        openMenu()
        rule.onNodeWithText("Cancel").assertIsDisplayed()
        rule.onAllNodesWithTag("journal_repeats_row").assertCountEquals(0)
    }

    // ❾ D9: the delete dialog of a repeating entry says its repeat stops too.
    @Test
    fun deleteDialog_ofARepeatingEntry_saysTheRepeatStops() {
        control.state.value = JournalRepeatUi(RepeatFrequency.MONTHLY, "Jun 25")
        render()
        openMenu()
        rule.onNodeWithText("Delete expense").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Its repeat stops too.", substring = true).assertIsDisplayed()
    }
}
