package com.arduia.expense.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.arduia.expense.domain.BudgetAlert
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.ProSwipeGroupState
import com.arduia.expense.ui.design.ProSwipeRowValue
import com.arduia.expense.ui.preview.previewHomeCapture
import com.arduia.expense.ui.preview.previewHomeCaptureUsedUp
import com.arduia.expense.ui.preview.previewHomeWeek
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-PRD-1 phase A — Home Due card, budget banner, Recent swipe actions and delete confirm (spec 03). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class HomeCaptureScreenshotTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun capture(
        darkTheme: Boolean = false,
        fontScale: Float = 1f,
        content: @Composable () -> Unit,
    ) {
        composeTestRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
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
        }
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    @Composable
    private fun Shell(
        usedUp: Boolean = false,
        group: ProSwipeGroupState = ProSwipeGroupState(),
    ) {
        HomeShell(
            state = if (usedUp) previewHomeCaptureUsedUp else previewHomeCapture,
            selectedTab = HomeNavTab.Home,
            onTabSelected = {},
            onAddClick = {},
            captureActions = HomeCaptureActions(),
            swipeGroup = group,
        )
    }

    @Composable
    private fun RecentRows(value: ProSwipeRowValue) {
        Column(Modifier.fillMaxWidth().padding(ProExpenseTheme.dimensions.space16)) {
            HomeDayEntries(
                day = previewHomeWeek.days[previewHomeWeek.todayIndex],
                biggestFirst = false,
                onRowClick = {},
                onAddClick = {},
                swipe = HomeRowSwipe(ProSwipeGroupState("record:w2", value), HomeCaptureActions()),
            )
        }
    }

    @Composable
    private fun DueCard(
        group: ProSwipeGroupState = ProSwipeGroupState(),
        all: Boolean = false,
    ) {
        HomeDueCard(
            items = if (all) previewDueItems else previewDueItems.drop(1).take(2),
            group = group,
            onLog = {},
            onSkip = {},
            modifier = Modifier.padding(ProExpenseTheme.dimensions.space16),
        )
    }

    @Test
    fun home_due_warning() = capture { Shell() }

    @Test
    fun home_due_warning_dark() = capture(darkTheme = true) { Shell() }

    @Test
    fun home_due_warning_font200() = capture(fontScale = 2f) { Shell() }

    @Test
    fun home_used_up_collapsed() = capture { Shell(usedUp = true) }

    @Test
    fun home_used_up_collapsed_dark() = capture(darkTheme = true) { Shell(usedUp = true) }

    @Test
    fun due_collapsed_overdue() = capture { DueCard(all = true) }

    @Test
    fun due_collapsed_overdue_font200() = capture(fontScale = 2f) { DueCard(all = true) }

    @Test
    fun due_skip_revealed() = capture { DueCard(group = ProSwipeGroupState("due:rent", ProSwipeRowValue.EndRevealed)) }

    @Test
    fun due_skip_revealed_dark() =
        capture(darkTheme = true) {
            DueCard(group = ProSwipeGroupState("due:rent", ProSwipeRowValue.EndRevealed))
        }

    @Test
    fun recent_swipe_right_log_again() = capture { RecentRows(ProSwipeRowValue.StartRevealed) }

    @Test
    fun recent_swipe_right_log_again_dark() = capture(darkTheme = true) { RecentRows(ProSwipeRowValue.StartRevealed) }

    @Test
    fun recent_swipe_left_edit_delete() = capture { RecentRows(ProSwipeRowValue.EndRevealed) }

    @Test
    fun recent_swipe_left_edit_delete_dark() = capture(darkTheme = true) { RecentRows(ProSwipeRowValue.EndRevealed) }

    @Test
    fun recent_swipe_left_edit_delete_font200() = capture(fontScale = 2f) { RecentRows(ProSwipeRowValue.EndRevealed) }

    @Test
    fun banner_warning_font200() =
        capture(fontScale = 2f) {
            HomeBudgetBanner(
                state = HomeBudgetAlertState(BudgetAlert.WARNING, 85, "$110.50", "$130.00"),
                onView = {},
                modifier = Modifier.padding(ProExpenseTheme.dimensions.space16),
            )
        }

    @Test
    fun delete_confirm_repeating() =
        capture {
            Shell()
            HomeDeleteRecordDialog(HomeDeleteTarget("w1", "Rent", repeats = true), onConfirm = {}, onDismiss = {})
        }

    @Test
    fun delete_confirm_plain_dark() =
        capture(darkTheme = true) {
            Shell()
            HomeDeleteRecordDialog(HomeDeleteTarget("w1", "Groceries", repeats = false), onConfirm = {}, onDismiss = {})
        }
}
