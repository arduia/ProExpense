package com.arduia.expense.feature.reports.ui.download

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.feature.reports.DownloadTarget
import com.arduia.expense.feature.reports.DownloadUiState
import com.arduia.expense.feature.reports.R
import com.arduia.expense.feature.reports.ReportOptions
import com.arduia.expense.feature.reports.ui.isLargeText
import com.arduia.expense.feature.reports.ui.preview.ReportSample
import com.arduia.expense.feature.reports.ui.rememberReportWords
import com.arduia.expense.feature.reports.words.ReportWords
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.theme.ProExpenseTheme

@Composable
internal fun DownloadFooter(
    state: DownloadUiState,
    words: ReportWords,
    onEvent: (DownloadEvent) -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Column(Modifier.fillMaxWidth().background(colors.surface)) {
        RowLine()
        Column(
            modifier =
                Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = dimens.space16)
                    .padding(top = dimens.space10, bottom = dimens.space14),
            verticalArrangement = Arrangement.spacedBy(dimens.space8),
        ) {
            Text(
                text = if (state.canMake) words.footer(state) else stringResource(R.string.reports_tick_one),
                style = ProExpenseTheme.typography.captionMedium,
                color = if (state.canMake) colors.onSurfaceMuted else colors.warning,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
            )
            FooterButtons(state.canMake) { onEvent(DownloadEvent.Make(it)) }
        }
    }
}

private fun ReportWords.footer(state: DownloadUiState): String {
    val protection = if (state.form.password == null) R.string.reports_not_protected else R.string.reports_protected
    return listOf(
        count(R.plurals.reports_part_count, state.parts.size),
        count(R.plurals.reports_entry_count, state.content.entryCount(state.form.options)),
        text(protection),
    ).joinToString(" · ")
}

@Composable
private fun FooterButtons(
    enabled: Boolean,
    onMake: (DownloadTarget) -> Unit,
) {
    val gap = Arrangement.spacedBy(ProExpenseTheme.dimensions.space8)
    val send: @Composable (Modifier) -> Unit = { modifier ->
        ProButton(
            text = stringResource(R.string.reports_send),
            onClick = { onMake(DownloadTarget.Send) },
            modifier = modifier,
            variant = ProButtonVariant.Secondary,
            size = ProButtonSize.Lg,
            enabled = enabled,
            fillMaxWidth = true,
        )
    }
    val save: @Composable (Modifier) -> Unit = { modifier ->
        ProButton(
            text = stringResource(R.string.reports_save),
            onClick = { onMake(DownloadTarget.Save) },
            modifier = modifier,
            size = ProButtonSize.Lg,
            enabled = enabled,
            fillMaxWidth = true,
        )
    }
    if (isLargeText()) {
        Column(verticalArrangement = gap) {
            send(Modifier)
            save(Modifier)
        }
    } else {
        Row(horizontalArrangement = gap) {
            send(Modifier.weight(1f))
            save(Modifier.weight(2f))
        }
    }
}

@Preview(name = "Builder footer — ready, nothing ticked", widthDp = 360)
@Composable
private fun DownloadFooterPreview() {
    ProExpenseTheme {
        Column {
            val words = rememberReportWords(ReportSample.Today)
            DownloadFooter(ReportSample.download(), words) {}
            DownloadFooter(ReportSample.download(ReportOptions(parts = emptySet())), words) {}
        }
    }
}
