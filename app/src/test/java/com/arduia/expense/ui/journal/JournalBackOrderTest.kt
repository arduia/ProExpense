package com.arduia.expense.ui.journal

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.feature.history.JournalWeek
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.DateZone
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.PlatformDateFormatter
import com.arduia.expense.ui.theme.ProArtboard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** REQ-HIS-2: back undoes one step at a time — entry, search, then the chosen day — before leaving the tab. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
@Category(ComposeUiTests::class)
class JournalBackOrderTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun open(
        vararg records: FinanceRecord,
        initialRow: String? = null,
    ) = JournalTabHarness(rule, FakeJournalRecords(*records)).also {
        it.open(initialRow)
        rule.waitForIdle()
    }

    private val today
        get() = PlatformDateFormatter.shortDateLabel(JournalWeek.utcMidnightMillis(journalToday), DateZone.Utc, false)

    @Test
    fun backStepsFromEntryToSearchToDayToWeek() {
        val journal = open(journalRecord("r1", "Sushi dinner"), journalRecord("r2", "Train ticket", lastWeekMonday))
        rule.onNodeWithContentDescription(today).performClick()
        rule.onNodeWithContentDescription("Search").performClick()
        rule.waitForIdle()
        rule.onNode(hasSetTextAction()).performTextInput("train")
        rule.mainClock.advanceTimeBy(1_000)
        rule.onNodeWithText("Train ticket").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Log again").assertExists()

        journal.back()
        rule.onNode(hasSetTextAction()).assertExists()
        rule.onNodeWithText("Train ticket").assertExists()

        journal.back()
        rule.onAllNodesWithContentDescription("Clear search").assertCountEquals(0)
        rule.onNodeWithText("Sushi dinner").assertExists()
        assertNull(journal.tab)

        journal.back()
        rule.onNodeWithText("Previous week").assertExists()
    }

    // The search was used, so it is offered the next time.
    @Test
    fun aSearchIsOfferedAgainOnceItsKeyWasPressed() {
        open(journalRecord("r1", "Sushi dinner"))
        rule.onNodeWithContentDescription("Search").performClick()
        rule.waitForIdle()
        rule.onNode(hasSetTextAction()).performTextInput("sushi")
        rule.onNode(hasSetTextAction()).performImeAction()
        rule.waitForIdle()
        rule.onNodeWithText("Cancel").performClick()
        rule.waitForIdle()

        rule.onNodeWithContentDescription("Search").performClick()
        rule.waitForIdle()

        rule.onNodeWithText("Recent searches").assertExists()
        rule.onNodeWithContentDescription("Remove sushi").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Recent searches").assertDoesNotExist()
    }

    // Opened from Home: any entry shows, whatever week is loaded, and back returns to Home.
    @Test
    fun anEntryOpenedFromHome_showsAtOnce_andBackReturnsHome() {
        val journal = open(journalRecord("r2", "Train ticket", lastWeekMonday), initialRow = "r2")
        rule.onNodeWithText("Train ticket").assertExists()

        journal.back()

        assertEquals(HomeNavTab.Home, journal.tab)
    }

    @Test
    fun anEntryDeletedElsewhere_closesItsScreen() {
        val sushi = journalRecord("r1", "Sushi dinner")
        val journal = open(sushi, journalRecord("r2", "Bus to office"))
        rule.onNodeWithText("Bus to office").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Log again").assertExists()

        journal.records.replaceWith(sushi)
        rule.waitForIdle()

        rule.onNodeWithText("Log again").assertDoesNotExist()
        rule.onNodeWithText("Sushi dinner").assertExists()
    }
}
