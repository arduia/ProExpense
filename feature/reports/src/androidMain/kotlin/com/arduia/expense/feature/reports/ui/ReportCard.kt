package com.arduia.expense.feature.reports.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.reports.R
import com.arduia.expense.feature.reports.ReportPeriod
import com.arduia.expense.feature.reports.ReportPeriodKind
import com.arduia.expense.feature.reports.ReportTab
import com.arduia.expense.feature.reports.ReportsPage
import com.arduia.expense.feature.reports.ui.preview.ReportSample
import com.arduia.expense.feature.reports.words.ReportTarget
import com.arduia.expense.feature.reports.words.ReportTiles
import com.arduia.expense.feature.reports.words.ReportWords
import com.arduia.expense.feature.reports.words.figure
import com.arduia.expense.ui.design.ProCalendarDays
import com.arduia.expense.ui.design.ProCalendarLegend
import com.arduia.expense.ui.design.ProCalendarMonths
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProTopicTabs
import com.arduia.expense.ui.design.ProWeekBar
import com.arduia.expense.ui.design.ProWeekChart
import com.arduia.expense.ui.design.currencySymbol
import com.arduia.expense.ui.design.weekBarLabels
import com.arduia.expense.ui.design.weekSwipe
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.datetime.LocalDate

/** From this text size on, short words beside each other no longer fit and move under each other. */
internal const val LARGE_TEXT_SCALE = 1.3f

@Composable
internal fun isLargeText(): Boolean = LocalDensity.current.fontScale >= LARGE_TEXT_SCALE

/** What the calendar card shows; one object, so dates, figures and marks always change together. */
@Immutable
internal class ReportCardState(
    val page: ReportsPage,
    val tab: ReportTab,
    val selectedDay: LocalDate?,
    val firstDayOfWeek: Int,
)

