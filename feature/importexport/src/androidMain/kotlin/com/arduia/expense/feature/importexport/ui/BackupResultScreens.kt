package com.arduia.expense.feature.importexport.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.arduia.expense.data.RestoreSummary
import com.arduia.expense.feature.importexport.BackupPlace
import com.arduia.expense.feature.importexport.R
import com.arduia.expense.feature.importexport.RestoreState
import com.arduia.expense.feature.importexport.RestoreStep
import com.arduia.expense.feature.importexport.SavedBackup
import com.arduia.expense.feature.importexport.ui.components.AddedAmounts
import com.arduia.expense.feature.importexport.ui.components.AmountFigure
import com.arduia.expense.feature.importexport.ui.components.DataPage
import com.arduia.expense.feature.importexport.ui.components.InfoRow
import com.arduia.expense.feature.importexport.ui.components.PageButton
import com.arduia.expense.feature.importexport.ui.components.RowFigure
import com.arduia.expense.feature.importexport.ui.components.RowsCard
import com.arduia.expense.feature.importexport.ui.components.SavedRow
import com.arduia.expense.feature.importexport.ui.preview.previewReview
import com.arduia.expense.feature.importexport.ui.preview.previewSavedInDrive
import com.arduia.expense.feature.importexport.ui.preview.previewSummary
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProGlyphTile
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProMark
import com.arduia.expense.ui.design.ProMarkTile
import com.arduia.expense.ui.design.ProMessageState
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** It was read back from its place; what it is, and what opens it (REQ-IE-2 R9, R10). */
@Composable
fun BackupSavedScreen(
    saved: SavedBackup,
    onDone: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isInDrive = saved.place == BackupPlace.CLOUD
    val file: @Composable () -> Unit = {
        SavedRow(
            title = saved.file.name,
            line =
                stringResource(
                    if (saved.file.hasPassword) R.string.backup_with_password else R.string.backup_only_app,
                ),
            isSaved = !isInDrive,
            leading = { ProGlyphTile(ProIconGlyph.Note) },
            titleStyle = ProExpenseTheme.typography.monoFigure,
        )
    }
    val drive: @Composable () -> Unit = {
        SavedRow(
            title = stringResource(R.string.clear_drive),
            line = saved.email,
            isSaved = true,
            leading = { ProMarkTile(ProMark.GoogleDrive) },
        )
    }
    DataPage(
        modifier = modifier,
        header = { ResultHeader(R.string.backup_saved, onDone) },
        footer = { PageButton(stringResource(R.string.clear_done_action), onClick = onDone) },
    ) {
        ProMessageState(
            glyph = ProIconGlyph.Check,
            title = stringResource(R.string.backup_saved_title),
            body = amountOf(R.plurals.backup_saved_line, saved.records),
        )
        MessageGap()
        RowsCard(if (isInDrive) listOf(drive, file) else listOf(file))
        if (!isInDrive) {
            PageButton(
                text = stringResource(R.string.backup_share),
                onClick = onShare,
                variant = ProButtonVariant.Secondary,
                size = ProButtonSize.Md,
            )
        }
    }
}

/** How a restore ended (REQ-IE-2 R15, R17). */
@Composable
fun RestoreResultScreen(
    state: RestoreState,
    actions: RestoreActions,
    modifier: Modifier = Modifier,
) {
    val summary = state.summary
    if (state.step == RestoreStep.RESTORED && summary != null) {
        Restored(summary, actions.onDone, modifier)
    } else {
        NotRestored(isStopped = state.step == RestoreStep.STOPPED, actions, modifier)
    }
}

@Composable
private fun ResultHeader(
    title: Int,
    onBack: () -> Unit,
) {
    ProFlatHeader(
        title = stringResource(title),
        eyebrow = stringResource(R.string.backup_title),
        onBack = onBack,
    )
}

/** Between a message and the cards below it. */
@Composable
internal fun MessageGap() = Spacer(Modifier.height(ProExpenseTheme.dimensions.space4))

@Composable
private fun Restored(
    summary: RestoreSummary,
    onDone: () -> Unit,
    modifier: Modifier,
) {
    val amount = summary.added.entries
    DataPage(
        modifier = modifier,
        header = { ResultHeader(R.string.restored, onDone) },
        footer = { PageButton(stringResource(R.string.clear_done_action), onClick = onDone) },
    ) {
        ProMessageState(
            glyph = ProIconGlyph.Check,
            title =
                if (amount > 0) {
                    amountOf(R.plurals.restored_title, amount)
                } else {
                    stringResource(R.string.restored_title_settings)
                },
            body = stringResource(if (amount > 0) R.string.restored_line else R.string.restored_line_settings),
        )
        MessageGap()
        if (amount > 0) AddedAmounts(summary.added)
        RowsCard(
            listOf(
                {
                    InfoRow(
                        title = stringResource(R.string.restored_here),
                        isCompact = true,
                        trailing = { AmountFigure(summary.alreadyHere.entries) },
                    )
                },
                {
                    val settings = if (summary.withSettings) R.string.restored else R.string.restored_settings_kept
                    InfoRow(
                        title = stringResource(R.string.backup_settings),
                        isCompact = true,
                        trailing = { RowFigure(stringResource(settings)) },
                    )
                },
            ),
        )
    }
}

@Composable
private fun NotRestored(
    isStopped: Boolean,
    actions: RestoreActions,
    modifier: Modifier,
) {
    DataPage(
        modifier = modifier,
        header = { ResultHeader(R.string.not_restored, actions.onBack) },
        footer = {
            if (isStopped) {
                PageButton(stringResource(R.string.not_restored_back), onClick = actions.onBack)
            } else {
                PageButton(stringResource(R.string.save_try_again), onClick = actions.onRestore)
                PageButton(
                    text = stringResource(R.string.restore_choose_another),
                    onClick = actions.onChooseAnother,
                    variant = ProButtonVariant.Secondary,
                    size = ProButtonSize.Md,
                )
            }
        },
    ) {
        ProMessageState(
            glyph = ProIconGlyph.Warning,
            title = stringResource(R.string.not_restored_title),
            body = stringResource(if (isStopped) R.string.not_restored_stopped else R.string.not_restored_failed),
        )
    }
}

private class RestoreResultPreviews : PreviewParameterProvider<RestoreState> {
    override val values =
        sequenceOf(
            previewReview.copy(step = RestoreStep.RESTORED, summary = previewSummary),
            previewReview.copy(step = RestoreStep.RESTORED, summary = previewSummary.copy(withSettings = true)),
            previewReview.copy(step = RestoreStep.FAILED),
            previewReview.copy(step = RestoreStep.STOPPED),
        )
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun RestoreResultPreview(
    @PreviewParameter(RestoreResultPreviews::class) state: RestoreState,
) {
    ProExpenseTheme { RestoreResultScreen(state, RestoreActions()) }
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun BackupSavedInDrivePreview() {
    ProExpenseTheme { BackupSavedScreen(previewSavedInDrive, onDone = {}, onShare = {}) }
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun BackupSavedAsFilePreview() {
    ProExpenseTheme {
        BackupSavedScreen(previewSavedInDrive.copy(place = BackupPlace.FILE), onDone = {}, onShare = {})
    }
}
