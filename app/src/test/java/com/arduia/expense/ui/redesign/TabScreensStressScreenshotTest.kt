package com.arduia.expense.ui.redesign

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.arduia.expense.feature.history.ui.JournalListScreen
import com.arduia.expense.feature.history.ui.preview.previewJournalList
import com.arduia.expense.feature.history.ui.preview.previewJournalWeek
import com.arduia.expense.feature.plan.ui.EventBudgetListScreen
import com.arduia.expense.feature.plan.ui.EventDetailScreen
import com.arduia.expense.feature.plan.ui.events.EventItemsSection
import com.arduia.expense.feature.plan.ui.preview.previewEventDetail
import com.arduia.expense.feature.plan.ui.preview.previewEventDetailItems
import com.arduia.expense.feature.plan.ui.preview.previewEventList
import com.arduia.expense.feature.reports.ui.ReportsScreen
import com.arduia.expense.feature.reports.ui.preview.previewReportsWeekly
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.more.MoreHubScreen
import com.arduia.expense.ui.preview.previewMoreHub
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Short-window and large-text renders of the redesigned tab screens (auditor stress checks). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h640dp")
@Category(ScreenshotTests::class)
class TabScreensStressScreenshotTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun capture(
        fontScale: Float = 1f,
        content: @Composable () -> Unit,
    ) {
        composeTestRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                ProExpenseTheme {
                    Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) { content() }
                }
            }
        }
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    @Composable
    private fun Journal() =
        JournalListScreen(
            state = previewJournalList,
            onQueryChange = {},
            onFilterSelected = {},
            onRowClick = {},
            onRowLongPress = {},
            selectedTab = HomeNavTab.Journal,
            onTabSelected = {},
            onAddClick = {},
            week = previewJournalWeek,
        )

    @Composable
    private fun Events() =
        EventBudgetListScreen(
            events = previewEventList,
            onCreateEvent = {},
            onEventClick = {},
            selectedTab = HomeNavTab.Budget,
            onTabSelected = {},
            onAddClick = {},
        )

    @Composable
    private fun EventDetail() =
        EventDetailScreen(
            state = previewEventDetail,
            onBack = {},
            onMore = {},
            onAddTagged = {},
            onExpenseClick = {},
        )

    @Composable
    private fun EventItems() =
        EventItemsSection(
            items = checkNotNull(previewEventDetailItems.items),
            readOnly = false,
            onToggle = {},
            onEdit = {},
            onAdd = {},
            modifier = Modifier.padding(ProExpenseTheme.dimensions.screenPadding),
        )

    @Composable
    private fun More() =
        MoreHubScreen(
            state = previewMoreHub,
            onFeatureClick = {},
            onSettingClick = {},
            onSettingToggle = { _, _ -> },
            selectedTab = HomeNavTab.More,
            onTabSelected = {},
            onAddClick = {},
        )

    @Composable
    private fun Reports() = ReportsScreen(previewReportsWeekly, {}, {}, {})

    @Test fun journal_short_font130() = capture(FONT_130) { Journal() }

    @Test fun journal_short_font200() = capture(FONT_200) { Journal() }

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun journal_landscape() = capture { Journal() }

    @Test fun events_short_font130() = capture(FONT_130) { Events() }

    @Test fun events_short_font200() = capture(FONT_200) { Events() }

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun events_landscape() = capture { Events() }

    @Test fun event_detail_short_font130() = capture(FONT_130) { EventDetail() }

    @Test fun event_detail_short_font200() = capture(FONT_200) { EventDetail() }

    @Test fun event_items_short_font200() = capture(FONT_200) { EventItems() }

    @Test fun more_short_font130() = capture(FONT_130) { More() }

    @Test fun more_short_font200() = capture(FONT_200) { More() }

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun more_landscape() = capture { More() }

    @Test fun reports_week_short_font130() = capture(FONT_130) { Reports() }

    @Test fun reports_week_short_font200() = capture(FONT_200) { Reports() }

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun reports_week_landscape() = capture { Reports() }

    private companion object {
        const val FONT_130 = 1.3f
        const val FONT_200 = 2f
        const val LANDSCAPE = "w844dp-h390dp"
    }
}
