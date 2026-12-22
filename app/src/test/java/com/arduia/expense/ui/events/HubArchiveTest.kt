package com.arduia.expense.ui.events

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.arduia.expense.feature.plan.R
import com.arduia.expense.feature.plan.ui.ArchivedPlansList
import com.arduia.expense.feature.plan.ui.EventBudgetListScreen
import com.arduia.expense.feature.plan.ui.preview.previewEventList
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// REQ-PLN-1 PC5/PC7 — Archived plans row (All only), archived list, Unarchive, filtered-empty text.
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class, ScreenshotTests::class)
class HubArchiveTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val archived = previewEventList.take(2)

    private fun show(
        archivedPlans: List<com.arduia.expense.ui.design.EventBudgetCardState>,
        onUnarchive: (String) -> Unit = {},
    ) = rule.setContent {
        ProExpenseTheme {
            EventBudgetListScreen(
                events = previewEventList.filterNot { it.isClosed },
                onCreateEvent = {},
                onEventClick = {},
                selectedTab = com.arduia.expense.ui.design.HomeNavTab.Budget,
                onTabSelected = {},
                onAddClick = {},
                archived = archivedPlans,
                onUnarchive = onUnarchive,
            )
        }
    }

    @Test
    fun archivedRowShowsUnderEveryFilterWhileArchivedPlansExist() {
        show(archived)
        listOf("Active", "Closed", "All").forEach { filter ->
            rule.onNodeWithText(filter).performClick()
            rule.onNodeWithText("Archived plans").assertIsDisplayed()
            rule.onNodeWithText("2").assertIsDisplayed()
        }
    }

    @Test
    fun noRowWithoutArchivedPlans() {
        show(emptyList())
        rule.onNodeWithText("All").performClick()
        rule.onAllNodesWithText("Archived plans").assertCountEquals(0)
    }

    @Test
    fun unarchiveFromTheArchivedList() {
        var got: String? = null
        show(archived) { got = it }
        rule.onNodeWithText("All").performClick()
        rule.onNodeWithText("Archived plans").performClick()
        rule.onNodeWithText("Archived plans").assertIsDisplayed()
        rule.onAllNodesWithText("Unarchive")[0].performClick()
        assertEquals(archived.first().id, got)
    }

    @Test
    fun archivedListBaseline() {
        rule.setContent {
            ProExpenseTheme { ArchivedPlansList(archived, onBack = {}, onOpen = {}, onUnarchive = {}) }
        }
        rule.onRoot().captureRoboImageWithTolerance()
    }

    // Hub state matrix: empty is shown only once settled; a filter with no plans says so, never the first-run empty.
    @Test
    fun closedFilterWithNoClosedPlansShowsFilteredEmptyNotFirstRun() {
        show(emptyList())
        rule.onNodeWithText("Closed").performClick()
        rule.onNodeWithText("No closed plans yet.").assertIsDisplayed()
        rule.onAllNodesWithText(firstRunTitle).assertCountEquals(0)
    }

    @Test
    fun loadingShowsNeitherEmptyNorFilteredEmpty() {
        rule.setContent {
            ProExpenseTheme {
                EventBudgetListScreen(
                    events = emptyList(),
                    onCreateEvent = {},
                    onEventClick = {},
                    selectedTab = com.arduia.expense.ui.design.HomeNavTab.Budget,
                    onTabSelected = {},
                    onAddClick = {},
                    isLoading = true,
                )
            }
        }
        rule.onAllNodesWithText(firstRunTitle).assertCountEquals(0)
        rule.onAllNodesWithText("No closed plans yet.").assertCountEquals(0)
    }

    private val firstRunTitle: String
        get() = rule.activity.getString(R.string.event_empty_title)
}
