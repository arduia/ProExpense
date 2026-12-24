package com.arduia.expense.feature.reports.ui.download

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.feature.reports.R
import com.arduia.expense.feature.reports.ReportFormat
import com.arduia.expense.feature.reports.ReportPaper
import com.arduia.expense.feature.reports.ui.isLargeText
import com.arduia.expense.feature.reports.ui.label
import com.arduia.expense.feature.reports.words.label
import com.arduia.expense.ui.design.AppLanguage
import com.arduia.expense.ui.design.ProFoldCard
import com.arduia.expense.ui.design.SegmentedToggle
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.coroutines.flow.map

@Composable
internal fun CardScope.FileCard() {
    ProFoldCard(stringResource(R.string.reports_file), summary = "", open = true, onToggle = null) {
        Column {
            FormatToggle()
            RowLine()
            ValueRow(stringResource(R.string.reports_file_name), fileName(LocalContext.current)) {
                folds.dialog = DownloadDialog.Name
            }
            RowLine()
            PaperRow()
            RowLine()
            LanguageRow()
            RowLine()
            val hasPassword = state.form.password != null
            val password = if (hasPassword) R.string.reports_password_set else R.string.reports_password_none
            ValueRow(stringResource(R.string.reports_password), stringResource(password)) {
                folds.dialog = DownloadDialog.Password
            }
        }
    }
}

/** Four side by side, or two and two when the words are large. */
@Composable
private fun CardScope.FormatToggle() {
    val dimens = ProExpenseTheme.dimensions
    val perRow = if (isLargeText()) 2 else ReportFormat.entries.size
    Column(Modifier.padding(bottom = dimens.space8), verticalArrangement = Arrangement.spacedBy(dimens.space8)) {
        ReportFormat.entries.chunked(perRow).forEach { formats ->
            SegmentedToggle(
                options = formats.map { stringResource(it.label) },
                selectedIndex = formats.indexOf(options.format),
                onSelected = { change(options.copy(format = formats[it])) },
                usePrimarySelection = true,
            )
        }
    }
}

@Composable
private fun CardScope.PaperRow() {
    if (options.format != ReportFormat.Pdf) {
        ValueRow(stringResource(R.string.reports_paper), stringResource(R.string.reports_paper_pdf_only), null)
        return
    }
    ChoiceRow(
        DownloadRow.Paper,
        stringResource(R.string.reports_paper),
        ReportPaper.entries.map { stringResource(it.label) },
        options.paper.ordinal,
    ) { change(options.copy(paper = ReportPaper.entries[it])) }
}

@Composable
private fun CardScope.LanguageRow() {
    ChoiceRow(
        DownloadRow.Language,
        stringResource(R.string.reports_language),
        AppLanguage.entries.map { it.displayName },
        setup.languageOf(options).ordinal,
    ) { index ->
        // The app's own language is kept as "follows the app".
        change(options.copy(language = AppLanguage.entries[index].takeIf { it != setup.appLanguage }?.tag))
    }
}

@Preview(name = "Builder card — file", widthDp = 332)
@Composable
private fun FileCardPreview() = CardPreview { FileCard() }
