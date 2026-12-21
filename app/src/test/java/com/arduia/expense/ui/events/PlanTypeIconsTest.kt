package com.arduia.expense.ui.events

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.arduia.expense.feature.plan.ui.EventBudgetListScreen
import com.arduia.expense.feature.plan.ui.PlanKind
import com.arduia.expense.feature.plan.ui.preview.previewEventList
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// REQ-PLN-4 S11: every hub card names its type (tile + pill), over-limit reads OVER;
// the empty hub offers one card per type.
@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class PlanTypeIconsTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun hub(
        events: List<com.arduia.expense.ui.design.EventBudgetCardState>,
        onCreateType: (PlanKind) -> Unit = {},
    ) = rule.setContent {
        ProExpenseTheme {
            EventBudgetListScreen(
                events = events,
                onCreateEvent = {},
                onEventClick = {},
                selectedTab = HomeNavTab.Budget,
                onTabSelected = {},
                onAddClick = {},
                onCreateType = onCreateType,
            )
        }
    }

    @Test
    fun everyCardNamesItsTypeAndOverLimitReadsOver() {
        hub(previewEventList.filterNot { it.isClosed })
        rule.onAllNodesWithText("TRIP").assertCountEquals(2)
        rule.onAllNodesWithText("EVENT").assertCountEquals(1)
        rule.onAllNodesWithText("GROUP").assertCountEquals(1)
        rule.onNodeWithText("OVER").assertIsDisplayed()
        rule.onNodeWithText("left in the fund").assertIsDisplayed()
        rule.onNodeWithText("spent · 4 days").assertIsDisplayed()
    }

    @Test
    fun theEmptyHubOpensSetupWithTheTappedType() {
        val chosen = mutableListOf<PlanKind>()
        hub(emptyList(), onCreateType = { chosen += it })
        rule.onNodeWithText("Event").assertIsDisplayed()
        rule.onNodeWithText("Group cost").assertIsDisplayed()
        rule.onNodeWithText("Trip").performClick()
        assertEquals(listOf(PlanKind.Trip), chosen)
    }
}
