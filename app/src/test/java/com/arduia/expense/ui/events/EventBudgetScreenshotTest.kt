package com.arduia.expense.ui.events

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import com.arduia.expense.feature.plan.ui.EventBudgetListScreen
import com.arduia.expense.feature.plan.ui.EventDetailScreen
import com.arduia.expense.feature.plan.ui.PlanSetupScreen
import com.arduia.expense.feature.plan.ui.events.EventItemFormState
import com.arduia.expense.feature.plan.ui.events.EventItemSheetContent
import com.arduia.expense.feature.plan.ui.preview.previewEventCreateErrors
import com.arduia.expense.feature.plan.ui.preview.previewEventCreateValid
import com.arduia.expense.feature.plan.ui.preview.previewEventDetail
import com.arduia.expense.feature.plan.ui.preview.previewEventDetailClosed
import com.arduia.expense.feature.plan.ui.preview.previewEventDetailItems
import com.arduia.expense.feature.plan.ui.preview.previewEventDetailNoLinked
import com.arduia.expense.feature.plan.ui.preview.previewEventDetailWarn
import com.arduia.expense.feature.plan.ui.preview.previewEventList
import com.arduia.expense.feature.plan.ui.preview.previewTripDetailNoBudget
import com.arduia.expense.feature.plan.ui.preview.previewTripDetailOverPace
import com.arduia.expense.feature.plan.ui.trips.CategoryPlanFieldUi
import com.arduia.expense.feature.plan.ui.trips.TripBudgetSheetContent
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class EventBudgetScreenshotTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun capture(
        darkTheme: Boolean = false,
        content: @Composable () -> Unit,
    ) {
        composeTestRule.setContent {
            ProExpenseTheme(darkTheme = darkTheme) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(ProExpenseTheme.colors.paper),
                ) {
                    content()
                }
            }
        }
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    @Test
    fun event_empty() =
        capture {
            EventBudgetListScreen(
                events = emptyList(),
                onCreateEvent = {},
                onEventClick = {},
                selectedTab = HomeNavTab.Budget,
                onTabSelected = {},
                onAddClick = {},
            )
        }

    @Test
    fun event_empty_dark() =
        capture(darkTheme = true) {
            EventBudgetListScreen(
                events = emptyList(),
                onCreateEvent = {},
                onEventClick = {},
                selectedTab = HomeNavTab.Budget,
                onTabSelected = {},
                onAddClick = {},
            )
        }

    @Test
    fun event_loading() =
        capture {
            EventBudgetListScreen(
                events = emptyList(),
                onCreateEvent = {},
                onEventClick = {},
                selectedTab = HomeNavTab.Budget,
                onTabSelected = {},
                onAddClick = {},
                isLoading = true,
            )
        }

    @Test
    fun event_list() =
        capture {
            EventBudgetListScreen(
                events = previewEventList,
                onCreateEvent = {},
                onEventClick = {},
                selectedTab = HomeNavTab.Budget,
                onTabSelected = {},
                onAddClick = {},
            )
        }

    @Test
    fun event_list_dark() =
        capture(darkTheme = true) {
            EventBudgetListScreen(
                events = previewEventList,
                onCreateEvent = {},
                onEventClick = {},
                selectedTab = HomeNavTab.Budget,
                onTabSelected = {},
                onAddClick = {},
            )
        }

    @Test
    fun event_create() =
        capture {
            PlanSetupScreen(
                form = previewEventCreateValid,
                dirty = false,
                onBack = {},
                onNameChange = {},
                onBudgetChange = {},
                onPickDates = {},
                onSave = {},
            )
        }

    @Test
    fun edge_event_errors() =
        capture {
            PlanSetupScreen(
                form = previewEventCreateErrors,
                dirty = false,
                onBack = {},
                onNameChange = {},
                onBudgetChange = {},
                onPickDates = {},
                onSave = {},
            )
        }

    @Test
    fun event_detail() =
        capture {
            EventDetailScreen(
                state = previewEventDetail,
                onBack = {},
                onMore = {},
                onAddTagged = {},
                onExpenseClick = {},
            )
        }

    @Test
    fun event_detail_dark() =
        capture(darkTheme = true) {
            EventDetailScreen(
                state = previewEventDetail,
                onBack = {},
                onMore = {},
                onAddTagged = {},
                onExpenseClick = {},
            )
        }

    @Test
    fun edge_event_warn() =
        capture {
            EventDetailScreen(
                state = previewEventDetailWarn,
                onBack = {},
                onMore = {},
                onAddTagged = {},
                onExpenseClick = {},
            )
        }

    @Test
    fun edge_event_closed() =
        capture {
            EventDetailScreen(
                state = previewEventDetailClosed,
                onBack = {},
                onMore = {},
                onAddTagged = {},
                onExpenseClick = {},
            )
        }

    @Test
    fun edge_event_no_linked() =
        capture {
            EventDetailScreen(
                state = previewEventDetailNoLinked,
                onBack = {},
                onMore = {},
                onAddTagged = {},
                onExpenseClick = {},
            )
        }

    @Test
    fun event_detail_items() =
        capture {
            ItemsDetail()
        }

    @Test
    fun event_detail_items_dark() =
        capture(darkTheme = true) {
            ItemsDetail()
        }

    @Test
    fun event_item_sheet() =
        capture {
            Box(Modifier.padding(ProExpenseTheme.dimensions.screenPadding)) {
                EventItemSheetContent(
                    form = recordedItemForm,
                    onTitleChange = {},
                    onCostChange = {},
                    onPriorityChange = {},
                    onSave = {},
                    onDelete = {},
                )
            }
        }

    @Test
    fun event_item_sheet_new() =
        capture {
            Box(Modifier.padding(ProExpenseTheme.dimensions.screenPadding)) {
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

    @Test
    fun plan_actions_sheet() =
        capture {
            Box(Modifier.padding(ProExpenseTheme.dimensions.screenPadding)) {
                com.arduia.expense.feature.plan.ui.EventActionsSheetContent(
                    onEdit = {},
                    onClose = {},
                    onArchive = {},
                    onDelete = {},
                    onCancel = {},
                )
            }
        }

    @Test
    fun trip_detail_no_budget() = capture { TripDetail(previewTripDetailNoBudget) }

    @Test
    fun trip_detail_over_pace() = capture { TripDetail(previewTripDetailOverPace) }

    @Test
    fun trip_detail_over_pace_dark() = capture(darkTheme = true) { TripDetail(previewTripDetailOverPace) }

    @Test
    fun trip_budget_sheet() =
        capture {
            Box(Modifier.padding(ProExpenseTheme.dimensions.screenPadding)) {
                TripBudgetSheetContent(
                    budgetRaw = "2000",
                    preview = "≈ $133 a day for 15 days",
                    hasBudget = true,
                    onBudgetChange = {},
                    onSave = {},
                    onRemove = {},
                )
            }
        }

    // REQ-PLN-2 T5 / C17 — only planned categories listed, others added one by one; actions pinned.
    @Test
    fun trip_budget_sheet_planned() =
        capture {
            Box(Modifier.padding(ProExpenseTheme.dimensions.screenPadding)) {
                TripBudgetSheetContent(
                    budgetRaw = "2000",
                    preview = "≈ $133 a day for 15 days",
                    hasBudget = true,
                    onBudgetChange = {},
                    onSave = {},
                    onRemove = {},
                    categories =
                        listOf(
                            CategoryPlanFieldUi("food", "Food", "300"),
                            CategoryPlanFieldUi("fun", "Fun", ""),
                        ),
                )
            }
        }

    @Composable
    private fun TripDetail(state: com.arduia.expense.feature.plan.ui.preview.EventDetailUiState) {
        EventDetailScreen(state = state, onBack = {}, onMore = {}, onAddTagged = {}, onExpenseClick = {})
    }

    private val recordedItemForm =
        EventItemFormState(itemId = "2", title = "Catering", costRaw = "850", hasRecordedExpense = true)

    @Composable
    private fun ItemsDetail() {
        EventDetailScreen(
            state = previewEventDetailItems,
            onBack = {},
            onMore = {},
            onAddTagged = {},
            onExpenseClick = {},
        )
    }
}
