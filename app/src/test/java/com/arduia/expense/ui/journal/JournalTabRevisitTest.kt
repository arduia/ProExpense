package com.arduia.expense.ui.journal

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.arduia.expense.feature.history.JournalWeek
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.DateZone
import com.arduia.expense.ui.design.PlatformDateFormatter
import com.arduia.expense.ui.theme.ProArtboard
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The Journal's state outlives its tab (US-HIS-1): coming back shows the loaded week at once, without
 * reading it again, while the filter ends with the visit (US-HIS-2).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    // State-retention across tab switches touches lifecycle/state-saving, which has genuinely
    // shifted across Android versions — check min SDK (24), a milestone (30), and target (36).
    sdk = [24, 30, 36],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class JournalTabRevisitTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val todayLabel
        get() = PlatformDateFormatter.shortDateLabel(JournalWeek.utcMidnightMillis(journalToday), DateZone.Utc, false)

    private fun open(vararg records: com.arduia.expense.domain.FinanceRecord) =
        JournalTabHarness(rule, FakeJournalRecords(*records)).also {
            it.open()
            rule.waitForIdle()
        }

    @Test
    fun reselectingJournalTab_showsTheLoadedWeekWithoutReadingItAgain() {
        val journal = open(journalRecord("r1", "Sushi dinner"))
        rule.onNodeWithText("Sushi dinner").assertIsDisplayed()
        val reads = journal.records.reads

        journal.visible = false
        rule.waitForIdle()
        journal.visible = true

        rule.onNodeWithText("Sushi dinner").assertIsDisplayed()
        assertEquals("The revisit read the entries again", reads, journal.records.reads)
    }

    // REQ-HOME-2 R17 (C21): Home's caption opens Journal on that one day, with nothing filtered out.
    @Test
    fun showDay_opensThatDaysWeekWithTheDayChosen() {
        val journal = open(journalRecord("r1", "Sushi dinner"), journalRecord("r2", "Train ticket", lastWeekMonday))
        rule.onNodeWithText("Transport").performClick()

        rule.runOnUiThread {
            journal.state.showDay(lastWeekMonday.year, lastWeekMonday.monthNumber, lastWeekMonday.dayOfMonth)
        }
        rule.waitForIdle()

        rule.onNodeWithText("Train ticket").assertIsDisplayed()
        rule.onNodeWithText("Sushi dinner").assertDoesNotExist()
        rule.onNodeWithText("This week").assertIsDisplayed()
    }

    // REQ-UI-3 R3 (C5): holding a day chooses it and reports its date.
    @Test
    fun holdingADay_choosesItAndReportsItsDate() {
        val journal = open(journalRecord("r1", "Sushi dinner"))

        rule.onNodeWithContentDescription(todayLabel).performTouchInput { longClick() }
        rule.waitForIdle()

        assertEquals(listOf(journalToday), journal.addedFor)
        rule.onNodeWithContentDescription(todayLabel).assertIsSelected()
    }

    @Test
    fun leavingTheJournal_clearsTheFilterAndKeepsTheWeek() {
        val journal = open(journalRecord("r1", "Sushi dinner"), journalRecord("r2", "Train ticket", lastWeekMonday))
        rule.onNodeWithContentDescription("Previous week").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Transport").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Train ticket").assertDoesNotExist()

        rule.runOnUiThread { journal.state.leave() }
        rule.waitForIdle()

        rule.onNodeWithText("Train ticket").assertIsDisplayed()
    }
}
