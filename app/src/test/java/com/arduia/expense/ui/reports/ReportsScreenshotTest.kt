package com.arduia.expense.ui.reports

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.feature.reports.PreparingDates
import com.arduia.expense.feature.reports.ReportChip
import com.arduia.expense.feature.reports.ReportFigure
import com.arduia.expense.feature.reports.ReportPeriod
import com.arduia.expense.feature.reports.ReportSources
import com.arduia.expense.feature.reports.ReportTab
import com.arduia.expense.feature.reports.ReportsUiState
import com.arduia.expense.feature.reports.ui.ReportsFlowContent
import com.arduia.expense.feature.reports.ui.ReportsPageSetup
import com.arduia.expense.feature.reports.ui.preview.ReportSample
import com.arduia.expense.feature.reports.words.ReportCategoryLook
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val TALL = "w360dp-h1040dp"
private const val PAGE = "w360dp-h960dp"
private const val PHONE = "w360dp-h800dp"
private const val COMPACT = "w320dp-h640dp"
private const val LANDSCAPE = "w844dp-h390dp"

/** Every state of the Reports page, its lists and the Choose dates sheet, as drawn in the design (REQ-REP-2). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = PAGE)
@Category(ScreenshotTests::class)
class ReportsScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val may11 = LocalDate(2026, 5, 11)

    private fun capture(
        state: ReportsUiState,
        dark: Boolean = false,
        fontScale: Float = 1f,
        direction: LayoutDirection = LayoutDirection.Ltr,
        setup: ReportsPageSetup = ReportsPageSetup(isMonthReadyOn = false),
        choosing: Boolean = false,
        scrolled: Boolean = false,
    ) {
        rule.setContent {
            Frame(dark, fontScale, direction) { ReportsFlowContent(state, setup, choosing, {}, {}) }
        }
        if (scrolled) rule.onAllNodes(hasScrollAction()).onFirst().performTouchInput { swipeUp() }
        rule.onRoot().captureRoboImageWithTolerance()
    }

    @Composable
    private fun Frame(
        dark: Boolean,
        fontScale: Float,
        direction: LayoutDirection,
        content: @Composable () -> Unit,
    ) {
        CompositionLocalProvider(
            LocalDensity provides Density(LocalDensity.current.density, fontScale),
            LocalLayoutDirection provides direction,
        ) {
            ProExpenseTheme(darkTheme = dark) {
                Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) { content() }
            }
        }
    }

    private fun tab(tab: ReportTab) = ReportSample.state(tab = tab)

    @Test
    @Config(qualifiers = TALL)
    fun spending() = capture(tab(ReportTab.Spending))

    @Test
    @Config(qualifiers = TALL)
    fun spending_dark() = capture(tab(ReportTab.Spending), dark = true)

    @Test
    @Config(qualifiers = TALL)
    fun money() = capture(tab(ReportTab.Money))

    @Test
    @Config(qualifiers = TALL)
    fun money_dark() = capture(tab(ReportTab.Money), dark = true)

    @Test
    @Config(qualifiers = TALL)
    fun people() = capture(tab(ReportTab.People))

    @Test
    @Config(qualifiers = TALL)
    fun people_dark() = capture(tab(ReportTab.People), dark = true)

    private val fromSplits = ReportSample.state(tab = ReportTab.People, sources = ReportSample.withPeopleFromSplits)

    @Test
    @Config(qualifiers = TALL)
    fun people_from_splits() = capture(fromSplits)

    @Test
    @Config(qualifiers = TALL)
    fun people_from_splits_dark() = capture(fromSplits, dark = true)

    @Test
    @Config(qualifiers = TALL)
    fun people_from_splits_font200() = capture(fromSplits, fontScale = 2f)

    @Test
    @Config(qualifiers = TALL)
    fun plans() = capture(tab(ReportTab.Plans))

    @Test
    @Config(qualifiers = TALL)
    fun plans_dark() = capture(tab(ReportTab.Plans), dark = true)

    @Test fun week() = capture(ReportSample.state(ReportSample.Week))

    @Test fun week_dark() = capture(ReportSample.state(ReportSample.Week), dark = true)

    @Test fun week_day() = capture(ReportSample.state(ReportSample.Week, day = may11))

    @Test fun week_day_dark() = capture(ReportSample.state(ReportSample.Week, day = may11), dark = true)

    @Test fun day() = capture(ReportSample.state(day = may11))

    @Test fun day_dark() = capture(ReportSample.state(day = may11), dark = true)

    @Test fun day_nothing() = capture(ReportSample.state(day = LocalDate(2026, 5, 13)))

    @Test fun year() = capture(ReportSample.state(ReportSample.Year))

    @Test fun year_dark() = capture(ReportSample.state(ReportSample.Year), dark = true)

    @Test fun custom() = capture(ReportSample.state(ReportSample.Custom))

    @Test fun custom_dark() = capture(ReportSample.state(ReportSample.Custom), dark = true)

    @Test fun money_week() = capture(ReportSample.state(ReportSample.Week, ReportTab.Money))

    @Test fun money_week_dark() = capture(ReportSample.state(ReportSample.Week, ReportTab.Money), dark = true)

    @Test fun money_year() = capture(ReportSample.state(ReportSample.Year, ReportTab.Money))

    @Test fun money_year_dark() = capture(ReportSample.state(ReportSample.Year, ReportTab.Money), dark = true)

    @Test fun people_year() = capture(ReportSample.state(ReportSample.Year, ReportTab.People))

    @Test fun plans_year() = capture(ReportSample.state(ReportSample.Year, ReportTab.Plans))

    private val loading = ReportsUiState(isLoading = true, opening = PreparingDates(ReportChip.ThisMonth))

    @Test fun loading() = capture(loading)

    @Test fun loading_dark() = capture(loading, dark = true)

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun loading_landscape_font200() = capture(loading, fontScale = 2f)

    @Test
    @Config(qualifiers = COMPACT)
    fun loading_custom_dates() = capture(loading.copy(opening = PreparingDates(period = ReportSample.Custom)))

    private val changing = ReportSample.state().copy(preparing = PreparingDates(ReportChip.LastMonth))

    @Test fun preparing() = capture(changing)

    @Test fun preparing_dark() = capture(changing, dark = true)

    @Test fun preparing_font200() = capture(changing, fontScale = 2f)

    @Test fun first_use() = capture(ReportSample.firstUse())

    @Test fun first_use_dark() = capture(ReportSample.firstUse(), dark = true)

    private val august = ReportPeriod.month(LocalDate(2025, 8, 1))

    @Test fun empty_period() = capture(ReportSample.state(august))

    @Test fun empty_period_dark() = capture(ReportSample.state(august), dark = true)

    private val onlyRecords = ReportSources(records = ReportSample.sources.records)

    @Test fun empty_tab() = capture(ReportSample.state(tab = ReportTab.People, sources = onlyRecords))

    @Test fun empty_tab_dark() = capture(ReportSample.state(tab = ReportTab.People, sources = onlyRecords), dark = true)

    @Test fun empty_plans() = capture(ReportSample.state(tab = ReportTab.Plans, sources = onlyRecords))

    @Test fun error() = capture(ReportsUiState(hasFailed = true))

    @Test fun error_dark() = capture(ReportsUiState(hasFailed = true), dark = true)

    @Test fun over_budget() = capture(ReportSample.state(tab = ReportTab.Money, sources = ReportSample.overBudget))

    @Test fun over_budget_dark() = capture(ReportSample.state(tab = ReportTab.Money, sources = ReportSample.overBudget), dark = true)

    /** The largest amounts the app takes, with long names of the user's own. */
    @Test fun large_amounts() = capture(largeState(), setup = longNames)

    @Test fun large_amounts_dark() = capture(largeState(), setup = longNames, dark = true)

    private fun largeState() = ReportSample.state(sources = ReportSample.large)

    private val longNames =
        ReportsPageSetup(
            ReportCategoryLook(names = mapOf("food" to "Groceries, eating out and everything for the kitchen at home")),
        )

    @Test fun font130() = capture(tab(ReportTab.Spending), fontScale = 1.3f)

    @Test fun font200() = capture(tab(ReportTab.Spending), fontScale = 2f)

    @Test fun font200_dark() = capture(tab(ReportTab.Spending), fontScale = 2f, dark = true)

    @Test fun font200_scrolled() = capture(tab(ReportTab.Money), fontScale = 2f, scrolled = true)

    @Test fun rtl() = capture(tab(ReportTab.Spending), direction = LayoutDirection.Rtl)

    @Test fun rtl_dark() = capture(tab(ReportTab.Spending), direction = LayoutDirection.Rtl, dark = true)

    @Test
    @Config(qualifiers = COMPACT)
    fun compact() = capture(tab(ReportTab.Money))

    @Test
    @Config(qualifiers = COMPACT)
    fun compact_font200_first_use() = capture(ReportSample.firstUse(), fontScale = 2f)

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun landscape() = capture(tab(ReportTab.Spending))

    private val food = ReportSample.state().copy(figure = ReportFigure.Category(CategoryId("food").value))

    @Test
    @Config(qualifiers = PHONE)
    fun entries() = capture(food)

    @Test
    @Config(qualifiers = PHONE)
    fun entries_dark() = capture(food, dark = true)

    @Test
    @Config(qualifiers = PHONE)
    fun entries_foreign() = capture(ReportSample.state().copy(figure = ReportFigure.Foreign))

    @Test
    @Config(qualifiers = PHONE)
    fun entries_categories() = capture(ReportSample.state().copy(figure = ReportFigure.Categories))

    @Test
    @Config(qualifiers = PHONE)
    fun entries_nothing() = capture(ReportSample.state().copy(figure = ReportFigure.Category("gone")))

    @Test
    @Config(qualifiers = PHONE)
    fun entries_font200() = capture(food, fontScale = 2f)

    @Test
    @Config(qualifiers = PHONE)
    fun dates_week() = capture(ReportSample.state(ReportSample.Week), choosing = true)

    @Test
    @Config(qualifiers = PHONE)
    fun dates_week_dark() = capture(ReportSample.state(ReportSample.Week), choosing = true, dark = true)

    @Test
    @Config(qualifiers = PHONE)
    fun dates_month() = capture(ReportSample.state(), choosing = true)

    @Test
    @Config(qualifiers = PHONE)
    fun dates_month_dark() = capture(ReportSample.state(), choosing = true, dark = true)

    @Test
    @Config(qualifiers = PHONE)
    fun dates_year() = capture(ReportSample.state(ReportSample.Year), choosing = true)

    @Test
    @Config(qualifiers = PHONE)
    fun dates_year_dark() = capture(ReportSample.state(ReportSample.Year), choosing = true, dark = true)

    @Test
    @Config(qualifiers = PHONE)
    fun dates_custom() = capture(ReportSample.state(ReportSample.Custom), choosing = true)

    @Test
    @Config(qualifiers = PHONE)
    fun dates_custom_dark() = capture(ReportSample.state(ReportSample.Custom), choosing = true, dark = true)

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun dates_week_landscape() = capture(ReportSample.state(ReportSample.Week), choosing = true)

    @Test
    @Config(qualifiers = COMPACT)
    fun dates_month_compact_font200() = capture(ReportSample.state(), choosing = true, fontScale = 2f)
}
