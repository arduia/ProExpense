package com.arduia.expense.ui.design

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.arduia.expense.feature.history.ui.JournalWeekStrip
import com.arduia.expense.feature.reports.ui.ReportsFlow
import com.arduia.expense.feature.reports.ui.preview.previewReportsWeekly
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.home.HomeWeekCard
import com.arduia.expense.ui.preview.previewHomeWeekPast
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * REQ-UI-3 R8 / C15 and REQ-HOME-5 R23: the This-week pill (Journal, Reports) and the day caption row
 * (Home, Reports) are shared components, so they measure the same wherever they appear.
 */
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

    private val openInJournal =
        SemanticsMatcher("content description starts with Open") {
            val descriptions = it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
            descriptions.any { text -> text.startsWith("Open ") }
        }

    @Test
    fun thisWeekPill_measuresTheSameOnJournalAndReports() {
        rule.setContent {
            ProExpenseTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    JournalWeekStrip(
                        weekStart = LocalDate(2026, 5, 18),
                        today = LocalDate(2026, 5, 27),
                        selectedDay = null,
                        onDayClick = {},
                        onWeekShift = {},
                    )
                    ReportsFlow(
                        onBack = {},
                        periods = listOf(previewReportsWeekly, previewReportsWeekly),
                        initialPage = 1,
                        granularityIndex = 1,
                        modifier = Modifier.height(REPORTS_HEIGHT),
                    )
                }
            }
        }
        val pills = rule.onAllNodesWithText("This week")
        assertEquals("Journal and Reports each draw one pill", 2, pills.fetchSemanticsNodes().size)
        val journal = pills[0].getUnclippedBoundsInRoot()
        val reports = pills[1].getUnclippedBoundsInRoot()
        assertEquals("pill width", journal.width.value, reports.width.value, TOLERANCE_DP)
        assertEquals("pill height", journal.height.value, reports.height.value, TOLERANCE_DP)
    }

    @Test
    fun dayCaptionRow_hasTheSameHeightOnHomeAndReports() {
        rule.setContent {
            ProExpenseTheme {
                Column {
                    HomeWeekCard(
                        week = previewHomeWeekPast,
                        selectedIndex = 2,
                        onSelectDay = {},
                    )
                    ReportsFlow(
                        onBack = {},
                        periods = listOf(previewReportsWeekly),
                        granularityIndex = 1,
                    )
                }
            }
        }
        val rows = rule.onAllNodes(openInJournal)
        val home = rows[0].getUnclippedBoundsInRoot()
        val reports = rows[1].getUnclippedBoundsInRoot()
        assertEquals("caption row height", home.height.value, reports.height.value, TOLERANCE_DP)
    }

    // REQ-HOME-5 R23: one chart component, so Home and Reports draw bars of the same height.
    @Test
    fun weekChart_hasTheSameHeightOnHomeAndReports() {
        rule.setContent {
            ProExpenseTheme {
                Column {
                    HomeWeekCard(week = previewHomeWeekPast, selectedIndex = 2, onSelectDay = {})
                    ReportsFlow(onBack = {}, periods = listOf(previewReportsWeekly), granularityIndex = 1)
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
        val REPORTS_HEIGHT = 700.dp
    }
}
