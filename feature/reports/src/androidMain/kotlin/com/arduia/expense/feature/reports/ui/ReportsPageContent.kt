package com.arduia.expense.feature.reports.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arduia.expense.date.CalendarStart
import com.arduia.expense.feature.reports.PreparingDates
import com.arduia.expense.feature.reports.R
import com.arduia.expense.feature.reports.ReportChip
import com.arduia.expense.feature.reports.ReportTab
import com.arduia.expense.feature.reports.ReportsPage
import com.arduia.expense.feature.reports.ReportsUiState
import com.arduia.expense.feature.reports.ui.preview.ReportSample
import com.arduia.expense.feature.reports.words.ReportCategoryLook
import com.arduia.expense.feature.reports.words.ReportWords
import com.arduia.expense.feature.reports.words.rows
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProLoadingMessage
import com.arduia.expense.ui.design.ProSwitch
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.proSwitchRow
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

/** The vocabulary of the page in the app's language. */
@Composable
internal fun rememberReportWords(
    today: LocalDate,
    homeCurrency: String = "USD",
    categories: ReportCategoryLook = ReportCategoryLook(),
): ReportWords {
    val resources = LocalContext.current.resources
    val locale = LocalConfiguration.current.locales[0]
    return remember(resources, locale, today, homeCurrency, categories) {
        ReportWords(resources, locale, today, homeCurrency, categories)
    }
}

/** Settings around the page that are not part of its data. */
data class ReportsPageSetup(
    val categories: ReportCategoryLook = ReportCategoryLook(),
    /** Null hides the switch. */
    val isMonthReadyOn: Boolean? = null,
)

/** The Reports page (REQ-REP-2) once it has settled, without its data sources; [ReportsLoading] comes before it. */
@Composable
fun ReportsPageContent(
    state: ReportsUiState,
    setup: ReportsPageSetup,
    onEvent: (ReportEvent) -> Unit,
    modifier: Modifier = Modifier,
    scroll: ScrollState = rememberScrollState(),
) {
    val dimens = ProExpenseTheme.dimensions
    val page = state.page
    Column(modifier.fillMaxSize().background(ProExpenseTheme.colors.paper).statusBarsPadding()) {
        ReportsHeader(canDownload = page != null, isOffered = !state.isFirstUse, onEvent = onEvent)
        BoxWithConstraints {
            val viewport = maxHeight
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(scroll)
                        .navigationBarsPadding()
                        .padding(horizontal = dimens.space16, vertical = dimens.space10),
                verticalArrangement = Arrangement.spacedBy(dimens.space10),
            ) {
                when {
                    state.isFirstUse -> CenteredMessage(firstUseMessage(), viewport, onEvent)
                    page != null -> SettledPage(state, page, setup, onEvent)
                    else -> {
                        ReportDatesRow(state.chip, null, onEvent)
                        if (state.hasFailed) ReportMessageBlock(errorMessage(), onEvent)
                    }
                }
            }
        }
    }
}

/** All there is until the first page is complete (REQ-UI-6 R11): what is coming, and the way back. */
@Composable
internal fun ReportsLoading(
    dates: PreparingDates?,
    onEvent: (ReportEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    Column(modifier.fillMaxSize().background(ProExpenseTheme.colors.paper).statusBarsPadding()) {
        ReportsHeader(canDownload = false, isOffered = false, onEvent = onEvent)
        BoxWithConstraints(Modifier.navigationBarsPadding()) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = maxHeight)
                        .padding(dimens.space24),
                contentAlignment = Alignment.Center,
            ) {
                ProLoadingMessage(
                    title = stringResource(R.string.reports_loading),
                    detail = dates?.let { openingDates(it) },
                )
            }
        }
    }
}

@Composable
private fun openingDates(dates: PreparingDates): String? {
    val chip = dates.chip
    val period = dates.period
    return when {
        chip != null -> stringResource(chip.label)
        // The report's own "today" is not read yet; it only decides whether the year is said.
        period != null -> {
            val today = remember { Clock.System.todayIn(TimeZone.currentSystemDefault()) }
            rememberReportWords(today).period(period)
        }
        else -> null
    }
}

@Composable
private fun CenteredMessage(
    message: ReportMessage,
    viewport: Dp,
    onEvent: (ReportEvent) -> Unit,
) {
    Column(Modifier.heightIn(min = viewport * MESSAGE_HEIGHT), verticalArrangement = Arrangement.Center) {
        ReportMessageBlock(message, onEvent)
    }
}

private const val MESSAGE_HEIGHT = 0.8f

