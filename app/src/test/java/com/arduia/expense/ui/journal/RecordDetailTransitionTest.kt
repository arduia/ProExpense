package com.arduia.expense.ui.journal

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.theme.ProArtboard
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** TD-HIS-2 state matrix, frame by frame: what an entry's page shows between an action and its result. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
@Category(ComposeUiTests::class)
class RecordDetailTransitionTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val records = FakeJournalRecords(journalRecord("r1", "Sushi dinner"), journalRecord("r2", "Train ticket"))
    private val journal = JournalTabHarness(rule, records)

    private fun count(text: String) = rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().size

    private fun isShown(text: String) = rule.onNodeWithText(text).assertExists()

    private fun isGone(text: String) = rule.onAllNodesWithText(text).assertCountEquals(0)

    private fun noteInStorage(id: String = "r1") = records.stored.first { it.id.value == id }.note

    /** Runs [action], then checks every frame of the next second. */
    private fun everyFrame(
        action: () -> Unit,
        check: (frame: Int) -> Unit,
    ) {
        rule.mainClock.autoAdvance = false
        action()
        repeat(FRAMES) { frame ->
            rule.mainClock.advanceTimeByFrame()
            check(frame)
        }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
    }

    private fun writeNote(
        text: String,
        current: String = "Sushi dinner",
    ) {
        rule.onNodeWithText(current).performClick()
        rule.waitForIdle()
        rule.onNode(hasSetTextAction()).performTextReplacement(text)
        rule.waitForIdle()
    }

    private fun askToDelete() {
        rule.onNodeWithContentDescription("More").performClick()
        rule.onNodeWithText("Delete expense").performClick()
        rule.waitForIdle()
    }

    // C6: the page follows each save, and never says there is no note while there is one.
    @Test
    fun savingANote_showsItAtOnce_andClearingItOffersToAddOne() {
        journal.open("r1")
        writeNote("  Sushi with Ana ")

        everyFrame({ rule.onNodeWithText("Save note").performClick() }) { frame ->
            assertEquals("Frame $frame offers to add a note", 0, count("Add a note"))
        }
        isShown("Sushi with Ana")
        isGone("Save note")
        assertEquals("Sushi with Ana", noteInStorage())

        writeNote("", current = "Sushi with Ana")
        rule.onNodeWithText("Save note").performClick()
        rule.waitForIdle()
        isShown("Add a note")
        assertNull(noteInStorage())
    }

    @Test
    fun whileANoteIsBeingSaved_theSheetStays_andItIsSavedOnce() {
        journal.open("r1")
        writeNote("Sushi with Ana")
        val held = CompletableDeferred<Unit>()
        records.writeGate = held

        rule.onNodeWithText("Save note").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Save note").assertIsNotEnabled()
        journal.back()
        rule.onNodeWithText("Save note").assertExists()

        // The old note never comes back once the sheet starts to close.
        everyFrame({ held.complete(Unit) }) { frame ->
            assertEquals("Frame $frame shows the old note", 0, count("Sushi dinner"))
        }
        isGone("Save note")
        isShown("Sushi with Ana")
        assertEquals(1, records.writes)
    }

    // C15: a save that does not work keeps the text and says so; trying again works.
    @Test
    fun aNoteThatCannotBeSaved_keepsTheText_andTryAgainWorks() {
        journal.open("r1")
        records.writesFail = true
        writeNote("Sushi with Ana")
        rule.onNodeWithText("Save note").performClick()
        rule.waitForIdle()

        isShown("Couldn’t save the note. Try again.")
        rule.onNode(hasSetTextAction()).assertExists()
        isShown("Sushi with Ana")

        records.writesFail = false
        rule.onNodeWithText("Save note").assertIsEnabled().performClick()
        rule.waitForIdle()
        isGone("Save note")
        assertEquals("Sushi with Ana", noteInStorage())
    }

    @Test
    fun anUnchangedNote_cannotBeSaved() {
        journal.open("r1")
        rule.onNodeWithText("Sushi dinner").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Save note").assertIsNotEnabled()
    }

    // C14 from a plan: the page keeps its content until it has gone, and leaves once.
    @Test
    fun deletingAnEntryOpenedFromAPlan_neverBlanksThePage() {
        journal.openFromPlan("r1")
        askToDelete()

        everyFrame({ rule.onNodeWithText("Delete").performClick() }) { frame ->
            assertEquals("Frame $frame lost the page", 1, count("Log again"))
        }
        assertEquals(1, journal.left)
        assertEquals(listOf("r2"), records.stored.map { it.id.value })
    }

    @Test
    fun deletingFromTheJournal_goesBackToTheList() {
        journal.open()
        rule.onNodeWithText("Sushi dinner").performClick()
        rule.waitForIdle()
        askToDelete()
        journal.acting { rule.onNodeWithText("Delete").performClick() }

        isGone("Log again")
        isGone("Sushi dinner")
        isShown("Train ticket")
        assertNull(journal.tab)
    }

    // C14 from Home: Home opens the entry inside the Journal tab, and gets the reader back.
    @Test
    fun deletingAnEntryOpenedFromHome_goesBackToHome() {
        journal.open("r1")
        askToDelete()
        journal.acting { rule.onNodeWithText("Delete").performClick() }

        isGone("Log again")
        assertEquals(HomeNavTab.Home, journal.tab)
        assertEquals(listOf("r2"), records.stored.map { it.id.value })
    }

    // While the delete runs, back neither closes the page nor asks for it twice.
    @Test
    fun whileDeleting_backWaitsForTheResult() {
        journal.open("r1")
        askToDelete()
        val held = CompletableDeferred<Unit>()
        records.writeGate = held
        rule.mainClock.autoAdvance = false
        rule.onNodeWithText("Delete").performClick()
        rule.mainClock.advanceTimeBy(1_000)
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.mainClock.advanceTimeBy(1_000)
        isShown("Log again")
        isShown("Delete this expense?")

        held.complete(Unit)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        isGone("Log again")
        assertEquals(1, records.writes)
    }

    // C15: a delete that does not work stays on the page with its message.
    @Test
    fun aDeleteThatDoesNotWork_staysOnThePageAndSaysSo() {
        journal.open("r1")
        records.writesFail = true
        askToDelete()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithText("Delete").performClick()
        rule.mainClock.advanceTimeBy(1_000)

        isShown("Couldn’t delete the expense. Try again.")
        isShown("Log again")
        assertEquals(2, records.stored.size)
        rule.mainClock.autoAdvance = true
    }

    // The edit form saves behind the page: its new values replace the old ones, with nothing in between.
    @Test
    fun anEntryChangedElsewhere_isShownWithoutAGap() {
        journal.open("r1")
        everyFrame(
            { records.replaceWith(journalRecord("r1", "Ramen dinner", cents = 1500), journalRecord("r2", "Train")) },
        ) { frame ->
            assertEquals("Frame $frame offers to add a note", 0, count("Add a note"))
            assertEquals("Frame $frame lost the page", 1, count("Log again"))
        }
        isShown("Ramen dinner")
        isShown("$15")
    }

    private companion object {
        const val FRAMES = 60
    }
}
