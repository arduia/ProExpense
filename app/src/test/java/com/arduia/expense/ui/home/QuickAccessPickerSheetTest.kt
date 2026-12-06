package com.arduia.expense.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// Traces to REQ-HOME-3 R1–R9 · C1–C8 and the annotation markers ①–⑥ of spec 03a.
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class QuickAccessPickerSheetTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var order by mutableStateOf(
        listOf(QuickAccessTileType.Split, QuickAccessTileType.Reports, QuickAccessTileType.Events),
    )
    private val finished = mutableListOf<Boolean>()

    @Before
    fun setUp() {
        rule.setContent {
            ProExpenseTheme {
                Box(Modifier.fillMaxWidth().height(800.dp)) {
                    QuickAccessPickerSheetContent(
                        order = order,
                        onToggle = { order = QuickAccessOrder.toggle(order, it) },
                        onReorder = { from, to -> order = QuickAccessOrder.move(order, from, to) },
                        onReorderFinished = { finished += it },
                    )
                }
            }
        }
    }

    private fun dragBy(
        tag: String,
        rows: Float,
        longPress: Boolean = false,
    ) {
        val node = rule.onNodeWithTag(tag, useUnmergedTree = true)
        val rowPx =
            node
                .fetchSemanticsNode()
                .size.height
                .toFloat()
        node.performTouchInput {
            down(center)
            if (longPress) advanceEventTime(1_000)
            val steps = 8
            repeat(steps) { moveBy(Offset(0f, rows * rowPx / steps)) }
            up()
        }
    }

    @Test
    fun dragHandle_up_reordersAndCommitsOnDrop() { // R1, R2 · C1 · ①
        dragBy(reorderHandleTag(QuickAccessTileType.Events), rows = -1.2f)

        assertEquals(listOf(QuickAccessTileType.Split, QuickAccessTileType.Events, QuickAccessTileType.Reports), order)
        assertEquals(listOf(true), finished)
    }

    @Test
    fun dragHandle_wanderingSideways_stillReordersAndKeepsTheSheetOpen() { // R3 · C4
        val node = rule.onNodeWithTag(reorderHandleTag(QuickAccessTileType.Events), useUnmergedTree = true)
        val rowPx =
            node
                .fetchSemanticsNode()
                .size.height
                .toFloat()
        node.performTouchInput {
            down(center)
            repeat(8) { moveBy(Offset(-40f, -1.2f * rowPx / 8)) }
            up()
        }

        assertEquals(listOf(QuickAccessTileType.Split, QuickAccessTileType.Events, QuickAccessTileType.Reports), order)
        assertEquals(listOf(true), finished)
    }

    @Test
    fun dragHandle_pastTheTop_keepsTheRowAtTheEdge() { // R1 · C2 · ①
        dragBy(reorderHandleTag(QuickAccessTileType.Split), rows = -2f)

        assertEquals(listOf(QuickAccessTileType.Split, QuickAccessTileType.Reports, QuickAccessTileType.Events), order)
    }

    @Test
    fun longPressOnRow_thenDrag_reordersLikeTheHandle() { // R1, R3 · C3 · ②
        dragBy(quickAccessRowTag(QuickAccessTileType.Reports), rows = 1.2f, longPress = true)

        assertEquals(listOf(QuickAccessTileType.Split, QuickAccessTileType.Events, QuickAccessTileType.Reports), order)
    }

    private fun toggle(tile: QuickAccessTileType) = rule.onNodeWithTag(quickAccessToggleTag(tile), useUnmergedTree = true)

    @Test
    fun tapOnSelectControl_hidesAVisibleRowAndAddsAnAvailableOneLast() { // R4, R6 · C5, C6 · ③⑥
        toggle(QuickAccessTileType.Reports).performClick()
        assertEquals(listOf(QuickAccessTileType.Split, QuickAccessTileType.Events), order)
        assertTrue(finished.isEmpty())

        toggle(QuickAccessTileType.Debt).performClick()
        assertEquals(listOf(QuickAccessTileType.Split, QuickAccessTileType.Events, QuickAccessTileType.Debt), order)
    }

    @Test
    fun tapOnRowBody_neverChangesTheSelection() { // R4 · C6b · ②
        val before = order
        rule.onNodeWithTag(quickAccessRowTag(QuickAccessTileType.Reports)).performClick()
        rule.onNodeWithTag(quickAccessRowTag(QuickAccessTileType.Debt)).performClick()
        rule.onNodeWithText("Reports").performClick()
        rule.onNodeWithTag(reorderHandleTag(QuickAccessTileType.Split), useUnmergedTree = true).performClick()

        assertEquals(before, order)
        assertTrue(finished.isEmpty())
    }

    @Test
    fun lastVisibleRow_cannotBeHiddenAndShowsTheCaption() { // R7 · C7 · ③
        order = listOf(QuickAccessTileType.Reports)
        rule.waitForIdle()

        toggle(QuickAccessTileType.Reports).performClick()

        assertEquals(listOf(QuickAccessTileType.Reports), order)
        rule.onNodeWithText("At least one shortcut stays on Home").assertIsDisplayed()
    }

    @Test
    fun allOnHome_availableGroupSaysSo() { // R6 · ④
        order = QuickAccessTileType.entries
        rule.waitForIdle()

        rule.onNodeWithText("All shortcuts are on Home").assertIsDisplayed()
        rule.onNodeWithText("4 of 4").assertIsDisplayed()
    }

    @Test
    fun accessibilityActions_moveRowWithoutDragging() { // R9 · C8 · ①
        val actions =
            rule
                .onNodeWithTag(quickAccessRowTag(QuickAccessTileType.Reports))
                .fetchSemanticsNode()
                .config[SemanticsActions.CustomActions]

        assertEquals(setOf("Move up", "Move to top", "Move down"), actions.map { it.label }.toSet())
        rule.runOnUiThread { actions.first { it.label == "Move down" }.action() }

        assertEquals(listOf(QuickAccessTileType.Split, QuickAccessTileType.Events, QuickAccessTileType.Reports), order)
        assertEquals(listOf(true), finished)
    }

    @Test
    fun firstRow_hasNoMoveUpAction() { // R9
        val labels =
            rule
                .onNodeWithTag(quickAccessRowTag(QuickAccessTileType.Split))
                .fetchSemanticsNode()
                .config[SemanticsActions.CustomActions]
                .map { it.label }

        assertFalse("Move up" in labels)
        assertTrue("Move down" in labels)
    }

    @Test
    fun rows_areAtLeast64dpEqualHeightAndHandlesAre44dpWide() { // R4, R8 same-role measurement
        val tiles = listOf(QuickAccessTileType.Split, QuickAccessTileType.Reports, QuickAccessTileType.Events)
        val heights =
            tiles.map {
                rule.onNodeWithTag(quickAccessRowTag(it)).getUnclippedBoundsInRoot().let { r -> r.bottom - r.top }
            }

        tiles.forEach { rule.onNodeWithTag(quickAccessRowTag(it)).assertHeightIsAtLeast(64.dp) }
        assertEquals(1, heights.distinct().size)
        tiles.forEach {
            rule
                .onNodeWithTag(reorderHandleTag(it), useUnmergedTree = true)
                .assertWidthIsEqualTo(44.dp)
                .assertHeightIsAtLeast(48.dp)
        }
    }
}
