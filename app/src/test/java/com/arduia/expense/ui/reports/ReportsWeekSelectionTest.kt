package com.arduia.expense.ui.reports

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import com.arduia.expense.feature.reports.ui.ReportsFlow
import com.arduia.expense.feature.reports.ui.preview.ReportsUiState
import com.arduia.expense.feature.reports.ui.preview.previewReportsWeekly
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.WEEK_CHART_TAG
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

/**
 * REQ-UI-3 R4 (C7, C8, C11), R5 (C9), R2 (C10): the Reports Week view's tappable bars, its caption row
 * and the This-week pill.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class ReportsWeekSelectionTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val opened = mutableListOf<Long>()
    private val current = previewReportsWeekly.copy(periodLabel = "May 25 – May 31")
    private val past = previewReportsWeekly

    private fun render(
        periods: List<ReportsUiState>,
        initialPage: Int = 0,
    ) {
        rule.setContent {
            ProExpenseTheme {
                ReportsFlow(
                    onBack = {},
                    periods = periods,
                    initialPage = initialPage,
                    granularityIndex = 1,
                    onOpenDay = { opened += it },
                )
            }
        }
    }

    @Test
    fun aWeekOpensOnItsLastDay_andTappingABarSelectsThatDay() {
        render(listOf(past))
        rule.onNodeWithContentDescription("Open Sun · May 24 in Journal").assertIsDisplayed()

        rule.onNodeWithContentDescription("Wed · May 20, $23").performClick()

        rule.onNodeWithContentDescription("Open Wed · May 20 in Journal").assertIsDisplayed()
        rule.onNodeWithText("$23 · 1 entry").assertIsDisplayed()
    }

    @Test
    fun aDayWithNoSpending_readsNoEntries_andStillOpensInJournal() {
        render(listOf(past))

        rule.onNodeWithContentDescription("Sat · May 23, $0").performClick()
        rule.onNodeWithText("$0 · No entries").assertIsDisplayed()
        rule.onNodeWithContentDescription("Open Sat · May 23 in Journal").performClick()

        assertEquals(listOf(past.weekDays[5].startEpochMillis), opened)
    }

    @Test
    fun aDayAfterToday_isInert() {
        val days = past.weekDays.mapIndexed { index, day -> if (index == 6) day.copy(isFuture = true) else day }
        render(listOf(past.copy(weekDays = days)))
        rule.onNodeWithContentDescription("Open Sat · May 23 in Journal").assertIsDisplayed()

        rule.onNodeWithContentDescription("Sun · May 24").performClick()

        rule.onNodeWithContentDescription("Open Sat · May 23 in Journal").assertIsDisplayed()
    }

    @Test
    fun thisWeekPill_appearsOnPastWeeks_andReturnsToTheCurrentWeek() {
        render(listOf(current, past), initialPage = 1)

        rule.onNodeWithText("This week").performClick()

        rule.onNodeWithText("May 25 – May 31").assertIsDisplayed()
    }

    // REQ-HOME-5 R23: sliding on the bars reads days and stays on the period
    @Test
    fun aHorizontalDragOnTheBars_selectsADay_andKeepsThePeriod() {
        render(listOf(current, past))

        rule.onNodeWithTag(WEEK_CHART_TAG).performTouchInput {
            swipe(Offset(width * 0.95f, center.y), Offset(width * 0.35f, center.y))
        }
        rule.waitForIdle()

        rule.onNodeWithText("May 25 – May 31").assertIsDisplayed()
        rule.onNodeWithContentDescription("Open Wed · May 20 in Journal").assertIsDisplayed()
    }

    // REQ-HOME-5 R23: a swipe outside the bars still moves the period
    @Test
    fun aHorizontalSwipeOutsideTheBars_movesThePeriod() {
        render(listOf(current, past))

        rule.onNodeWithText("$45 a day").performTouchInput {
            swipe(center, Offset(center.x - SWIPE_PX, center.y))
        }
        rule.waitForIdle()

        rule.onNodeWithText("May 18 – May 24").assertIsDisplayed()
    }

    // REQ-UI-3 R4 (C8 boundary): the maximum amount still reads in full in the caption row.
    @Test
    fun theMaximumDayTotal_readsInFullInTheCaptionRow() {
        val days = past.weekDays.mapIndexed { i, d -> if (i == 6) d.copy(totalLabel = "$999,999,999.99") else d }
        render(listOf(past.copy(weekDays = days)))

        rule.onNodeWithText("$999,999,999.99 · 4 entries").assertIsDisplayed()
    }

    private companion object {
        const val SWIPE_PX = 400f
    }
}
