package com.arduia.expense.ui.sharedcost

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.arduia.expense.feature.sharedcost.ui.SharedCostsFlow
import com.arduia.expense.feature.sharedcost.ui.preview.SharedCostHistoryItemUi
import com.arduia.expense.feature.sharedcost.ui.preview.SharedCostParticipantUi
import com.arduia.expense.feature.sharedcost.ui.preview.SharedCostUiState
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.ProAvatarFace
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * REQ-SHC-2 / TD-SHC-1: archive, Archived list, restore, delete forever and the Undo toast.
 * [Store] mirrors the real entry: one all-rows stream split into active and archived, so a move
 * is a single emission and no frame shows the split in neither list.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33])
@Category(ComposeUiTests::class)
class SharedCostArchiveFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun item(
        id: String,
        title: String,
    ) = SharedCostHistoryItemUi(id, title, 2, "$60", "May 24", "$120")

    private fun detail(
        title: String,
        archived: Boolean,
    ) = SharedCostUiState(
        rawTotal = "120",
        note = title,
        peopleCount = 2,
        participants = listOf(SharedCostParticipantUi("You", "$60"), SharedCostParticipantUi("Person 2", "$60")),
        shareRaws = listOf("60", "60"),
        isArchived = archived,
    )

    private class Store(
        active: List<SharedCostHistoryItemUi>,
        archived: List<SharedCostHistoryItemUi>,
    ) {
        var active by mutableStateOf(active)
        var archived by mutableStateOf(archived)
        val archivedIds = mutableListOf<String>()
        val unarchivedIds = mutableListOf<String>()
        val deletedIds = mutableListOf<String>()

        fun archive(id: String) {
            val moved = active.first { it.id == id }
            archivedIds += id
            active = active - moved
            archived = listOf(moved) + archived
        }

        fun unarchive(id: String) {
            val moved = archived.first { it.id == id }
            unarchivedIds += id
            archived = archived - moved
            active = listOf(moved) + active
        }

        fun delete(id: String) {
            deletedIds += id
            active = active.filterNot { it.id == id }
            archived = archived.filterNot { it.id == id }
        }
    }

    private fun settle() {
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(1_000)
        rule.waitForIdle()
    }

    private val dinner = item("1", "Dinner at Nobu")
    private val ski = item("a1", "Ski weekend")
    private val concert = item("a2", "Concert tickets")

    private var dismissals = 0

    private fun setFlow(store: Store) {
        rule.setContent {
            ProExpenseTheme {
                SharedCostsFlow(
                    onDismiss = { dismissals++ },
                    history = store.active,
                    archivedHistory = store.archived,
                    sharedCostDetails =
                        (
                            store.active.map { it.id to detail(it.title, false) } +
                                store.archived.map { it.id to detail(it.title, true) }
                        ).toMap(),
                    onArchiveSplit = store::archive,
                    onUnarchiveSplit = store::unarchive,
                    onDeleteSplit = store::delete,
                )
            }
        }
    }

    // US-SHC-5 archive scenario / T3: opening Archived never shows an empty state while rows exist.
    @Test
    fun openArchived_showsArchivedRows_neverTheEmptyState() {
        setFlow(Store(listOf(dinner), listOf(ski, concert)))
        rule.mainClock.autoAdvance = false
        rule.onNodeWithContentDescription("Archived splits").performClick()
        repeat(40) {
            rule.mainClock.advanceTimeByFrame()
            rule.onAllNodesWithText("Nothing archived").assertCountEquals(0)
        }
        rule.mainClock.autoAdvance = true
        rule.onNodeWithText("Ski weekend").assertExists()
        rule.onNodeWithText("Concert tickets").assertExists()
        rule.onNodeWithText("Dinner at Nobu").assertDoesNotExist()
    }

    @Test
    fun archivedList_backReturnsToHistory() {
        setFlow(Store(listOf(dinner), listOf(ski)))
        rule.onNodeWithContentDescription("Archived splits").performClick()
        rule.onNodeWithText("Ski weekend").assertExists()
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        settle()
        rule.onNodeWithText("Dinner at Nobu").assertExists()
    }

    @Test
    fun emptyArchived_showsNothingArchived() {
        setFlow(Store(listOf(dinner), emptyList()))
        rule.onNodeWithContentDescription("Archived splits").performClick()
        rule.onNodeWithText("Nothing archived").assertExists()
    }

    // T1 + T2: archive from the summary shows the Undo toast; Undo restores the same split.
    @Test
    fun archiveThenUndo_returnsTheSplit_andNeverEmptiesBothLists() {
        val store = Store(listOf(dinner, item("2", "Taxi home")), emptyList())
        setFlow(store)
        rule.onNodeWithText("Dinner at Nobu").performClick()
        rule.onNodeWithContentDescription("More").performClick()
        rule.onNodeWithText("Archive").performClick()
        rule.mainClock.autoAdvance = false
        rule.mainClock.advanceTimeBy(1_000)
        rule.onAllNodesWithText("Archive").onLast().performClick()
        repeat(30) {
            rule.mainClock.advanceTimeByFrame()
            rule.onAllNodesWithText("No splits yet").assertCountEquals(0)
        }
        rule.mainClock.autoAdvance = true
        assertEquals(listOf("1"), store.archivedIds)
        rule.onNodeWithText("Undo").assertExists()
        rule.onNodeWithText("Undo").performClick()
        assertEquals(listOf("1"), store.unarchivedIds)
        rule.onNodeWithText("Dinner at Nobu").assertExists()
    }

    private fun swipe(
        title: String,
        part: Float = 1f,
    ) = rule.onNodeWithText(title).performTouchInput {
        down(centerRight)
        repeat(20) { moveBy(Offset(-width * part / 20, 0f)) }
        // Resting before the finger leaves, so that only the distance counts.
        advanceEventTime(500)
        move()
        up()
    }

    private fun settledFrames(check: () -> Unit) {
        rule.mainClock.autoAdvance = false
        repeat(60) {
            rule.mainClock.advanceTimeByFrame()
            check()
        }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
    }

    private fun confirmArchive() {
        rule.onNodeWithText("Archive this split?").assertIsDisplayed()
        rule.onNodeWithText("Archive").performClick()
    }

    // REQ-SHC-4 R10, C14, C15
    @Test
    fun swipingARow_asksFirst_thenArchives_andUndoBringsItBackAsItWas() {
        val store = Store(listOf(dinner, item("2", "Taxi home")), emptyList())
        setFlow(store)
        val before = rule.onNodeWithText("Dinner at Nobu").getUnclippedBoundsInRoot()
        swipe("Dinner at Nobu")
        settledFrames { rule.onNodeWithText("Dinner at Nobu").assertExists() }
        assertEquals(emptyList<String>(), store.archivedIds)
        assertEquals(before, rule.onNodeWithText("Dinner at Nobu").getUnclippedBoundsInRoot())
        rule.onNodeWithText("“Dinner at Nobu” will be hidden", substring = true).assertIsDisplayed()

        rule.mainClock.autoAdvance = false
        confirmArchive()
        settledFrames {
            // Neither an empty list nor a question about nothing while it fades.
            rule.onAllNodesWithText("No splits yet").assertCountEquals(0)
            rule.onAllNodesWithText("“” will be hidden", substring = true).assertCountEquals(0)
        }
        assertEquals(listOf("1"), store.archivedIds)
        assertEquals(emptyList<String>(), store.deletedIds)
        rule.onNodeWithText("Archive this split?").assertDoesNotExist()
        rule.onNodeWithText("Dinner at Nobu").assertDoesNotExist()
        rule.onNodeWithText("Archived “Dinner at Nobu”").assertExists()
        rule.onNodeWithText("Undo").performClick()
        settle()
        assertEquals(listOf("1"), store.unarchivedIds)
        assertEquals(before, rule.onNodeWithText("Dinner at Nobu").getUnclippedBoundsInRoot())
    }

    // C18
    @Test
    fun cancelAndBack_closeTheQuestion_andChangeNothing() {
        val store = Store(listOf(dinner), emptyList())
        setFlow(store)
        val closing =
            listOf<() -> Unit>(
                { rule.onNodeWithText("Cancel").performClick() },
                { rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() } },
            )
        closing.forEach { close ->
            swipe("Dinner at Nobu")
            settle()
            rule.onNodeWithText("Archive this split?").assertIsDisplayed()
            close()
            settle()
            rule.onNodeWithText("Archive this split?").assertDoesNotExist()
            rule.onNodeWithText("Dinner at Nobu").assertIsDisplayed()
        }
        assertEquals(emptyList<String>(), store.archivedIds)
        assertEquals(0, dismissals)
    }

    // The delete question is closed by back too, before the page under it.
    @Test
    fun backOnTheDeleteQuestion_staysOnTheSplit() {
        val store = Store(listOf(dinner), emptyList())
        setFlow(store)
        rule.onNodeWithText("Dinner at Nobu").performClick()
        rule.onNodeWithContentDescription("More").performClick()
        rule.onNodeWithText("Delete").performClick()
        settle()
        rule.onNodeWithText("Delete this split?").assertIsDisplayed()
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        settle()
        rule.onNodeWithText("Delete this split?").assertDoesNotExist()
        rule.onNodeWithContentDescription("More").assertIsDisplayed()
        assertEquals(emptyList<String>(), store.deletedIds)
    }

    // C16
    @Test
    fun aShortSwipe_changesNothing() {
        val store = Store(listOf(dinner), emptyList())
        setFlow(store)
        swipe("Dinner at Nobu", part = 0.3f)
        settle()
        rule.onNodeWithText("Archive this split?").assertDoesNotExist()
        assertEquals(emptyList<String>(), store.archivedIds)
        rule.onNodeWithText("Dinner at Nobu").assertIsDisplayed()
    }

    // C17: the empty list comes only once the row has left.
    @Test
    fun swipingTheOnlyRow_endsInTheEmptyList_andUndoFillsItAgain() {
        val store = Store(listOf(dinner), emptyList())
        setFlow(store)
        swipe("Dinner at Nobu")
        settle()
        rule.mainClock.autoAdvance = false
        confirmArchive()
        settledFrames {
            val rows = rule.onAllNodesWithText("Dinner at Nobu").fetchSemanticsNodes().size
            val empty = rule.onAllNodesWithText("No splits yet").fetchSemanticsNodes().size
            assertEquals(1, rows + empty)
        }
        rule.onNodeWithText("No splits yet").assertExists()
        rule.onNodeWithText("Undo").performClick()
        settle()
        rule.onNodeWithText("Dinner at Nobu").assertExists()
    }

    // Without a finger that can swipe: the same action from the screen reader's menu.
    @Test
    fun archivingIsAnActionForTheScreenReader() {
        val store = Store(listOf(dinner), emptyList())
        setFlow(store)
        val actions =
            rule
                .onNodeWithText("Dinner at Nobu")
                .assertHasClickAction()
                .fetchSemanticsNode()
                .config[SemanticsActions.CustomActions]
        rule.runOnUiThread { actions.single { it.label == "Archive" }.action() }
        settle()
        assertEquals(emptyList<String>(), store.archivedIds)
        confirmArchive()
        settle()
        assertEquals(listOf("1"), store.archivedIds)
    }

    // The question and the message use the name the row shows.
    @Test
    fun aSplitWithoutAName_isCalledByItsPeople() {
        val faces = listOf("Ben", "Mira", "Person 4").map { ProAvatarFace(it, it.take(1)) }
        val split = item("1", "Ben, Mira").copy(more = 1, isNamed = false, faces = faces)
        setFlow(Store(listOf(split), emptyList()))
        swipe("Ben, Mira, Person 4")
        settle()
        rule.onNodeWithText("“Ben, Mira +1” will be hidden", substring = true).assertIsDisplayed()
        confirmArchive()
        settle()
        rule.onNodeWithText("Archived “Ben, Mira +1”").assertExists()
    }

    // T4: restoring the last archived split lands on History (not an empty Archived list).
    @Test
    fun restoreLastArchived_landsOnHistoryWithoutAnEmptyFlash() {
        val store = Store(listOf(dinner), listOf(ski))
        setFlow(store)
        rule.onNodeWithContentDescription("Archived splits").performClick()
        rule.onNodeWithText("Ski weekend").performClick()
        rule.onNodeWithContentDescription("More").performClick()
        settle()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithText("Restore").performClick()
        repeat(40) {
            rule.mainClock.advanceTimeByFrame()
            rule.onAllNodesWithText("Nothing archived").assertCountEquals(0)
        }
        rule.mainClock.autoAdvance = true
        assertEquals(listOf("a1"), store.unarchivedIds)
        rule.onNodeWithText("Ski weekend").assertExists()
        rule.onNodeWithText("Dinner at Nobu").assertExists()
    }

    // T4 with more archived: restoring one returns to the Archived list that still holds the rest.
    @Test
    fun restoreNotLast_returnsToArchivedList() {
        val store = Store(emptyList(), listOf(ski, concert))
        setFlow(store)
        rule.onNodeWithContentDescription("Archived splits").performClick()
        rule.onNodeWithText("Ski weekend").performClick()
        rule.onNodeWithContentDescription("More").performClick()
        rule.onNodeWithText("Restore").performClick()
        rule.onNodeWithText("Concert tickets").assertExists()
        rule.onNodeWithText("Ski weekend").assertDoesNotExist()
    }

    // T5: Delete forever asks first, with its own copy, then removes the split.
    @Test
    fun deleteForever_confirmsThenRemoves() {
        val store = Store(listOf(dinner), listOf(ski))
        setFlow(store)
        rule.onNodeWithContentDescription("Archived splits").performClick()
        rule.onNodeWithText("Ski weekend").performClick()
        rule.onNodeWithContentDescription("More").performClick()
        rule.onNodeWithText("Delete forever").performClick()
        rule.onNodeWithText("Delete forever?").assertExists()
        assertEquals(emptyList<String>(), store.deletedIds)
        rule.onAllNodesWithText("Delete forever").onLast().performClick()
        assertEquals(listOf("a1"), store.deletedIds)
        rule.onNodeWithText("Dinner at Nobu").assertExists()
    }

    // Summary of an archived split goes back to Archived, not History.
    @Test
    fun archivedSummary_backGoesToArchivedList() {
        setFlow(Store(listOf(dinner), listOf(ski, concert)))
        rule.onNodeWithContentDescription("Archived splits").performClick()
        rule.onNodeWithText("Ski weekend").performClick()
        settle()
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        settle()
        rule.onNodeWithText("Concert tickets").assertExists()
        rule.onNodeWithText("Dinner at Nobu").assertDoesNotExist()
    }
}
