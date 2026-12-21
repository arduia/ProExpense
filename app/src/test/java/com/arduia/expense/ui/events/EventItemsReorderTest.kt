package com.arduia.expense.ui.events

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import com.arduia.expense.feature.plan.ui.events.EventItemFormState
import com.arduia.expense.feature.plan.ui.events.EventItemSheetContent
import com.arduia.expense.feature.plan.ui.events.EventItemUi
import com.arduia.expense.feature.plan.ui.events.EventItemsSection
import com.arduia.expense.feature.plan.ui.events.EventItemsUi
import com.arduia.expense.feature.plan.ui.events.eventItemHandleTag
import com.arduia.expense.feature.plan.ui.events.eventItemRowTag
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// REQ-PLN-1 E7 / PC14 — items sort by drag on the row; TalkBack offers Move up / Move down instead.
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class EventItemsReorderTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val reorders = mutableListOf<List<String>>()
    private val edited = mutableListOf<String>()

    private val items =
        EventItemsUi(
            mustHave = listOf(EventItemUi("a", "Venue"), EventItemUi("b", "Catering"), EventItemUi("c", "Cake")),
            niceToHave = listOf(EventItemUi("d", "Flowers", mustHave = false)),
        )

    private fun show(readOnly: Boolean = false) =
        rule.setContent {
            ProExpenseTheme {
                EventItemsSection(
                    items = items,
                    readOnly = readOnly,
                    onToggle = {},
                    onEdit = { edited += it.id },
                    onAdd = {},
                    onReorder = { reorders += it },
                )
            }
        }

    @Test
    fun longPressAndDragDownDropsTheRowInItsNewPlace() {
        show()
        rule.onNodeWithTag(eventItemRowTag("a")).performTouchInput {
            down(center)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            repeat(10) { moveBy(Offset(0f, height * 0.2f)) }
            up()
        }
        rule.waitForIdle()
        assertEquals(listOf(listOf("b", "c", "a")), reorders)
        assertTrue("a drag is not an edit", edited.isEmpty())
    }

    @Test
    fun draggingTheHandleSortsWithoutALongPress() {
        show()
        val rowHeight =
            rule
                .onNodeWithTag(eventItemRowTag("c"))
                .fetchSemanticsNode()
                .size.height
                .toFloat()
        rule.onNodeWithTag(eventItemHandleTag("c"), useUnmergedTree = true).performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(0f, -rowHeight * 0.1f)) }
            up()
        }
        rule.waitForIdle()
        assertEquals(listOf(listOf("a", "c", "b")), reorders)
        assertTrue("a handle drag is not an edit", edited.isEmpty())
    }

    @Test
    fun theHandleShowsOnlyWhereThereIsSomethingToSort() {
        show()
        rule.onNodeWithTag(eventItemHandleTag("a"), useUnmergedTree = true).assertIsDisplayed()
        rule.onAllNodesWithTag(eventItemHandleTag("d"), useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun aClosedPlanShowsNoHandle() {
        show(readOnly = true)
        rule.onAllNodesWithTag(eventItemHandleTag("a"), useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun aTapStillOpensTheItemAndDoesNotReorder() {
        show()
        rule.onNodeWithTag(eventItemRowTag("b")).performTouchInput { click(center) }
        assertEquals(listOf("b"), edited)
        assertTrue(reorders.isEmpty())
    }

    @Test
    fun talkBackMovesARowUpAndDownWithinItsGroup() {
        show()
        val middle = rule.onNodeWithTag(eventItemRowTag("b"))
        val labels =
            middle
                .fetchSemanticsNode()
                .config[SemanticsActions.CustomActions]
                .map { it.label }
        assertEquals(listOf("Move up", "Move down"), labels)
        middle.performCustomAction("Move up")
        assertEquals(listOf("b", "a", "c"), reorders.single())
    }

    @Test
    fun theEdgesOfAGroupOfferOnlyTheWayThatExists() {
        show()
        assertEquals(listOf("Move down"), actionsOf("a"))
        assertEquals(listOf("Move up"), actionsOf("c"))
        assertEquals(emptyList<String>(), actionsOf("d"))
    }

    @Test
    fun aClosedPlanCannotBeSorted() {
        show(readOnly = true)
        assertEquals(emptyList<String>(), actionsOf("b"))
    }

    @Test
    fun theItemSheetNoLongerOffersMoveButtons() {
        rule.setContent {
            ProExpenseTheme {
                EventItemSheetContent(
                    form = EventItemFormState(itemId = "b", title = "Catering"),
                    onTitleChange = {},
                    onCostChange = {},
                    onPriorityChange = {},
                    onSave = {},
                    onDelete = {},
                )
            }
        }
        rule.onAllNodesWithText("Move up").assertCountEquals(0)
        rule.onAllNodesWithText("Move down").assertCountEquals(0)
    }

    private fun actionsOf(id: String): List<String> {
        val config = rule.onNodeWithTag(eventItemRowTag(id)).fetchSemanticsNode().config
        return if (config.contains(SemanticsActions.CustomActions)) {
            config[SemanticsActions.CustomActions].map { it.label }
        } else {
            emptyList()
        }
    }

    private fun SemanticsNodeInteraction.performCustomAction(label: String) {
        val action =
            fetchSemanticsNode()
                .config[SemanticsActions.CustomActions]
                .first { it.label == label }
        rule.runOnIdle { action.action() }
        rule.waitForIdle()
    }
}
