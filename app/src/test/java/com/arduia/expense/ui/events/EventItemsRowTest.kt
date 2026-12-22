package com.arduia.expense.ui.events

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import com.arduia.expense.feature.plan.ui.events.EventItemFormState
import com.arduia.expense.feature.plan.ui.events.EventItemSheetContent
import com.arduia.expense.feature.plan.ui.events.EventItemUi
import com.arduia.expense.feature.plan.ui.events.EventItemsSection
import com.arduia.expense.feature.plan.ui.events.previewEventItems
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

// REQ-PLN-1 E3–E5 — item rows as the approved event detail draws them.
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class EventItemsRowTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val recorded = mutableListOf<EventItemUi>()
    private val confirming = mutableListOf<EventItemUi>()

    private fun show(readOnly: Boolean = false) =
        rule.setContent {
            ProExpenseTheme {
                EventItemsSection(
                    items = previewEventItems,
                    readOnly = readOnly,
                    onEdit = {},
                    onAdd = {},
                    onRecord = { recorded += it },
                    onConfirm = { confirming += it },
                )
            }
        }

    @Test
    fun rowsSayPaidOrToBuyAndPlannedSitsInTheHeader() {
        show()
        rule.onAllNodesWithText("$790").assertCountEquals(2)
        rule.onNodeWithText(" · expected $800").assertExists()
        rule.onAllNodesWithText("To buy").assertCountEquals(2)
        rule.onNodeWithText("$1,650 planned").assertExists()
        rule.onNodeWithText("$200 planned").assertExists()
    }

    // REQ-PLN-1 E5, E14 — a tick is one-way: an unbought item's checkbox asks first, a bought one is fixed.
    @Test
    fun theCheckboxOfAnUnboughtItemAsksForConfirmation() {
        show()
        rule.onAllNodesWithContentDescription("Not bought yet")[0].performClick()
        assertEquals(listOf("Catering"), confirming.map { it.title })
        assertEquals(emptyList<String>(), recorded.map { it.title })
    }

    @Test
    fun aBoughtItemCannotBeUnticked() {
        show()
        rule.onNodeWithContentDescription("Bought").performClick()
        assertEquals(emptyList<String>(), (recorded + confirming).map { it.title })
    }

    @Test
    fun recordOnAnUnrecordedItemOpensTheQuickLogForIt() {
        show()
        rule.onAllNodesWithText("Record").assertCountEquals(2)
        rule.onAllNodesWithText("Record")[0].performClick()
        assertEquals(listOf("Catering"), recorded.map { it.title })
    }

    @Test
    fun aClosedPlanOffersNoRecordAndNoAdd() {
        show(readOnly = true)
        rule.onAllNodesWithText("Record").assertCountEquals(0)
        rule.onAllNodesWithText("Add an item").assertCountEquals(0)
    }

    @Test
    fun theItemSheetHasNoWayToTickAnItemByHand() {
        rule.setContent {
            ProExpenseTheme {
                EventItemSheetContent(
                    form = EventItemFormState(title = "Photographer", costRaw = "600"),
                    onTitleChange = {},
                    onCostChange = {},
                    onPriorityChange = {},
                    onSave = {},
                    onDelete = {},
                )
            }
        }
        rule.onAllNodesWithText("Already bought").assertCountEquals(0)
    }

    // PC14 — at 200% text the amount moves under the title instead of squeezing it.
    @Test
    fun atDoubleTextTheAmountSitsUnderTheTitle() {
        rule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale = 2f)) {
                ProExpenseTheme {
                    EventItemsSection(
                        items = previewEventItems,
                        readOnly = false,
                        onEdit = {},
                        onAdd = {},
                    )
                }
            }
        }
        val title = rule.onNodeWithText("Catering", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val amount = rule.onNodeWithText("\$850", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue("amount below title", amount.top >= title.bottom)
    }

    // Amounts line up across both sections: a lone Nice-to-have row keeps the handle's slot.
    @Test
    fun amountsShareOneRightEdgeAcrossSections() {
        show()
        val must = rule.onNodeWithText("\$850", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val nice = rule.onNodeWithText("\$200", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(must.right.value, nice.right.value, 0.5f)
    }
}
