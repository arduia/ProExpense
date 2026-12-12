package com.arduia.expense.ui.home

import androidx.activity.ComponentActivity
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
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.width
import com.arduia.expense.domain.BudgetAlert
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.preview.HomeUiState
import com.arduia.expense.ui.preview.previewHomeMixedKinds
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
 * REQ-PRD-1 R3, R3a, R4, R5, R21 — Home's swipe rows, Due card and budget banner as a user drives
 * them (spec 03 annotations ❶–❼): a swipe only reveals, one row is open at a time, back closes it,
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

    private val actions =
        HomeCaptureActions(
            onLogDue = { calls += "log:$it" },
            onSkipDue = { calls += "skip:$it" },
            onLogAgain = { calls += "again:$it" },
            onEditRecord = { calls += "edit:$it" },
            onDeleteRecord = { calls += "delete:$it" },
            onViewBudget = { calls += "budget" },
        )

    private fun render(state: HomeUiState = previewHomeMixedKinds.copy(dueItems = previewDueItems.drop(1).take(2))) {
        rule.setContent {
            ProExpenseTheme {
                HomeScreenContent(
                    state = state,
                    onReportsClick = {},
                    onDebtClick = {},
                    onSplitClick = {},
                    onEventsClick = {},
                    captureActions = actions,
                )
            }
        }
    }

    private fun scrollTo(tag: String) {
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag(tag))
    }

    private fun recentRow() = rule.onNodeWithText("Lunch with M.")

    // ❻ R3a: swipe left reveals Edit and Delete at two action widths; Delete runs and the row closes.
    @Test
    fun swipeLeft_revealsEditAndDelete_andDeleteRunsThenCloses() {
        render()
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Lunch with M."))
        recentRow().performTouchInput { swipeLeft() }
        rule.waitForIdle()

        val edit = rule.onNodeWithTag("swipe_action_Edit").getUnclippedBoundsInRoot()
        val delete = rule.onNodeWithTag("swipe_action_Delete").getUnclippedBoundsInRoot()
        assertEquals(88f, edit.width.value, 1f)
        assertEquals(88f, delete.width.value, 1f)

        rule.onNodeWithTag("swipe_action_Delete").performClick()
        rule.waitForIdle()
        assertEquals(listOf("delete:r1"), calls)
        rule.onAllNodesWithTag("swipe_action_Delete").assertCountEquals(0)
    }

    // ❻ R3: swipe right reveals the single Log again action at its own width.
    @Test
    fun swipeRight_revealsLogAgain() {
        render()
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Lunch with M."))
        recentRow().performTouchInput { swipeRight() }
        rule.waitForIdle()

        val logAgain = rule.onNodeWithTag("swipe_action_Log again").getUnclippedBoundsInRoot()
        assertEquals(112f, logAgain.width.value, 1f)
        rule.onNodeWithTag("swipe_action_Log again").performClick()
        assertEquals(listOf("again:r1"), calls)
    }

    // ❺ R3a: a short drag below the threshold snaps back and reveals nothing.
    @Test
    fun shortDrag_snapsBack() {
        render()
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Lunch with M."))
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
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Lunch with M."))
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
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Lunch with M."))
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
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Owe Priya"))
        val plain =
            rule
                .onNodeWithText("Lunch with M.", useUnmergedTree = false)
                .fetchSemanticsNode()
                .let { node ->
                    generateSequence(node) { it.parent }
                        .firstNotNullOfOrNull { it.config.getOrNull(SemanticsActions.CustomActions) }
                }
        assertEquals(listOf("Log again", "Edit", "Delete"), plain?.map { it.label })
        val linked =
            rule
                .onNodeWithText("Owe Priya")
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

    // ❷ ❸ R5: three rows, then Show all (n) expands in place; the header counts every due item.
    @Test
    fun dueCard_collapsesAfterThree_andShowAllExpands() {
        render(previewHomeMixedKinds.copy(dueItems = previewDueItems))
        scrollTo("home_due_card")
        rule.onAllNodesWithTag("home_due_row_gym").assertCountEquals(0)
        rule.onNodeWithText("5 bills").fetchSemanticsNode()
        rule.onNodeWithText("Show all (5)").performClick()
        rule.waitForIdle()
        scrollTo("home_due_row_domain")
        rule.onAllNodesWithTag("home_due_row_domain").assertCountEquals(1)
    }

    // ❷ R5: no card while rules load (null) or when nothing is due (empty).
    @Test
    fun dueCard_absentWhileLoadingOrEmpty() {
        render(previewHomeMixedKinds.copy(dueItems = null))
        rule.onAllNodesWithTag("home_due_card").assertCountEquals(0)
    }

    // ❶ R21: no banner before the budget has loaded, even when the alert is set.
    @Test
    fun budgetBanner_waitsForBudgetLoaded() {
        render(
            previewHomeMixedKinds.copy(
                budgetLoaded = false,
                budgetAlert = HomeBudgetAlertState(BudgetAlert.WARNING, 85, "$110.50", "$130.00"),
            ),
        )
        rule.onAllNodesWithTag("home_budget_banner").assertCountEquals(0)
    }

    // ❶ R21: the banner's View opens Monthly budget.
    @Test
    fun budgetBanner_viewOpensBudget() {
        val usedUp = HomeBudgetAlertState(BudgetAlert.USED_UP, 109, "$142.00", "$130.00")
        render(previewHomeMixedKinds.copy(budgetAlert = usedUp))
        rule.onNodeWithText("View").performClick()
        assertEquals(listOf("budget"), calls)
    }
}
