package com.arduia.expense.feature.reports.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.reports.R
import com.arduia.expense.feature.reports.Report
import com.arduia.expense.feature.reports.ReportLineDay
import com.arduia.expense.feature.reports.ReportTab
import com.arduia.expense.feature.reports.linesOf
import com.arduia.expense.feature.reports.ui.preview.ReportSample
import com.arduia.expense.feature.reports.words.ReportLineWords
import com.arduia.expense.feature.reports.words.ReportWords
import com.arduia.expense.feature.reports.words.cents
import com.arduia.expense.feature.reports.words.line
import com.arduia.expense.ui.design.DayHeader
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.TransactionRow
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.datetime.LocalDate

/** One day with its total and the app's own entry rows. */
@Composable
internal fun ReportDayGroup(
    day: ReportLineDay,
    title: String,
    report: Report,
    words: ReportWords,
    onEvent: (ReportEvent) -> Unit,
    modifier: Modifier = Modifier,
    withOriginal: Boolean = false,
) {
    val dimens = ProExpenseTheme.dimensions
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(dimens.space6)) {
        DayHeader(
            title = title,
            total = day.totals?.joinToString(" + ") { words.cents(it) }.orEmpty(),
            horizontalInset = dimens.space4,
        )
        ProCard(modifier = Modifier.fillMaxWidth(), padding = 0.dp) {
            if (day.lines.isEmpty()) {
                NothingOnThisDay()
            } else {
                Column(Modifier.padding(horizontal = dimens.space6)) {
                    day.lines.forEachIndexed { index, line ->
                        EntryRow(words.line(line, report, withOriginal), index < day.lines.lastIndex, onEvent)
                    }
                }
            }
        }
    }
}

@Composable
private fun EntryRow(
    line: ReportLineWords,
    showDivider: Boolean,
    onEvent: (ReportEvent) -> Unit,
) {
    TransactionRow(
        categoryId = line.categoryId,
        note = line.title,
        meta = line.detail,
        amount = line.amount,
        rowKind = line.kind,
        showDivider = showDivider,
        leadsOn = line.target != null,
        onClick = line.target?.let { target -> { onEvent(ReportEvent.Open(target)) } },
    )
}

@Composable
private fun NothingOnThisDay() {
    val dimens = ProExpenseTheme.dimensions
    Text(
        text = stringResource(R.string.reports_nothing_on_day),
        style = ProExpenseTheme.typography.body,
        color = ProExpenseTheme.colors.onSurfaceMuted,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(horizontal = dimens.space14, vertical = dimens.space24),
    )
}

/** A chosen day in place of the details (R6). */
@Composable
internal fun ReportDayView(
    day: LocalDate,
    tab: ReportTab,
    report: Report,
    words: ReportWords,
    onEvent: (ReportEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        ReportDayGroup(report.linesOf(tab, day), words.dates.dayTitle(day), report, words, onEvent)
        ProTextAction(
            text = stringResource(R.string.reports_back_to, words.period(report.period)),
            onClick = { onEvent(ReportEvent.Day(day)) },
            style = ProExpenseTheme.typography.bodySemiBold,
            color = ProExpenseTheme.colors.primaryText,
        )
    }
}

@Preview(name = "Day — three entries", widthDp = 328, showBackground = true)
@Composable
private fun ReportDayViewPreview() {
    ProExpenseTheme { ReportDayPreviewHost(LocalDate(2026, 5, 11)) }
}

@Preview(name = "Day — nothing", widthDp = 328, showBackground = true)
@Composable
private fun ReportDayViewEmptyPreview() {
    ProExpenseTheme { ReportDayPreviewHost(LocalDate(2026, 5, 13)) }
}

@Composable
private fun ReportDayPreviewHost(day: LocalDate) {
    val report = ReportSample.page(ReportSample.May).report
    ReportDayView(day, ReportTab.Spending, report, rememberReportWords(ReportSample.Today), {})
}
