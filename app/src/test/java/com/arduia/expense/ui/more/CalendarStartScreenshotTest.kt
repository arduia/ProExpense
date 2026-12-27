package com.arduia.expense.ui.more

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.arduia.expense.R
import com.arduia.expense.data.WeekStart
import com.arduia.expense.date.CalendarStart
import com.arduia.expense.feature.history.ui.JournalListActions
import com.arduia.expense.feature.history.ui.JournalListScreen
import com.arduia.expense.feature.history.ui.JournalRowActions
import com.arduia.expense.feature.history.ui.preview.previewJournalFromDay15
import com.arduia.expense.feature.reports.ReportTab
import com.arduia.expense.feature.reports.ui.ReportsFlowContent
import com.arduia.expense.feature.reports.ui.ReportsPageSetup
import com.arduia.expense.feature.reports.ui.preview.ReportSample
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.DateRangeKind
import com.arduia.expense.ui.design.DateRangePickerSheet
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProSwipeGroupState
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.design.ProToastKind
import com.arduia.expense.ui.home.HomeActions
import com.arduia.expense.ui.home.HomeShell
import com.arduia.expense.ui.home.previewHomeBudgetFromDay15
import com.arduia.expense.ui.home.previewHomeFirstDayFromDay15
import com.arduia.expense.ui.home.previewHomeNoBudgetFromDay15
import com.arduia.expense.ui.preview.HomeUiState
import com.arduia.expense.ui.preview.MONTH_START_ROW_ID
import com.arduia.expense.ui.preview.WEEK_START_ROW_ID
import com.arduia.expense.ui.preview.previewMoreHub
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val COMPACT = "w320dp-h640dp"
private const val LANDSCAPE = "w844dp-h390dp"
private const val REPORT = "w360dp-h960dp"
private const val REPORT_SHEET = "w360dp-h800dp"

