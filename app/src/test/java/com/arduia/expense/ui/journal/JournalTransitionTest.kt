package com.arduia.expense.ui.journal

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import com.arduia.expense.date.CalendarStart
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.feature.history.JournalWeek
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.DATE_RANGE_USE_TAG
import com.arduia.expense.ui.theme.ProArtboard
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.minus
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * TD-HIS-1 state matrix on the real screen, frame by frame: whatever is asked for, the old entries stay
 * until the new ones are read, and an empty or error message appears only once that is true.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
@Category(ComposeUiTests::class)
class JournalTransitionTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun open(vararg records: FinanceRecord): JournalTabHarness {
        val journal = JournalTabHarness(rule, FakeJournalRecords(*records))
        journal.acting { journal.open() }
        return journal
    }

    private fun isShown(text: String) = rule.onNodeWithText(text).assertExists()

    private fun SemanticsNode.textMatches(label: Regex) =
        config.getOrNull(SemanticsProperties.Text).orEmpty().any { label.matches(it.text) }

    private fun isGone(text: String) = rule.onAllNodesWithText(text).assertCountEquals(0)

    @Test
    fun openingTheJournal_saysNothingIsThereOnlyOnceRead() {
        open()
        isShown("No entries yet")
    }

    @Test
    fun aFailedFirstRead_isAnError_andTryAgainRecovers() {
        val records = FakeJournalRecords(journalRecord("r1", "Sushi dinner")).apply { fails = true }
        val journal = JournalTabHarness(rule, records)
        journal.acting { journal.open() }
        isShown("Couldn’t open your entries")
        isGone("No entries yet")

        records.fails = false
        rule.onNodeWithText("Try again").performClick()
        rule.waitForIdle()
        isShown("Sushi dinner")
    }

    @Test
    fun changingWeek_keepsTheOldEntriesUntilTheNewOnesAreRead() {
        val journal = open(journalRecord("r1", "Sushi dinner"), journalRecord("r2", "Train ticket", lastWeekMonday))

        journal.acting(whileWaiting = { isShown("Sushi dinner") }) {
            rule.onNodeWithContentDescription("Previous week").performClick()
        }

        isShown("Train ticket")
        isGone("Sushi dinner")
    }

    // REQ-MORE-4 C15
    @Test
    fun choosingAnotherFirstDay_keepsTheOldEntriesUntilTheNewWeekIsRead() {
        val journal = open(journalRecord("r1", "Sushi dinner"))

        fun isWeekFrom(firstDay: Int) {
            val start = JournalWeek.weekStart(journalToday, firstDay)
            val month = SimpleDateFormat("MMM", Locale.getDefault()).format(java.sql.Date.valueOf(start.toString()))
            val label = Regex("$month 0?${start.dayOfMonth} – .*")
            val matches = SemanticsMatcher("text matches $label") { it.textMatches(label) }
            rule.onAllNodes(matches, useUnmergedTree = true).onFirst().assertExists()
        }

        journal.acting(whileWaiting = {
            isShown("Sushi dinner")
            isWeekFrom(firstDay = 1)
        }) { journal.calendarStart = CalendarStart(firstDayOfWeek = 3) }

        isShown("Sushi dinner")
        isWeekFrom(firstDay = 3)
    }

    // REQ-HIS-2 C19: the days run ahead, the list follows in one step.
    @Test
    fun spinningToAnotherWeek_keepsTheOldEntriesUntilThatDayIsRead() {
        val aWeekAgo = journalToday.minus(7, DateTimeUnit.DAY)
        val journal = open(journalRecord("r1", "Sushi dinner"), journalRecord("r2", "Train ticket", aWeekAgo))

        journal.acting(whileWaiting = {
            isShown("Sushi dinner")
            isShown("–")
        }) { spinBackAWeek() }

        isShown("Train ticket")
        isGone("Sushi dinner")
        isGone("–")
    }

    // REQ-HIS-2 C20
    @Test
    fun whenTheDayCannotBeRead_theOldEntriesStay_withAMessage() {
        val records = FakeJournalRecords(journalRecord("r1", "Sushi dinner"))
        val journal = JournalTabHarness(rule, records)
        journal.acting { journal.open() }
        records.fails = true
        journal.acting { spinBackAWeek() }
        isShown("Sushi dinner")
        rule.onNodeWithText("Couldn’t", substring = true).assertExists()
        isGone("–")
    }

    /** The same weekday a week ago is in last week, whatever day the tests run on. */
    private fun spinBackAWeek() =
        rule.onNode(isDaySpinner).performTouchInput {
            swipe(center, center + Offset(width.toFloat(), 0f), durationMillis = 2_000)
        }

    @Test
    fun anEmptyWeek_saysSoOnlyOnceRead_andGoToOpensTheLastEntrysWeek() {
        val journal = open(journalRecord("r2", "Train ticket", lastWeekMonday))
        isShown("Nothing logged this week")

        journal.acting(forbidden = journalEmptyMessages - "Nothing logged") {
            rule.onNodeWithText("Go to ", substring = true).performClick()
        }
        isShown("Train ticket")
    }

    @Test
    fun filtering_keepsTheOldEntries_thenShowsTheMatches() {
        val journal =
            open(journalRecord("r1", "Sushi dinner"), journalRecord("r2", "Bus to office", categoryId = "transport"))

        journal.acting(whileWaiting = { isShown("Sushi dinner") }) { rule.onNodeWithText("Transport").performClick() }
        isShown("Bus to office")
        isGone("Sushi dinner")

        // The only chosen chip lets go again.
        journal.acting { rule.onNodeWithText("Transport").performClick() }
        isShown("Sushi dinner")
    }

    @Test
    fun aFilterThatMatchesNothing_saysSoOnlyOnceRead_andClears() {
        val journal = open(journalRecord("r1", "Sushi dinner"))

        journal.acting(whileWaiting = { isShown("Sushi dinner") }) { rule.onNodeWithText("Transport").performClick() }
        isShown("Nothing in this filter this week")

        journal.acting(forbidden = journalEmptyMessages - "Nothing in this filter") {
            rule.onNodeWithText("Clear filter").performClick()
        }
        isShown("Sushi dinner")
    }

    @Test
    fun searching_showsMatchesOrNoMatches_onlyOnceFinished() {
        val journal = open(journalRecord("r1", "Sushi dinner"), journalRecord("r2", "Train ticket", lastWeekMonday))
        rule.onNodeWithContentDescription("Search").performClick()
        rule.waitForIdle()

        journal.acting { rule.onNode(hasSetTextAction()).performTextInput("train") }
        isShown("Train ticket")

        journal.acting(whileWaiting = { isShown("Train ticket") }) {
            rule.onNode(hasSetTextAction()).performTextInput("zz")
        }
        rule.onNodeWithText("No matches for", substring = true).assertExists()
    }

    @Test
    fun aDateRange_keepsTheOldEntries_andClearingItReturnsToTheWeek() {
        val journal = open(journalRecord("r1", "Sushi dinner"))
        rule.onNodeWithContentDescription("Filter by date range").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Last month").performClick()
        rule.waitForIdle()

        journal.acting(whileWaiting = { isShown("Sushi dinner") }) {
            rule.onNodeWithTag(DATE_RANGE_USE_TAG).performClick()
        }
        isShown("Nothing in these dates")

        journal.acting(forbidden = journalEmptyMessages - "Nothing in these dates") {
            rule.onNodeWithText("Clear").performClick()
        }
        // The range ended in an earlier month, so its last week is shown next, not today's.
        isGone("Nothing in these dates")
        // In the first days of a month that week can still be this one, which has no way back to offer.
        val rangeEnd = journalToday.minus(journalToday.dayOfMonth, DateTimeUnit.DAY)
        val weekShown = JournalWeek.weekStart(rangeEnd, journal.calendarStart.firstDayOfWeek)
        if (JournalWeek.isCurrentWeek(weekShown, journalToday)) isGone("This week") else isShown("This week")
    }

    @Test
    fun aDeleteElsewhere_movesTheListWithoutBlankingIt() {
        val sushi = journalRecord("r1", "Sushi dinner")
        val journal = open(sushi, journalRecord("r2", "Bus to office"))

        journal.acting(whileWaiting = { isShown("Sushi dinner") }) { journal.records.replaceWith(sushi) }

        isShown("Sushi dinner")
        isGone("Bus to office")
    }
}
