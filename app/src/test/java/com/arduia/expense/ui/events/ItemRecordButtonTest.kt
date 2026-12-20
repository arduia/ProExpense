package com.arduia.expense.ui.events

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.arduia.expense.feature.plan.ui.events.EventItemFormState
import com.arduia.expense.feature.plan.ui.events.EventItemSheetContent
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// REQ-PLN-1 E5 — Record on an item that has no recorded expense yet.
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class ItemRecordButtonTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun show(
        form: EventItemFormState,
        onRecord: (() -> Unit)?,
    ) = rule.setContent {
        ProExpenseTheme {
            EventItemSheetContent(
                form = form,
                onTitleChange = {},
                onCostChange = {},
                onPriorityChange = {},
                onSave = {},
                onDelete = {},
                onRecord = onRecord,
            )
        }
    }

    @Test
    fun recordFiresForAnItemWithoutAnExpense() {
        var fired = false
        show(EventItemFormState(itemId = "1", title = "Catering", costRaw = "850")) { fired = true }
        rule.onNodeWithText("Record expense").performClick()
        assertTrue(fired)
    }

    @Test
    fun noRecordOnceAnExpenseIsLinkedOrForNewItems() {
        show(EventItemFormState(itemId = "1", title = "Catering", hasRecordedExpense = true)) {}
        rule.onAllNodesWithText("Record expense").assertCountEquals(0)
    }
}
