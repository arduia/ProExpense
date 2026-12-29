package com.arduia.expense.feature.importexport.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.feature.importexport.BackupState
import com.arduia.expense.feature.importexport.DriveCopyState
import com.arduia.expense.feature.importexport.DriveCopyStep
import com.arduia.expense.feature.importexport.R
import com.arduia.expense.feature.importexport.isDriveOutOfReach
import com.arduia.expense.feature.importexport.ui.components.AmountFigure
import com.arduia.expense.feature.importexport.ui.components.DataPage
import com.arduia.expense.feature.importexport.ui.components.FilePlaceCard
import com.arduia.expense.feature.importexport.ui.components.InfoRow
import com.arduia.expense.feature.importexport.ui.components.PageButton
import com.arduia.expense.feature.importexport.ui.components.PageLabel
import com.arduia.expense.feature.importexport.ui.components.RowsCard
import com.arduia.expense.feature.importexport.ui.preview.previewBackup
import com.arduia.expense.feature.importexport.ui.preview.previewDrive
import com.arduia.expense.feature.importexport.ui.preview.previewFile
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProMessageState
import com.arduia.expense.ui.design.ProNoteBox
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

class DriveCopyActions(
    val onBack: () -> Unit = {},
    val onClose: () -> Unit = {},
    val onSaveFile: () -> Unit = {},
    val onAsk: () -> Unit = {},
    val onCheckAgain: () -> Unit = {},
    val onDelete: () -> Unit = {},
)

/** "Cloud sync → Delete the Drive copy": its own screen, so that nobody deletes both by one tap (REQ-MORE-5 R15). */
@Composable
fun DriveCopyScreen(
    state: DriveCopyState,
    backup: BackupState,
    actions: DriveCopyActions,
    modifier: Modifier = Modifier,
) {
    val isAsking = state.step == DriveCopyStep.CONFIRM
    Box(modifier.fillMaxSize()) {
        DataPage(
            header = {
                ProFlatHeader(
                    title = stringResource(R.string.drive_copy_title),
                    eyebrow = stringResource(R.string.drive_copy_eyebrow),
                    onBack = actions.onBack,
                    backEnabled = state.step != DriveCopyStep.WORKING,
                )
            },
            footer = footerOf(state, backup, actions),
        ) {
            when (state.step) {
                DriveCopyStep.WORKING ->
                    WorkingMessage(R.string.drive_copy_working, R.string.drive_copy_working_line)
                DriveCopyStep.DONE ->
                    ProMessageState(
                        glyph = ProIconGlyph.Check,
                        title = stringResource(R.string.drive_copy_done),
                        body = stringResource(R.string.drive_copy_done_line),
                    )
                DriveCopyStep.NOT_FINISHED ->
                    ProMessageState(
                        glyph = ProIconGlyph.Warning,
                        title = stringResource(R.string.drive_copy_not_finished),
                        body = stringResource(R.string.drive_copy_not_finished_line),
                    )
                else -> BeforeDeleting(state, backup, actions)
            }
        }
        ProAlertDialog(
            visible = isAsking,
            icon = ProIconGlyph.Trash,
            iconTint = ProExpenseTheme.colors.danger,
            iconBackground = ProExpenseTheme.colors.dangerTint,
            title = stringResource(R.string.drive_copy_ask),
            body = AnnotatedString(stringResource(R.string.drive_copy_ask_line)),
            confirmLabel = stringResource(R.string.drive_copy_delete),
            onConfirm = actions.onDelete,
            dismissLabel = stringResource(R.string.drive_copy_keep),
            onDismiss = actions.onBack,
            confirmVariant = ProButtonVariant.Danger,
            dismissOnBack = true,
            areButtonsStacked = true,
        )
    }
}

private fun DriveCopyState.isStopped(backup: BackupState) = wasOffline || wasRefused || backup.isDriveOutOfReach()

