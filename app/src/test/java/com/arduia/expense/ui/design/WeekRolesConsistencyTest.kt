package com.arduia.expense.ui.design

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.unit.height
import com.arduia.expense.feature.reports.ui.ReportsPageContent
import com.arduia.expense.feature.reports.ui.ReportsPageSetup
import com.arduia.expense.feature.reports.ui.preview.ReportSample
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.home.HomeWeekCard
import com.arduia.expense.ui.preview.previewHomeWeekPast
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

/** REQ-HOME-5 R23: Home and Reports share the week chart, so it measures the same on both. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class WeekRolesConsistencyTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    // REQ-HOME-5 R23: one chart component, so Home and Reports draw bars of the same height.
    @Test
    fun weekChart_hasTheSameHeightOnHomeAndReports() {
        rule.setContent {
            ProExpenseTheme {
                Column {
                    HomeWeekCard(week = previewHomeWeekPast, selectedIndex = 2, onSelectDay = {})
                    ReportsPageContent(ReportSample.state(ReportSample.Week), ReportsPageSetup(), {})
                }
            }
        }
        val charts = rule.onAllNodesWithTag(WEEK_CHART_TAG)
        val home = charts[0].getUnclippedBoundsInRoot()
        val reports = charts[1].getUnclippedBoundsInRoot()
        assertEquals("chart height", home.height.value, reports.height.value, TOLERANCE_DP)
    }

    private companion object {
        const val TOLERANCE_DP = 0.5f
    }
}
