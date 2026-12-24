package com.arduia.expense.feature.reports.ui.download

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.reports.DownloadTarget
import com.arduia.expense.feature.reports.DownloadUiState
import com.arduia.expense.feature.reports.R
import com.arduia.expense.feature.reports.ReportFormat
import com.arduia.expense.feature.reports.ReportOptions
import com.arduia.expense.feature.reports.ReportPartGroup
import com.arduia.expense.feature.reports.ui.isLargeText
import com.arduia.expense.feature.reports.ui.preview.ReportSample
import com.arduia.expense.feature.reports.ui.rememberReportWords
import com.arduia.expense.feature.reports.words.ReportCategoryLook
import com.arduia.expense.feature.reports.words.fileName
import com.arduia.expense.feature.reports.words.label
import com.arduia.expense.feature.reports.words.wordsIn
import com.arduia.expense.ui.design.AppLanguage
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProLoadingOverlay
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.ProToastAction
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.design.ProToastKind
import com.arduia.expense.ui.design.rememberLast
import com.arduia.expense.ui.theme.ProExpenseTheme

/** Settings of the app around the builder. */
data class DownloadSetup(
    val appLanguage: AppLanguage = AppLanguage.DEFAULT,
    /** ISO: 1 Monday … 7 Sunday. */
    val firstDayOfWeek: Int = 7,
    val categories: ReportCategoryLook = ReportCategoryLook(),
) {
    fun languageOf(options: ReportOptions): AppLanguage = options.language?.let(AppLanguage::fromTag) ?: appLanguage
}

/** The report builder (REQ-REP-2 R15–R22, R25) over the page: sheet, its dialogs, then the overlay. */
@Composable
fun DownloadHost(
    state: DownloadUiState?,
    setup: DownloadSetup,
    onEvent: (DownloadEvent) -> Unit,
    modifier: Modifier = Modifier,
    firstFolds: () -> DownloadFolds = ::DownloadFolds,
) {
    val shown = rememberLast(state) ?: return
    val isOpen = state != null
    val folds = remember(isOpen) { firstFolds() }
    val report = shown.content.report
    val words = rememberReportWords(report.today, report.homeCurrency, setup.categories)
    val cards = CardScope(shown, setup, words, folds, onEvent)
    val name = cards.fileName(LocalContext.current)
    val defaults = @Composable { ApplyDefaults { onEvent(DownloadEvent.ApplyDefaults) } }
    Box(modifier.fillMaxSize()) {
        ProBottomSheetHost(
            visible = isOpen,
            title = stringResource(R.string.reports_download_title),
            onClose = { onEvent(DownloadEvent.Close) },
            fullHeight = true,
            contentPadding = 0.dp,
            headerAction = if (isLargeText()) null else defaults,
            containerColor = ProExpenseTheme.colors.paper,
            bottomPadding = 0.dp,
        ) { Builder(cards) }
        NameDialog(
            visible = isOpen && folds.dialog == DownloadDialog.Name,
            name = name,
            ending = shown.form.options.format.ending,
            onUse = {
                folds.dialog = null
                if (it != name) onEvent(DownloadEvent.Name(it))
            },
            onDismiss = { folds.dialog = null },
        )
        PasswordDialog(
            visible = isOpen && folds.dialog == DownloadDialog.Password,
            password = shown.form.password,
            onSet = {
                folds.dialog = null
                onEvent(DownloadEvent.Password(it))
            },
            onDismiss = { folds.dialog = null },
        )
        ProLoadingOverlay(
            visible = isOpen && shown.making != null,
            title = stringResource(R.string.reports_making),
            detail = "$name · ${stringResource(shown.form.options.format.label)}",
            cancelLabel = stringResource(R.string.reports_cancel),
            onCancel = { onEvent(DownloadEvent.StopMaking) },
        )
    }
}

@Composable
private fun ApplyDefaults(onClick: () -> Unit) {
    ProTextAction(
        text = stringResource(R.string.reports_apply_defaults),
        onClick = onClick,
        style = ProExpenseTheme.typography.rowLabel,
        color = ProExpenseTheme.colors.primaryText,
    )
}