@Composable
private fun footerOf(
    state: DriveCopyState,
    backup: BackupState,
    actions: DriveCopyActions,
): (@Composable ColumnScope.() -> Unit)? =
    when (state.step) {
        DriveCopyStep.WORKING -> null
        DriveCopyStep.DONE -> {
            { PageButton(stringResource(R.string.clear_done_action), onClick = actions.onClose) }
        }
        DriveCopyStep.NOT_FINISHED -> {
            {
                PageButton(stringResource(R.string.save_try_again), onClick = actions.onDelete)
                PageButton(
                    text = stringResource(R.string.drive_copy_later),
                    onClick = actions.onClose,
                    variant = ProButtonVariant.Secondary,
                )
            }
        }
        else -> {
            {
                if (state.isStopped(backup)) {
                    PageButton(stringResource(R.string.save_try_again), onClick = actions.onCheckAgain)
                } else {
                    PageButton(
                        text = stringResource(R.string.drive_copy_delete),
                        onClick = actions.onAsk,
                        variant = ProButtonVariant.Danger,
                        enabled = backup.isInFile && backup.saving == null,
                        modifier = Modifier.testTag("drive-copy-delete"),
                    )
                }
                PageButton(
                    text = stringResource(R.string.drive_copy_keep),
                    onClick = actions.onClose,
                    variant = ProButtonVariant.Secondary,
                )
            }
        }
    }

@Composable
private fun ColumnScope.BeforeDeleting(
    state: DriveCopyState,
    backup: BackupState,
    actions: DriveCopyActions,
) {
    val isStopped = state.isStopped(backup)
    val note =
        when {
            backup.need == CloudNeed.ONLINE_MODE -> R.string.drive_copy_paused
            state.wasRefused -> R.string.drive_copy_refused
            isStopped -> R.string.drive_copy_offline
            backup.isInFile -> R.string.drive_copy_for_good
            else -> R.string.drive_copy_file_first
        }
    ProNoteBox(stringResource(note), isCalm = note == R.string.drive_copy_file_first)
    FilePlaceCard(backup, onSave = actions.onSaveFile, isMain = true, enabled = !isStopped)
    PageLabel(stringResource(R.string.drive_copy_what))
    RowsCard(
        listOf(
            {
                InfoRow(
                    title = stringResource(R.string.drive_copy_entries),
                    line = stringResource(R.string.drive_copy_entries_line),
                )
            },
            { PhonesRow(state.otherPhones) },
            {
                InfoRow(
                    title = stringResource(R.string.drive_copy_profile),
                    line = stringResource(R.string.drive_copy_profile_line),
                )
            },
        ),
    )
}

@Composable
private fun PhonesRow(otherPhones: List<String>) {
    val names = listOf(stringResource(R.string.drive_copy_this_phone)) + otherPhones
    InfoRow(
        title = stringResource(R.string.drive_copy_phones),
        line =
            if (otherPhones.isEmpty()) {
                stringResource(R.string.drive_copy_phone_only)
            } else {
                stringResource(
                    R.string.drive_copy_phones_line,
                    names.joinToString(stringResource(R.string.amount_join)),
                )
            },
        trailing = { AmountFigure(names.size) },
    )
}

private class DriveCopyPreviewStates : PreviewParameterProvider<Pair<DriveCopyState, BackupState>> {
    private val locked = DriveCopyState(isOpen = true, otherPhones = listOf("Pixel 7"))
    private val saved = previewBackup.copy(file = previewFile.copy(hasPassword = false))
    override val values =
        sequenceOf(
            locked to previewBackup,
            locked to previewBackup.copy(cloud = previewDrive.copy(need = CloudNeed.CONNECTION)),
            locked to saved,
            locked.copy(step = DriveCopyStep.CONFIRM) to saved,
            locked.copy(step = DriveCopyStep.WORKING) to saved,
            locked.copy(step = DriveCopyStep.DONE) to saved,
            locked.copy(step = DriveCopyStep.NOT_FINISHED) to saved,
        )
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun DriveCopyPreview(
    @PreviewParameter(DriveCopyPreviewStates::class) preview: Pair<DriveCopyState, BackupState>,
) {
    ProExpenseTheme { DriveCopyScreen(preview.first, preview.second, DriveCopyActions()) }
}