/** REQ-MORE-4: every designed state of the two settings and of the screens that follow them. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class CalendarStartScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val may21 = LocalDate(2026, 5, 21)

    private fun capture(
        dark: Boolean = false,
        fontScale: Float = 1f,
        content: @Composable () -> Unit,
    ) {
        // The "not saved" toast would leave on its own if the clock ran until idle.
        rule.mainClock.autoAdvance = false
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                ProExpenseTheme(darkTheme = dark) {
                    Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) { content() }
                }
            }
        }
        rule.mainClock.advanceTimeBy(SETTLE_MILLIS)
        rule.onRoot().captureRoboImageWithTolerance()
    }

    @Composable
    private fun Hub(
        week: String,
        month: String,
    ) {
        val values = mapOf(WEEK_START_ROW_ID to week, MONTH_START_ROW_ID to month)
        MoreHubScreen(
            state =
                previewMoreHub.copy(
                    settings = previewMoreHub.settings.map { it.copy(value = values[it.id] ?: it.value) },
                ),
            onFeatureClick = {},
            onSettingClick = {},
            onSettingToggle = { _, _ -> },
            selectedTab = HomeNavTab.More,
            onTabSelected = {},
            onAddClick = {},
        )
    }

    @Composable
    private fun Sheet(
        title: Int,
        content: @Composable () -> Unit,
    ) = ProBottomSheetHost(visible = true, title = stringResource(title), onClose = {}, allowTall = true) { content() }

    @Composable
    private fun Week(week: WeekStart) {
        Hub("Sunday", "Day 1")
        Sheet(R.string.week_starts_on) { WeekStartContent(week, regionDay = 1, onSelect = {}) }
    }

    @Composable
    private fun Month(
        picked: Int,
        canSave: Boolean = true,
        isSaving: Boolean = false,
        isNotSaved: Boolean = false,
    ) {
        Hub("Monday", "Day 1")
        Sheet(R.string.month_starts_on) {
            MonthStartContent(MonthStartUi(picked, canSave, isSaving), may21, onPick = {}, onSave = {})
        }
        if (isNotSaved) {
            val message = stringResource(R.string.calendar_start_not_saved)
            ProToastHost(remember { ProToastData(ProToastKind.Problem, message) }, onDismiss = {})
        }
    }

    @Composable
    private fun Home(state: HomeUiState) =
        HomeShell(
            state = state,
            selectedTab = HomeNavTab.Home,
            onTabSelected = {},
            onAddClick = {},
            actions = HomeActions(),
        )

    @Composable
    private fun Journal() =
        JournalListScreen(
            state = previewJournalFromDay15,
            actions = JournalListActions(),
            rowActions = JournalRowActions(),
            selectedTab = HomeNavTab.Journal,
            onTabSelected = {},
            onAddClick = {},
            swipeGroup = ProSwipeGroupState(),
        )

    @Composable
    private fun Picker() {
        val from15 = CalendarStart(firstDayOfWeek = 7, monthDay = 15)
        DateRangePickerSheet(
            visible = true,
            title = "Filter by date",
            initial = from15.month(may21),
            kind = DateRangeKind.History,
            onUse = {},
            onClear = {},
            onDismiss = {},
            today = may21,
            calendarStart = from15,
        )
    }

    @Composable
    private fun Reports(
        tab: ReportTab,
        isChoosing: Boolean = false,
    ) = ReportsFlowContent(ReportSample.fromDay15(tab), ReportsPageSetup(isMonthReadyOn = true), isChoosing, {}, {})

    @Test
    fun more_default() = capture { Hub("Monday", "Day 1") }

    @Test
    fun more_default_dark() = capture(dark = true) { Hub("Monday", "Day 1") }

    @Test
    fun more_chosen() = capture { Hub("Sunday", "Day 15") }

    @Test
    fun more_chosen_dark() = capture(dark = true) { Hub("Sunday", "Day 15") }

    @Test
    fun week_default() = capture { Week(WeekStart.REGION) }

    @Test
    fun week_default_dark() = capture(dark = true) { Week(WeekStart.REGION) }

    @Test
    fun week_chosen() = capture { Week(WeekStart.SUNDAY) }

    @Test
    fun week_chosen_dark() = capture(dark = true) { Week(WeekStart.SUNDAY) }

    @Test
    fun month_default() = capture { Month(1, canSave = false) }

    @Test
    fun month_default_dark() = capture(dark = true) { Month(1, canSave = false) }

    @Test
    fun month_day15() = capture { Month(15) }

    @Test
    fun month_day15_dark() = capture(dark = true) { Month(15) }

    @Test
    fun month_day31() = capture { Month(31) }

    @Test
    fun month_day31_dark() = capture(dark = true) { Month(31) }

    @Test
    fun month_not_saved() = capture { Month(15, isNotSaved = true) }

    @Test
    fun month_not_saved_dark() = capture(dark = true) { Month(15, isNotSaved = true) }

    @Test
    fun month_saving() = capture { Month(15, canSave = false, isSaving = true) }

    @Test
    fun month_saving_dark() = capture(dark = true) { Month(15, canSave = false, isSaving = true) }

    @Test
    fun home_budget() = capture { Home(previewHomeBudgetFromDay15) }

    @Test
    fun home_budget_dark() = capture(dark = true) { Home(previewHomeBudgetFromDay15) }

    @Test
    fun home_no_budget() = capture { Home(previewHomeNoBudgetFromDay15) }

    @Test
    fun home_no_budget_dark() = capture(dark = true) { Home(previewHomeNoBudgetFromDay15) }

    @Test
    fun home_first_day() = capture { Home(previewHomeFirstDayFromDay15) }

    @Test
    fun home_first_day_dark() = capture(dark = true) { Home(previewHomeFirstDayFromDay15) }

    @Test
    fun journal_day15() = capture { Journal() }

    @Test
    fun journal_day15_dark() = capture(dark = true) { Journal() }

    @Test
    fun picker_this_month() = capture { Picker() }

    @Test
    fun picker_this_month_dark() = capture(dark = true) { Picker() }

    @Test
    @Config(qualifiers = REPORT)
    fun reports_month() = capture { Reports(ReportTab.Spending) }

    @Test
    @Config(qualifiers = REPORT)
    fun reports_month_dark() = capture(dark = true) { Reports(ReportTab.Spending) }

    @Test
    @Config(qualifiers = REPORT_SHEET)
    fun dates_month() = capture { Reports(ReportTab.Spending, isChoosing = true) }

    @Test
    @Config(qualifiers = REPORT_SHEET)
    fun dates_month_dark() = capture(dark = true) { Reports(ReportTab.Spending, isChoosing = true) }

    @Test
    @Config(qualifiers = REPORT)
    fun reports_ready() = capture { Reports(ReportTab.Plans) }

    @Test
    @Config(qualifiers = REPORT)
    fun reports_ready_dark() = capture(dark = true) { Reports(ReportTab.Plans) }

    @Test
    @Config(qualifiers = COMPACT)
    fun month_day15_compact() = capture { Month(15) }

    @Test
    @Config(qualifiers = COMPACT)
    fun week_chosen_compact() = capture { Week(WeekStart.SUNDAY) }

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun month_day15_landscape() = capture { Month(15) }

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun week_chosen_landscape() = capture { Week(WeekStart.SUNDAY) }

    @Test
    fun month_day31_font200() = capture(fontScale = 2f) { Month(31) }

    @Test
    fun week_chosen_font200() = capture(fontScale = 2f) { Week(WeekStart.SUNDAY) }

    @Test
    fun home_budget_font200() = capture(fontScale = 2f) { Home(previewHomeBudgetFromDay15) }

    @Test
    fun home_no_budget_font200() = capture(fontScale = 2f) { Home(previewHomeNoBudgetFromDay15) }

    @Test
    fun month_day15_font130() = capture(fontScale = 1.3f) { Month(15) }

    private companion object {
        const val SETTLE_MILLIS = 1_000L
    }
}
