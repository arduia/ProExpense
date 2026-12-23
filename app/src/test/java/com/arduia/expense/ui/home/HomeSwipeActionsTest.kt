package com.arduia.expense.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.width
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.preview.HomeUiState
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.absoluteValue

/**
 * REQ-PRD-1 R3, R3a, R4 and REQ-HOME-4 R17, R19 — Home's swipe rows and bills as a user drives them: a swipe only
 * reveals, one row is open at a time, back closes it,
 * actions are TalkBack custom actions, and linked rows stay tap-only (D11).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class HomeSwipeActionsTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val calls = mutableListOf<String>()

    private val rowActions =
        object : HomeRowActions {
            override fun onLogDue(ruleId: String) {
                calls += "log:$ruleId"
            }

            override fun onSkipDue(ruleId: String) {
                calls += "skip:$ruleId"
            }

            override fun onLogAgain(recordId: String) {
                calls += "again:$recordId"
            }

            override fun onEditRecord(recordId: String) {
                calls += "edit:$recordId"
            }

            override fun onDeleteRecord(recordId: String) {
                calls += "delete:$recordId"
            }
        }

    private fun home(
        bills: List<HomeDueItem>? = previewDueItems.take(2),
        today: HomeToday? = previewTodayFull,
    ) = previewHomeBudget.copy(model = previewHomeBudget.model.copy(bills = bills, today = today))

    private fun render(state: HomeUiState = home()) {
        rule.setContent {
            ProExpenseTheme { HomeScreenContent(state = state, actions = HomeActions(rows = rowActions)) }
        }
    }

    private fun scrollTo(tag: String) {
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag(tag))
    }

    private fun recentRow() = rule.onNodeWithText("Lunch")

    // ❻ R3a: swipe left reveals Edit and Delete at two action widths; Delete runs and the row closes.
    @Test
    fun swipeLeft_revealsEditAndDelete_andDeleteRunsThenCloses() {
        render()
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Lunch"))
        recentRow().performTouchInput { swipeLeft() }
        rule.waitForIdle()

        val edit = rule.onNodeWithTag("swipe_action_Edit").getUnclippedBoundsInRoot()
        val delete = rule.onNodeWithTag("swipe_action_Delete").getUnclippedBoundsInRoot()
        assertEquals(88f, edit.width.value, 1f)
        assertEquals(88f, delete.width.value, 1f)

        rule.onNodeWithTag("swipe_action_Delete").performClick()
        rule.waitForIdle()
        assertEquals(listOf("delete:lunch"), calls)
        rule.onAllNodesWithTag("swipe_action_Delete").assertCountEquals(0)
    }

    // ❻ R3: swipe right reveals the single Log again action at its own width.
    @Test
    fun swipeRight_revealsLogAgain() {
        render()
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Lunch"))
        recentRow().performTouchInput { swipeRight() }
        rule.waitForIdle()

        val logAgain = rule.onNodeWithTag("swipe_action_Log again").getUnclippedBoundsInRoot()
        assertEquals(112f, logAgain.width.value, 1f)
        rule.onNodeWithTag("swipe_action_Log again").performClick()
        assertEquals(listOf("again:lunch"), calls)
    }

    // ❺ R3a: a short drag below the threshold snaps back and reveals nothing.
    @Test
    fun shortDrag_snapsBack() {
        render()
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Lunch"))
        val start = recentRow().getUnclippedBoundsInRoot().left
        recentRow().performTouchInput {
            down(center)
            moveBy(Offset(-20f, 0f))
            up()
        }
        rule.waitForIdle()
        assertTrue((recentRow().getUnclippedBoundsInRoot().left - start).value.absoluteValue < 1f)
        rule.onAllNodesWithTag("swipe_action_Delete").assertCountEquals(0)
    }

    // ❼: system back closes an open row first.
    @Test
    fun back_closesTheOpenRowFirst() {
        render()
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Lunch"))
        recentRow().performTouchInput { swipeLeft() }
        rule.waitForIdle()
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        rule.onAllNodesWithTag("swipe_action_Delete").assertCountEquals(0)
        assertTrue(!rule.activity.isFinishing)
    }

    // ❺ R3a: opening a Due row closes the open Recent row — one row open at a time.
    @Test
    fun openingAnotherRow_closesTheFirst() {
        render()
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Lunch"))
        recentRow().performTouchInput { swipeLeft() }
        rule.waitForIdle()
        scrollTo("home_due_row_rent")
        rule.onNodeWithTag("home_due_row_rent").performTouchInput { swipeLeft() }
        rule.waitForIdle()
        rule.onAllNodesWithTag("swipe_action_Delete").assertCountEquals(0)
        rule.onAllNodesWithTag("swipe_action_Skip this time").assertCountEquals(1)
    }

    // ❻ C10b: every action is also a TalkBack custom action; linked debt/split rows have none (D11).
    @Test
    fun plainRowsCarryCustomActions_linkedRowsDoNot() {
        render()
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Loan"))
        val plain =
            rule
                .onNodeWithText("Lunch", useUnmergedTree = false)
                .fetchSemanticsNode()
                .let { node ->
                    generateSequence(node) { it.parent }
                        .firstNotNullOfOrNull { it.config.getOrNull(SemanticsActions.CustomActions) }
                }
        assertEquals(listOf("Log again", "Edit", "Delete"), plain?.map { it.label })
        val linked =
            rule
                .onNodeWithText("Loan")
                .fetchSemanticsNode()
                .let { node ->
                    generateSequence(node) { it.parent }
                        .firstNotNullOfOrNull { it.config.getOrNull(SemanticsActions.CustomActions) }
                }
        assertNull(linked)
    }

    // ❹ R4: on a Due row only swipe left reveals Skip this time; tapping it runs Skip.
    @Test
    fun dueRow_swipeLeftSkips_swipeRightDoesNothing() {
        render()
        scrollTo("home_due_row_rent")
        rule.onNodeWithTag("home_due_row_rent").performTouchInput { swipeRight() }
        rule.waitForIdle()
        rule.onAllNodesWithTag("swipe_action_Skip this time").assertCountEquals(0)

        rule.onNodeWithTag("home_due_row_rent").performTouchInput { swipeLeft() }
        rule.waitForIdle()
        rule.onNodeWithTag("swipe_action_Skip this time").performClick()
        assertEquals(listOf("skip:rent"), calls)
    }

    // R17: three rows, then Show all expands in place; the header counts every bill.
    @Test
    fun bills_collapseAfterThree_andShowAllExpands() {
        render(home(bills = previewDueItems))
        scrollTo("home_due_card")
        rule.onAllNodesWithTag("home_due_row_gym").assertCountEquals(0)
        rule.onNodeWithText("4 due").assertExists()
        rule.onNodeWithText("Show all 4").performClick()
        rule.waitForIdle()
        rule.onAllNodesWithTag("home_due_row_gym").assertCountEquals(1)
        rule.onNodeWithText("Show all 4").assertDoesNotExist()
    }

    @Test
    fun logButton_reportsItsOwnBill() {
        render()
        scrollTo("home_due_card")
        rule.onNodeWithContentDescription("Log Streaming").performClick()
        assertEquals(listOf("log:stream"), calls)
    }

    // R17, R27: no card while the bills load (null) or when none is due (empty).
    @Test
    fun bills_absentWhileLoadingOrEmpty() {
        var state by mutableStateOf(home(bills = null))
        rule.setContent { ProExpenseTheme { HomeScreenContent(state = state, actions = HomeActions()) } }
        rule.onAllNodesWithTag("home_due_card").assertCountEquals(0)
        state = home(bills = emptyList())
        rule.waitForIdle()
        rule.onAllNodesWithTag("home_due_card").assertCountEquals(0)
    }
}