/** The main card: figure, calendar and topic tabs. A swipe steps to the dates before or after (R3). */
@Composable
internal fun ReportCard(
    state: ReportCardState,
    words: ReportWords,
    onEvent: (ReportEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    val report = state.page.report
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    ReportCardFrame(
        tab = state.tab,
        onEvent = onEvent,
        modifier = modifier.stepActions(state.page, onEvent),
        contentModifier = Modifier.weekSwipe(isRtl, dimens.space24) { onEvent(ReportEvent.Step(it)) },
    ) {
        ReportFigureHeader(words.figure(report, state.tab))
        ReportCalendar(state, words, onEvent)
    }
}

/** The card without its data, so the loading shape stands exactly where the figures will. */
@Composable
internal fun ReportCardFrame(
    tab: ReportTab,
    onEvent: (ReportEvent) -> Unit,
    modifier: Modifier = Modifier,
    contentModifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    ProCard(modifier = modifier.fillMaxWidth(), padding = 0.dp) {
        Column {
            Column(
                modifier = contentModifier.fillMaxWidth().padding(dimens.space14),
                verticalArrangement = Arrangement.spacedBy(dimens.space10),
            ) { content() }
            ProTopicTabs(
                labels =
                    listOf(
                        stringResource(R.string.reports_tab_spending),
                        stringResource(R.string.reports_tab_money),
                        stringResource(R.string.reports_tab_people),
                        stringResource(R.string.reports_tab_plans),
                    ),
                selectedIndex = tab.ordinal,
                onSelect = { onEvent(ReportEvent.Tab(ReportTab.entries[it])) },
            )
        }
    }
}

@Composable
private fun Modifier.stepActions(
    page: ReportsPage,
    onEvent: (ReportEvent) -> Unit,
): Modifier {
    val earlier = stringResource(R.string.reports_previous_period)
    val later = stringResource(R.string.reports_next_period)
    val back = CustomAccessibilityAction(earlier) { onEvent(ReportEvent.Step(-1)).let { true } }
    val forward = CustomAccessibilityAction(later) { onEvent(ReportEvent.Step(1)).let { true } }
    return semantics {
        customActions = listOfNotNull(back.takeIf { page.canGoBack }, forward.takeIf { page.canGoForward })
    }
}

@Composable
private fun ReportCalendar(
    state: ReportCardState,
    words: ReportWords,
    onEvent: (ReportEvent) -> Unit,
) {
    val report = state.page.report
    val tiles = remember(report, state.tab, words) { ReportTiles(words, report, state.tab) }
    when {
        report.period.showsMonths -> {
            val months = remember(tiles) { tiles.months() }
            ProCalendarMonths(
                tiles = months,
                onClick = {
                    val month = ReportPeriod.month(report.period.months()[it])
                    onEvent(ReportEvent.Open(ReportTarget.Dates(month)))
                },
            )
        }
        report.period.kind == ReportPeriodKind.Week && state.tab == ReportTab.Spending -> ReportWeekBars(state, words, onEvent)
        else -> {
            val days = remember(tiles, state.firstDayOfWeek) { tiles.days(state.firstDayOfWeek) }
            ProCalendarDays(
                weekdays = remember(words, state.firstDayOfWeek) { words.dates.weekdays(state.firstDayOfWeek) },
                tiles = remember(tiles, days, state.selectedDay) { days.map { it?.let { day -> tiles.day(day, state.selectedDay) } } },
                onClick = { days[it]?.let { day -> onEvent(ReportEvent.Day(day)) } },
            )
        }
    }
    val isBars = report.period.kind == ReportPeriodKind.Week && state.tab == ReportTab.Spending
    if (!isBars && tiles.hasMarks) ReportLegend(tiles, isMonths = report.period.showsMonths, tab = state.tab)
}

private const val DARK_PAPER = 0.5f

@Composable
private fun ReportLegend(
    tiles: ReportTiles,
    isMonths: Boolean,
    tab: ReportTab,
) {
    if (isLargeText() && tab == ReportTab.Spending) {
        // The strongest shade is the darkest one by day and the lightest one at night.
        val isDark = ProExpenseTheme.colors.paper.luminance() < DARK_PAPER
        val sentence =
            when {
                isMonths && isDark -> R.string.reports_legend_large_months_dark
                isMonths -> R.string.reports_legend_large_months
                isDark -> R.string.reports_legend_large_dark
                else -> R.string.reports_legend_large
            }
        Text(
            text = stringResource(sentence),
            style = ProExpenseTheme.typography.captionMedium,
            color = ProExpenseTheme.colors.onSurfaceMuted,
        )
    } else {
        ProCalendarLegend(tiles.legend())
    }
}

/** A spending week is the app's own week chart: sliding reads the days, a tap opens one. */
@Composable
private fun ReportWeekBars(
    state: ReportCardState,
    words: ReportWords,
    onEvent: (ReportEvent) -> Unit,
) {
    val report = state.page.report
    val days = report.period.days()
    var active by remember(report.period) { mutableStateOf<Int?>(null) }
    val bars =
        remember(report, words) {
            val letters = words.dates.weekdays(state.firstDayOfWeek)
            val most =
                report.spending.perTile.values
                    .maxOrNull() ?: 0
            days.mapIndexed { index, day ->
                val cents = report.spending.perTile[day] ?: 0
                ProWeekBar(
                    letter = letters[index],
                    amountLabels = weekBarLabels(cents, currencySymbol(words.homeCurrency)),
                    fraction = if (most > 0) cents.toFloat() / most else 0f,
                    isFuture = day > report.today,
                    description = "${words.dates.day(day)}, ${words.money(cents)}",
                )
            }
        }
    ProWeekChart(
        bars = bars,
        selectedIndex = state.selectedDay?.let(days::indexOf) ?: -1,
        activeIndex = active,
        onActive = { active = it },
        onSelect = { onEvent(ReportEvent.Day(days[it])) },
        growthKey = report.period,
        maxBleed = ProExpenseTheme.dimensions.space14,
    )
}

@Preview(name = "Report card — month", widthDp = 328, showBackground = true)
@Composable
private fun ReportCardPreview() {
    ProExpenseTheme { ReportCardPreviewHost(ReportTab.Spending) }
}

@Preview(name = "Report card — plans", widthDp = 328, showBackground = true)
@Composable
private fun ReportCardPlansPreview() {
    ProExpenseTheme { ReportCardPreviewHost(ReportTab.Plans) }
}

@Composable
private fun ReportCardPreviewHost(tab: ReportTab) {
    val page = ReportSample.page(ReportSample.May)
    Box(contentAlignment = Alignment.Center) {
        ReportCard(ReportCardState(page, tab, null, ReportSample.SUNDAY), rememberReportWords(ReportSample.Today), {})
    }
}
