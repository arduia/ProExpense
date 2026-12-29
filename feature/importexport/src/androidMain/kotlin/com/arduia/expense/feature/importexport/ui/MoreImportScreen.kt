package com.arduia.expense.feature.importexport.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.arduia.expense.data.BackupContents
import com.arduia.expense.feature.importexport.ImportUiState
import com.arduia.expense.feature.importexport.R
import com.arduia.expense.feature.importexport.ui.components.AmountFigure
import com.arduia.expense.feature.importexport.ui.components.DataPage
import com.arduia.expense.feature.importexport.ui.components.InfoRow
import com.arduia.expense.feature.importexport.ui.components.PageButton
import com.arduia.expense.feature.importexport.ui.components.PageLabel
import com.arduia.expense.feature.importexport.ui.components.RowsCard
import com.arduia.expense.feature.importexport.ui.preview.previewMoreImportDone
import com.arduia.expense.feature.importexport.ui.preview.previewMoreImportEmpty
import com.arduia.expense.feature.importexport.ui.preview.previewMoreImportError
import com.arduia.expense.feature.importexport.ui.preview.previewMoreImportFull
import com.arduia.expense.feature.importexport.ui.preview.previewMoreImportLocked
import com.arduia.expense.feature.importexport.ui.preview.previewMoreImportPicked
import com.arduia.expense.feature.importexport.ui.preview.previewMoreImportReading
import com.arduia.expense.ui.design.PasswordField
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProGlyphTile
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProLoadingMessage
import com.arduia.expense.ui.design.ProSwitchItem
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

class ImportActions(
    val onBack: () -> Unit = {},
    val onChooseFile: () -> Unit = {},
    val onPassword: (String) -> Unit = {},
    val onUnlock: () -> Unit = {},
    val onWithSettings: (Boolean) -> Unit = {},
    val onImport: () -> Unit = {},
)

/** Stateless "More → Data Import": the chosen file, what is in it, and one button to bring it back. */
@Composable
fun MoreImportScreen(
    state: ImportUiState,
    actions: ImportActions,
    modifier: Modifier = Modifier,
) {
    DataPage(
        modifier = modifier,
        header = {
            ProFlatHeader(
                title = stringResource(R.string.more_import_title),
                eyebrow = stringResource(R.string.more_import_eyebrow),
                onBack = actions.onBack,
                backContentDescription = stringResource(R.string.more_back),
                backEnabled = !state.isImporting,
            )
        },
        footer =
            state.contents?.takeIf { state.canImport }?.let { contents ->
                {
                    PageButton(
                        text = importLabel(contents),
                        onClick = actions.onImport,
                        enabled = !state.isImporting,
                        modifier = Modifier.testTag("import-start"),
                    )
                }
            },
    ) {
        if (state.fileName == null) Intro() else FileCard(state.fileName, statusOf(state))
        if (state.needsPassword) Unlock(state, actions)
        if (state.isReading && !state.needsPassword) {
            ProLoadingMessage(
                title = stringResource(R.string.more_import_reading_title),
                detail = stringResource(R.string.more_import_reading_line),
                modifier = Modifier.fillMaxWidth().padding(top = ProExpenseTheme.dimensions.space44),
            )
        } else {
            state.contents?.let { Contents(it, state, actions) }
            PageButton(
                text = stringResource(R.string.more_import_choose_file),
                onClick = actions.onChooseFile,
                variant = ProButtonVariant.Secondary,
                size = ProButtonSize.Md,
                enabled = !state.isImporting,
            )
        }
    }
}

@Composable
private fun importLabel(contents: BackupContents): String =
    if (contents.entries == 0) {
        stringResource(R.string.more_import_action_settings)
    } else {
        stringResource(R.string.more_import_action, contents.entries)
    }

@Composable
private fun statusOf(state: ImportUiState): String {
    val summary = state.summary
    val contents = state.contents
    return when {
        state.isReading -> stringResource(R.string.more_import_reading_file)
        state.isUnreadable -> stringResource(R.string.more_import_read_error)
        summary != null -> stringResource(R.string.more_import_result, summary.importedCount, summary.skippedCount)
        state.isPasswordWrong -> stringResource(R.string.more_import_password_wrong)
        state.needsPassword -> stringResource(R.string.more_import_password_needed)
        state.isUnlocked -> stringResource(R.string.more_import_unlocked)
        else -> stringResource(R.string.more_import_preview_count, contents?.entries ?: 0)
    }
}

