package com.arduia.expense.ui.events

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.arduia.expense.feature.plan.ui.groupcosts.GroupDetailScreen
import com.arduia.expense.feature.plan.ui.groupcosts.GroupFundSheetContent
import com.arduia.expense.feature.plan.ui.groupcosts.GroupOweUi
import com.arduia.expense.feature.plan.ui.groupcosts.GroupPersonUi
import com.arduia.expense.feature.plan.ui.groupcosts.previewGroupDetail
import com.arduia.expense.feature.plan.ui.groupcosts.previewGroupDetailState
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// REQ-PLN-3 G3, G7, G12 — the actions the Group detail offers and when it hides them.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
@Category(ComposeUiTests::class)
class GroupScreensInteractionTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun settleTapPassesTheTappedPair() {
        var tapped: GroupOweUi? = null
        rule.setContent {
            ProExpenseTheme {
                GroupDetailScreen(previewGroupDetailState, previewGroupDetail, {}, {}, {}, { tapped = it }, {})
            }
        }
        rule.onAllNodesWithText("Settle")[1].performClick()
        assertEquals("su", tapped?.toKey)
        assertEquals(4_600L, tapped?.cents)
    }

    @Test
    fun addExpenseAndAddToFundFireTheirActions() {
        var expense = 0
        var fund = 0
        rule.setContent {
            ProExpenseTheme {
                GroupDetailScreen(previewGroupDetailState, previewGroupDetail, {}, {}, { fund++ }, {}, { expense++ })
            }
        }
        rule.onNodeWithText("Add shared expense").performClick()
        rule.onNodeWithText("Add to fund").performClick()
        assertEquals(1, expense)
        assertEquals(1, fund)
    }

    @Test
    fun closedGroupOffersNoWriteActions() {
        rule.setContent {
            ProExpenseTheme {
                GroupDetailScreen(previewGroupDetailState.copy(readOnly = true), previewGroupDetail, {}, {}, {}, {}, {})
            }
        }
        rule.onNodeWithText("Add shared expense").assertDoesNotExist()
        rule.onNodeWithText("Add to fund").assertDoesNotExist()
        rule.onAllNodesWithText("Settle").assertCountEquals(0)
    }

    @Test
    fun addToFundNeedsAnAmount() {
        var saved = 0
        rule.setContent {
            ProExpenseTheme {
                GroupFundSheetContent(listOf(GroupPersonUi("min", "Min")), "min", "", {}, {}, { saved++ })
            }
        }
        rule.onNodeWithText("Add to fund").performClick()
        assertEquals(0, saved)
    }
}
