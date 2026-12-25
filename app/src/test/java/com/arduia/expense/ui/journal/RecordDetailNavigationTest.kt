package com.arduia.expense.ui.journal

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.domain.LoanId
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanType
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.theme.ProArtboard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** REQ-HIS-3: where every way off an entry's page leads, and that each layer closes on its own. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
@Category(ComposeUiTests::class)
class RecordDetailNavigationTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val dollars = CurrencyCode("USD")
    private val lunch = journalRecord("r1", "Lunch for Sam")

    private fun harness(
        link: RecordLink = RecordLink.None,
        note: String = "Lunch for Sam",
    ) = JournalTabHarness(rule, FakeJournalRecords(lunch.copy(note = note, link = link)))

    private fun isShown(text: String) = rule.onNodeWithText(text).assertExists()

    private fun isGone(text: String) = rule.onAllNodesWithText(text).assertCountEquals(0)

    private fun openMenu() {
        rule.onNodeWithContentDescription("More").performClick()
        rule.waitForIdle()
    }

    // R5: Edit is on the page and Log again in its menu, for the entry shown.
    @Test
    fun editAndLogAgain_openTheFormForThisEntry() {
        val journal = harness()
        journal.open("r1")
        rule.onNodeWithText("Edit").performClick()
        openMenu()
        rule.onNodeWithText("Log again").performClick()
        rule.waitForIdle()
        isGone("Delete expense")
        assertEquals(listOf("r1"), journal.edited)
        assertEquals(listOf("r1"), journal.loggedAgain)

        // C8: the page is still there when the form closes without saving.
        isShown("Close")
        assertEquals(1, journal.records.stored.size)
    }

    @Test
    fun editAndLogAgain_workFromAPlanToo() {
        val journal = harness()
        journal.openFromPlan("r1")
        rule.onNodeWithText("Edit").performClick()
        openMenu()
        rule.onNodeWithText("Log again").performClick()
        rule.waitForIdle()
        isGone("Delete expense")
        assertEquals(listOf("r1"), journal.edited)
        assertEquals(listOf("r1"), journal.loggedAgain)
    }

    // C20: Close leads where back does, and writes nothing.
    @Test
    fun close_returnsToTheJournalList() {
        val journal = harness()
        journal.open()
        rule.onNodeWithText("Lunch for Sam").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Close").performClick()
        rule.waitForIdle()
        isGone("Close")
        isShown("Lunch for Sam")
        assertNull(journal.tab)
        assertEquals(0, journal.records.writes)
    }

    @Test
    fun close_returnsToHome_forAnEntryOpenedThere() {
        val journal = harness()
        journal.open("r1")
        rule.onNodeWithText("Close").performClick()
        rule.waitForIdle()
        isGone("Close")
        assertEquals(HomeNavTab.Home, journal.tab)
    }

    @Test
    fun close_leavesAnEntryOpenedFromAPlan() {
        val journal = harness()
        journal.openFromPlan("r1")
        rule.onNodeWithText("Close").performClick()
        assertEquals(1, journal.left)
        assertEquals(0, journal.records.writes)
    }

    // C5: the category is never repeated as if it were a note.
    @Test
    fun anEntryWithoutANote_offersToAddOne() {
        harness(note = "").open("r1")
        isShown("Add a note")
        rule.onAllNodesWithText("Food").assertCountEquals(1)
    }

    // C10: the note of an expense that pays for a plan item is shown but fixed.
    @Test
    fun aNoteThatBelongsToAPlanItem_isFixed() {
        val journal = harness(RecordLink.ToPlan(PlanId("p1")))
        journal.planList = listOf(Plan(PlanId("p1"), "Wedding", PlanType.EVENT, dollars, limitCents = 100_000))
        journal.lockedNotes = setOf("r1")
        journal.open("r1")

        rule.onNodeWithText("Lunch for Sam").assertHasNoClickAction()
        isShown("Part of slot")
        isGone("Linked to")
    }

    @Test
    fun anyOtherNote_opensItsEditor() {
        harness().open("r1")
        rule.onNodeWithText("Lunch for Sam").assertHasClickAction().performClick()
        rule.waitForIdle()
        isShown("Edit note")
    }

    // C18: a loan opens from the page, and the page is still below it.
    @Test
    fun linkedTo_opensTheLoan() {
        val journal = harness(RecordLink.ToLoan(LoanId("d1")))
        journal.loanList =
            listOf(
                Loan(
                    LoanId("d1"),
                    "Sam",
                    Money(Amount(2000), dollars),
                    LoanDirection.OWED_TO_ME,
                    recordedAtEpochMillis = lunch.recordedAtEpochMillis,
                ),
            )
        journal.open("r1")
        rule.onNodeWithText("Loan · ", substring = true).assertExists()
        rule.onNodeWithText("Sam").performClick()
        assertEquals(listOf("d1"), journal.openedLoans)
        isShown("Close")
    }

    // C13: Cancel changes nothing.
    @Test
    fun cancellingADelete_changesNothing() {
        val journal = harness()
        journal.open("r1")
        openMenu()
        rule.onNodeWithText("Delete expense").performClick()
        rule.waitForIdle()
        isShown("Delete this expense?")
        rule.onNodeWithText("Cancel").performClick()
        rule.waitForIdle()

        isGone("Delete this expense?")
        isShown("Close")
        assertEquals(0, journal.records.writes)
    }

    // Back closes one layer at a time: question, menu, note, then the page.
    @Test
    fun back_closesOneLayerAtATime() {
        val journal = harness()
        journal.open("r1")

        openMenu()
        rule.onNodeWithText("Delete expense").performClick()
        rule.waitForIdle()
        journal.back()
        isGone("Delete this expense?")
        isShown("Close")

        openMenu()
        journal.back()
        isGone("Delete expense")
        isShown("Close")

        rule.onNodeWithText("Lunch for Sam").performClick()
        rule.waitForIdle()
        journal.back()
        isGone("Save note")
        isShown("Close")

        journal.back()
        isGone("Close")
        isShown("Lunch for Sam")
    }

    // A note left unsaved is let go, as in the list's Quick note.
    @Test
    fun aDismissedNote_startsAgainFromTheRecordedOne() {
        val journal = harness()
        journal.open("r1")
        rule.onNodeWithText("Lunch for Sam").performClick()
        rule.waitForIdle()
        rule.onNode(hasSetTextAction()).performTextReplacement("Something else")
        journal.back()
        isShown("Lunch for Sam")
        isGone("Something else")
        rule.onNodeWithText("Lunch for Sam").performClick()
        rule.waitForIdle()
        isGone("Something else")
    }

    // C7: an imported note over the limit is shown in full and can only get shorter.
    @Test
    fun aNoteOverTheLimit_canBeShortenedButNotGrow() {
        val imported = "a".repeat(350)
        val journal = harness(note = imported)
        journal.open("r1")
        rule.onNodeWithText(imported).performClick()
        rule.waitForIdle()
        rule.onNode(hasSetTextAction()).performTextReplacement("a".repeat(351))
        isShown("350/200")
        rule.onNode(hasSetTextAction()).performTextReplacement("a".repeat(300))
        isShown("300/200")
    }

    // The two buttons and the facts share one width and height each.
    @Test
    fun siblingsShareOneSize() {
        harness().open("r1")
        val edit = rule.onNodeWithText("Edit").getUnclippedBoundsInRoot()
        val close = rule.onNodeWithText("Close").getUnclippedBoundsInRoot()
        assertEquals(edit.bottom - edit.top, close.bottom - close.top)
        assertEquals((edit.right - edit.left).value, (close.right - close.left).value, 1f)
        assertTrue("Edit comes first, Close at the end", edit.right < close.left)
        val rows = listOf("Category", "Date", "Note").map { rule.onNodeWithText(it).getUnclippedBoundsInRoot() }
        assertEquals(1, rows.map { (it.bottom - it.top).value.toInt() }.distinct().size)
    }
}