@Composable
private fun FileCard(
    fileName: String,
    status: String,
) {
    ProCard(modifier = Modifier.fillMaxWidth(), padding = 0.dp) {
        InfoRow(
            title = fileName,
            line = status,
            titleStyle = ProExpenseTheme.typography.monoFigure,
            leading = { ProGlyphTile(ProIconGlyph.Note) },
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
private fun Intro() {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Column(
        modifier = Modifier.padding(bottom = dimens.space4),
        verticalArrangement = Arrangement.spacedBy(dimens.space8),
    ) {
        Box(
            modifier =
                Modifier
                    .padding(bottom = dimens.space8)
                    .size(dimens.space44 + dimens.space12)
                    .clip(ProExpenseTheme.shapes.card)
                    .background(colors.primaryTint),
            contentAlignment = Alignment.Center,
        ) {
            ProIcon(
                glyph = ProIconGlyph.Note,
                contentDescription = null,
                tint = colors.primary,
                size = dimens.iconNav,
            )
        }
        Text(
            text = stringResource(R.string.more_import_heading),
            style = typography.profileScreenTitle,
            color = colors.onSurface,
        )
        Text(
            text = stringResource(R.string.more_import_subtitle),
            style = typography.body,
            color = colors.onSurfaceMuted,
        )
    }
}

@Composable
private fun Unlock(
    state: ImportUiState,
    actions: ImportActions,
) {
    PasswordField(
        value = state.password,
        onValueChange = actions.onPassword,
        placeholder = stringResource(R.string.more_import_password_placeholder),
        isError = state.isPasswordWrong,
        modifier = Modifier.testTag("import-password"),
    )
    PageButton(
        text = stringResource(R.string.more_import_unlock),
        onClick = actions.onUnlock,
        enabled = state.password.isNotBlank() && !state.isReading,
        size = ProButtonSize.Md,
    )
}

@Composable
private fun Contents(
    contents: BackupContents,
    state: ImportUiState,
    actions: ImportActions,
) {
    val kinds =
        listOf(
            R.string.data_kind_expenses to contents.expenses,
            R.string.data_kind_repeating_bills to contents.repeatingBills,
            R.string.data_kind_plans to contents.plans,
            R.string.data_kind_loans to contents.loans,
            R.string.more_import_kind_shared_costs to contents.sharedCosts,
            R.string.more_import_kind_friends to contents.friends,
            R.string.more_import_kind_categories to contents.categories,
        ).filter { (_, amount) -> amount > 0 }
    if (kinds.isNotEmpty()) {
        PageLabel(stringResource(R.string.more_import_contents))
        RowsCard(
            kinds.map { (name, amount) ->
                { InfoRow(stringResource(name), isCompact = true, trailing = { AmountFigure(amount) }) }
            },
        )
    }
    if (contents.hasSettings) {
        ProCard(modifier = Modifier.fillMaxWidth(), padding = 0.dp) {
            ProSwitchItem(
                title = stringResource(R.string.more_import_settings_title),
                subtitle =
                    stringResource(
                        if (state.withSettings) R.string.more_import_settings_on else R.string.more_import_settings_off,
                    ),
                checked = state.withSettings,
                onChange = actions.onWithSettings,
                enabled = state.canImport && !state.isImporting,
                modifier = Modifier.testTag("import-settings"),
            )
        }
    }
}

private class ImportPreviewStates : PreviewParameterProvider<ImportUiState> {
    override val values =
        sequenceOf(
            previewMoreImportEmpty,
            previewMoreImportReading,
            previewMoreImportPicked,
            previewMoreImportFull,
            previewMoreImportFull.copy(withSettings = false),
            previewMoreImportDone,
            previewMoreImportError,
            previewMoreImportLocked,
            previewMoreImportLocked.copy(password = "secret", isPasswordWrong = true),
        )
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun MoreImportPreview(
    @PreviewParameter(ImportPreviewStates::class) state: ImportUiState,
) {
    ProExpenseTheme { MoreImportScreen(state, ImportActions()) }
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun MoreImportDarkPreview() {
    ProExpenseTheme(darkTheme = true) { MoreImportScreen(previewMoreImportFull, ImportActions()) }
}
