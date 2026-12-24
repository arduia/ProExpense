package com.arduia.expense.ui.reports

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import com.arduia.expense.feature.reports.ui.ReportsFlow
import com.arduia.expense.feature.reports.ui.ReportsScreen
import com.arduia.expense.feature.reports.ui.preview.previewReports
import com.arduia.expense.feature.reports.ui.preview.previewReportsEmpty
import com.arduia.expense.feature.reports.ui.preview.previewReportsPeriodEmpty
import com.arduia.expense.feature.reports.ui.preview.previewReportsUncategorized
import com.arduia.expense.feature.reports.ui.preview.previewReportsWeekly
import com.arduia.expense.feature.reports.ui.preview.previewReportsWithOtherRollup
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.WEEK_CHART_TAG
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
class ReportsScreenshotTest {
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
    fun reports() =
        capture {
            ReportsScreen(previewReports, {}, {}, {})
        }

    @Test
    fun reports_dark() =
        capture(darkTheme = true) {
            ReportsScreen(previewReports, {}, {}, {})
        }

    @Test
    fun edge_reports_other_rollup() =
        capture {
            ReportsScreen(previewReportsWithOtherRollup, {}, {}, {})
        }

    @Test
    fun edge_reports_unc() =
        capture {
            ReportsScreen(previewReportsUncategorized, {}, {}, {})
        }

    @Test
    fun edge_reports_empty() =
        capture {
            ReportsScreen(previewReportsEmpty, {}, {}, {})
        }

    @Test
    fun edge_reports_period_empty() =
        capture {
            ReportsScreen(
                state = previewReportsPeriodEmpty,
                onBack = {},
                onPrevPeriod = {},
                onNextPeriod = {},
                globalEmpty = false,
            )
        }

    @Test
    fun reports_flow_monthly() =
        capture {
            ReportsFlow(onBack = {})
        }

    @Test
    fun reports_flow_monthly_dark() =
        capture(darkTheme = true) {
            ReportsFlow(onBack = {})
        }

    @Test
    fun reports_flow_weekly() =
        capture {
            ReportsFlow(
                onBack = {},
                periods = listOf(previewReportsWeekly),
                granularityIndex = 1,
            )
        }

    @Test
    fun edge_reports_flow_loading() =
        capture {
            ReportsFlow(onBack = {}, periods = emptyList(), isLoading = true)
        }

    @Test
    fun edge_reports_flow_all_periods_empty() =
        capture {
            // e.g. the weekly window's ~12-week history has no expenses at all — "swipe or use the
            // arrows to view another period" would be a dead end, so this gets a distinct message.
            ReportsFlow(
                onBack = {},
                periods = List(3) { previewReportsPeriodEmpty },
                granularityIndex = 1,
            )
        }

    // REQ-UI-3 R2/R4: a past week — a day selected, the This week pill in the card header.
    @Test
    fun reports_flow_weekly_past() =
        capture {
            ReportsFlow(
                onBack = {},
                periods = listOf(previewReportsWeekly.copy(periodLabel = "May 25 – May 31"), previewReportsWeekly),
                initialPage = 1,
                granularityIndex = 1,
            )
        }

    @Test
    fun reports_flow_weekly_past_dark() =
        capture(darkTheme = true) {
            ReportsFlow(
                onBack = {},
                periods = listOf(previewReportsWeekly.copy(periodLabel = "May 25 – May 31"), previewReportsWeekly),
                initialPage = 1,
                granularityIndex = 1,
            )
        }

    @Test
    fun edge_reports_flow_weekly_past_font200() =
        capture {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                ReportsFlow(
                    onBack = {},
                    periods = listOf(previewReportsWeekly.copy(periodLabel = "May 25 – May 31"), previewReportsWeekly),
                    initialPage = 1,
                    granularityIndex = 1,
                )
            }
        }

    // REQ-HOME-5 R23: a finger resting on Thursday's bar of an earlier week reads that day.
    @Test
    fun reports_flow_weekly_sliding() = captureSliding(darkTheme = false)

    @Test
    fun reports_flow_weekly_sliding_dark() = captureSliding(darkTheme = true)

    private fun captureSliding(darkTheme: Boolean) {
        composeTestRule.setContent {
            ProExpenseTheme(darkTheme = darkTheme) {
                Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) {
                    ReportsFlow(
                        onBack = {},
                        periods =
                            listOf(previewReportsWeekly.copy(periodLabel = "May 25 – May 31"), previewReportsWeekly),
                        initialPage = 1,
                        granularityIndex = 1,
                    )
                }
            }
        }
        composeTestRule.onNodeWithTag(WEEK_CHART_TAG).performTouchInput {
            down(Offset(width / 7f * 3.5f, height / 2f))
        }
        composeTestRule.mainClock.advanceTimeBy(SLIDE_SETTLE_MILLIS)
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    private companion object {
        const val SLIDE_SETTLE_MILLIS = 200L
    }
}