/** The user's own name for the file, else the suggested one in the file's language. */
internal fun CardScope.fileName(context: Context): String =
    state.form.name ?: context
        .wordsIn(setup.languageOf(options), content.report.today, content.report.homeCurrency, setup.categories)
        .fileName(state.form.period)

@Composable
private fun Builder(cards: CardScope) {
    val dimens = ProExpenseTheme.dimensions
    val scroll = rememberScrollState()
    Column(Modifier.fillMaxSize()) {
        // The footer below already keeps the room of the navigation bar.
        Box(Modifier.weight(1f).consumeWindowInsets(WindowInsets.navigationBars)) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(scroll)
                        .padding(horizontal = dimens.space14)
                        .padding(bottom = dimens.space16),
                verticalArrangement = Arrangement.spacedBy(dimens.space8),
            ) {
                with(cards) {
                    // Beside the title there is no room for it in large text.
                    if (isLargeText()) ApplyDefaults { onEvent(DownloadEvent.ApplyDefaults) }
                    FileCard()
                    DatesCard()
                    CurrenciesCard()
                    IncludeCard()
                    EntriesCard()
                    PrivacyCard()
                }
            }
            FailureToast(cards.state.failed, cards.onEvent)
        }
        DownloadFooter(cards.state, cards.words, cards.onEvent)
    }
}

@Composable
private fun FailureToast(
    failed: DownloadTarget?,
    onEvent: (DownloadEvent) -> Unit,
) {
    val text = stringResource(R.string.reports_not_made)
    val again = stringResource(R.string.reports_try_again)
    val toast = remember(failed) { notMade(failed, text, again, onEvent) }
    ProToastHost(toast, onDismiss = { onEvent(DownloadEvent.FailureSeen) })
}

private fun notMade(
    failed: DownloadTarget?,
    text: String,
    again: String,
    onEvent: (DownloadEvent) -> Unit,
): ProToastData? =
    failed?.let { target ->
        ProToastData(
            kind = ProToastKind.Problem,
            text = text,
            action = ProToastAction(again) { onEvent(DownloadEvent.Make(target)) },
        )
    }

@Preview(name = "Builder — opens on File", widthDp = 360, heightDp = 860)
@Composable
private fun BuilderPreview() = HostPreview(ReportSample.download())

@Preview(name = "Builder — dates and currencies", widthDp = 360, heightDp = 860)
@Composable
private fun BuilderDatesPreview() =
    HostPreview(ReportSample.download()) { DownloadFolds(cards = setOf(DownloadCard.Dates, DownloadCard.Currencies)) }

@Preview(name = "Builder — groups", widthDp = 360, heightDp = 860)
@Composable
private fun BuilderGroupsPreview() {
    HostPreview(ReportSample.download()) { DownloadFolds(groups = ReportPartGroup.entries.toSet()) }
}

@Preview(name = "Builder — CSV", widthDp = 360, heightDp = 860)
@Composable
private fun BuilderCsvPreview() = HostPreview(ReportSample.download(ReportOptions(format = ReportFormat.Csv)))

@Preview(name = "Builder — nothing ticked", widthDp = 360, heightDp = 860)
@Composable
private fun BuilderNothingPreview() = HostPreview(ReportSample.download(ReportOptions(parts = emptySet())))

@Preview(name = "Builder — making the file", widthDp = 360, heightDp = 860)
@Composable
private fun BuilderMakingPreview() = HostPreview(ReportSample.download().copy(making = DownloadTarget.Save))

@Preview(name = "Builder — could not be made", widthDp = 360, heightDp = 860)
@Composable
private fun BuilderFailedPreview() = HostPreview(ReportSample.download().copy(failed = DownloadTarget.Save))

@Composable
private fun HostPreview(
    state: DownloadUiState,
    folds: () -> DownloadFolds = ::DownloadFolds,
) {
    ProExpenseTheme { DownloadHost(state, DownloadSetup(), {}, firstFolds = folds) }
}
