package com.arduia.expense.feature.reports.ui.download

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.arduia.expense.feature.reports.DownloadUiState
import com.arduia.expense.feature.reports.ReportOptions
import com.arduia.expense.feature.reports.ReportPartGroup
import com.arduia.expense.feature.reports.ui.preview.ReportSample
import com.arduia.expense.feature.reports.ui.rememberReportWords
import com.arduia.expense.feature.reports.words.ReportWords
import com.arduia.expense.ui.theme.ProExpenseTheme

/** What the cards share: the settled state, the words of the app and what a tap means. */
internal class CardScope(
    val state: DownloadUiState,
    val setup: DownloadSetup,
    val words: ReportWords,
    val folds: DownloadFolds,
    val onEvent: (DownloadEvent) -> Unit,
) {
    val options get() = state.form.options
    val content get() = state.content

    fun change(options: ReportOptions) = onEvent(DownloadEvent.Options(options))
}

@Composable
internal fun CardPreview(content: @Composable CardScope.() -> Unit) {
    val state = ReportSample.download()
    val report = state.content.report
    ProExpenseTheme {
        CardScope(
            state = state,
            setup = DownloadSetup(),
            words = rememberReportWords(report.today, report.homeCurrency),
            folds = remember { DownloadFolds(DownloadCard.entries.toSet(), ReportPartGroup.entries.toSet()) },
            onEvent = {},
        ).content()
    }
}