@Composable
private fun ReportsHeader(
    canDownload: Boolean,
    isOffered: Boolean,
    onEvent: (ReportEvent) -> Unit,
) {
    val download: @Composable () -> Unit = {
        ProTextAction(
            text = stringResource(R.string.reports_download),
            onClick = { onEvent(ReportEvent.Download) },
            style = ProExpenseTheme.typography.rowLabel,
            color = with(ProExpenseTheme.colors) { if (canDownload) primaryText else inactive },
            enabled = canDownload,
        )
    }
    val isBelow = isLargeText()
    ProFlatHeader(
        title = stringResource(R.string.reports_title),
        eyebrow = stringResource(R.string.reports_eyebrow),
        onBack = { onEvent(ReportEvent.Back) },
        systemBack = false,
        inset = ProExpenseTheme.dimensions.space16,
        trailing = download.takeIf { isOffered && !isBelow },
        content = download.takeIf { isOffered && isBelow },
    )
}

@Composable
private fun SettledPage(
    state: ReportsUiState,
    page: ReportsPage,
    setup: ReportsPageSetup,
    onEvent: (ReportEvent) -> Unit,
) {
    val report = page.report
    val words = rememberReportWords(report.today, report.homeCurrency, setup.categories)
    val day = state.selectedDay
    ReportDatesRow(
        selected = page.chip,
        chosen = if (page.chip == null) words.dates.chip(report.period) else null,
        onEvent = onEvent,
    )
    ReportCard(ReportCardState(page, state.tab, day), words, onEvent)
    if (day != null) {
        ReportDayView(day, state.tab, report, words, onEvent)
        return
    }
    val message = words.emptyMessage(page, state.tab)
    if (message != null) {
        ProCard(Modifier.fillMaxWidth(), padding = 0.dp) { ReportMessageBlock(message, onEvent) }
    } else {
        val rows = remember(words, report, state.tab) { words.rows(report, state.tab) }
        if (rows.isNotEmpty()) ReportDetails(rows, setup.categories, onEvent)
    }
    if (state.tab == ReportTab.Plans && setup.isMonthReadyOn != null) {
        MonthReadyCard(setup.isMonthReadyOn, page.dates.calendarStart.monthDay, onEvent)
    }
}

/** The one reminder this page has (R14); off until the user wants it. */
@Composable
private fun MonthReadyCard(
    isOn: Boolean,
    monthDay: Int,
    onEvent: (ReportEvent) -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    ProCard(Modifier.fillMaxWidth(), padding = 0.dp) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .proSwitchRow(isOn, { onEvent(ReportEvent.MonthReady(it)) })
                    .padding(horizontal = dimens.space14, vertical = dimens.space12),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimens.space10),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(dimens.space2)) {
                Text(
                    text = stringResource(R.string.reports_month_ready_title),
                    style = ProExpenseTheme.typography.rowLabel,
                    color = colors.onSurface,
                )
                Text(
                    text =
                        if (monthDay == CalendarStart.FIRST_DAY) {
                            stringResource(R.string.reports_month_ready_body)
                        } else {
                            stringResource(R.string.reports_month_ready_body_day, monthDay)
                        },
                    style = ProExpenseTheme.typography.captionMedium,
                    color = colors.onSurfaceMuted,
                )
            }
            ProSwitch(checked = isOn)
        }
    }
}

@Preview(name = "Reports — spending", widthDp = 360, heightDp = 1040)
@Composable
private fun ReportsSpendingPreview() = PagePreview(ReportSample.state())

@Preview(name = "Reports — money", widthDp = 360, heightDp = 1040)
@Composable
private fun ReportsMoneyPreview() = PagePreview(ReportSample.state(tab = ReportTab.Money))

@Preview(name = "Reports — people", widthDp = 360, heightDp = 1040)
@Composable
private fun ReportsPeoplePreview() = PagePreview(ReportSample.state(tab = ReportTab.People))

@Preview(name = "Reports — plans", widthDp = 360, heightDp = 1040)
@Composable
private fun ReportsPlansPreview() = PagePreview(ReportSample.state(tab = ReportTab.Plans))

@Preview(name = "Reports — month from day 15", widthDp = 360, heightDp = 1040)
@Composable
private fun ReportsFromDay15Preview() = PagePreview(ReportSample.fromDay15())

@Preview(name = "Reports — loading, error, first use", widthDp = 360, heightDp = 2700)
@Composable
private fun ReportsOtherStatesPreview() {
    ProExpenseTheme {
        Column {
            listOf(ReportsUiState(hasFailed = true), ReportSample.firstUse()).forEach {
                ReportsPageContent(it, ReportsPageSetup(), {}, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PagePreview(state: ReportsUiState) {
    ProExpenseTheme { ReportsPageContent(state, ReportsPageSetup(isMonthReadyOn = false), {}) }
}

@Preview(name = "Reports — loading", widthDp = 360, heightDp = 800)
@Composable
private fun ReportsLoadingPreview() {
    ProExpenseTheme { ReportsLoading(PreparingDates(ReportChip.ThisMonth), {}) }
}
