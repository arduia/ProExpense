package com.arduia.expense.feature.reports.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.feature.reports.R
import com.arduia.expense.feature.reports.Report
import com.arduia.expense.feature.reports.ReportFigure
import com.arduia.expense.feature.reports.ReportLineDay
import com.arduia.expense.feature.reports.linesBehind
import com.arduia.expense.feature.reports.totals
import com.arduia.expense.feature.reports.ui.preview.ReportSample
import com.arduia.expense.feature.reports.words.ReportWords
import com.arduia.expense.feature.reports.words.categoryRows
import com.arduia.expense.feature.reports.words.lineTitle
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.theme.ProExpenseTheme

/** What is behind a figure (R7): its total, and everything that adds up to it, newest first. */
@Composable
internal fun ReportEntriesScreen(
    figure: ReportFigure,
    report: Report,
    words: ReportWords,
    onEvent: (ReportEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    val days = remember<List<ReportLineDay>>(report, figure) { report.linesBehind(figure) }
    val isCategories = figure == ReportFigure.Categories
    val lines = days.sumOf { it.lines.size }
    val isEmpty = if (isCategories) report.spending.categories.isEmpty() else lines == 0
    val total =
        if (isCategories) words.money(report.spending.totalCents) else days.totals().joinToString(" + ") { words.money(it) }
    val count =
        if (isCategories) {
            words.count(R.plurals.reports_all_categories, report.spending.categories.size)
        } else {
            words.count(R.plurals.reports_entry_count, lines)
        }
    Column(modifier.fillMaxSize().background(ProExpenseTheme.colors.paper).statusBarsPadding()) {
        ProFlatHeader(
            title = words.lineTitle(figure),
            eyebrow = words.dates.range(report.period.span, withYear = true),
            onBack = { onEvent(ReportEvent.Back) },
            systemBack = false,
            inset = dimens.space16,
        )
        if (isEmpty) {
            ReportMessageBlock(ReportMessage(stringResource(R.string.reports_nothing_here)), onEvent)
            return
        }
        val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        LazyColumn(
            contentPadding =
                PaddingValues(
                    start = dimens.space16,
                    end = dimens.space16,
                    top = dimens.space14,
                    bottom = bottom + dimens.space24,
                ),
            verticalArrangement = Arrangement.spacedBy(dimens.space6),
        ) {
            item(key = "total") { TotalLine(total, count) }
            if (isCategories) {
                item(key = "categories") {
                    ReportDetails(words.categoryRows(report.spending.categories), words.categories, onEvent)
                }
            }
            items(days, key = { it.day.toString() }) { day ->
                ReportDayGroup(day, words.dates.dayShort(day.day), report, words, onEvent, withOriginal = figure == ReportFigure.Foreign)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TotalLine(
    total: String,
    count: String,
) {
    FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            text = total,
            style = ProExpenseTheme.typography.detailsAmount,
            color = ProExpenseTheme.colors.onSurface,
            modifier = Modifier.align(Alignment.CenterVertically),
        )
        Text(
            text = count,
            style = ProExpenseTheme.typography.captionMedium,
            color = ProExpenseTheme.colors.onSurfaceMuted,
            modifier = Modifier.align(Alignment.CenterVertically),
        )
    }
}

@Preview(name = "Entries behind a figure", widthDp = 360, heightDp = 800)
@Composable
private fun ReportEntriesPreview() = EntriesPreview(ReportFigure.Category("food"))

@Preview(name = "All categories", widthDp = 360, heightDp = 640)
@Composable
private fun ReportCategoriesPreview() = EntriesPreview(ReportFigure.Categories)

@Preview(name = "Nothing here any more", widthDp = 360, heightDp = 480)
@Composable
private fun ReportEntriesEmptyPreview() = EntriesPreview(ReportFigure.Category("gone"))

@Composable
private fun EntriesPreview(figure: ReportFigure) {
    val report = ReportSample.page(ReportSample.May).report
    ProExpenseTheme { ReportEntriesScreen(figure, report, rememberReportWords(ReportSample.Today), {}) }
}
