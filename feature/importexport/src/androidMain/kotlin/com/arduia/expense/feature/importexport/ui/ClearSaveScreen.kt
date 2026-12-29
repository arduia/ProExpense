package com.arduia.expense.feature.importexport.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.CloudPlace
import com.arduia.expense.data.CloudSave
import com.arduia.expense.feature.importexport.BackupPlace
import com.arduia.expense.feature.importexport.BackupState
import com.arduia.expense.feature.importexport.R
import com.arduia.expense.feature.importexport.ui.components.DataPage
import com.arduia.expense.feature.importexport.ui.components.DrivePlaceCard
import com.arduia.expense.feature.importexport.ui.components.FilePlaceCard
import com.arduia.expense.feature.importexport.ui.components.PageButton
import com.arduia.expense.feature.importexport.ui.components.SaveActions
import com.arduia.expense.feature.importexport.ui.preview.previewBackup
import com.arduia.expense.feature.importexport.ui.preview.previewDrive
import com.arduia.expense.feature.importexport.ui.preview.previewFile
import com.arduia.expense.feature.importexport.ui.preview.previewZip
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProNoteBox
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** Nothing is cleared before everything is in Google Drive or in a file (REQ-MORE-5 R4 to R8). */
@Composable
fun ClearSaveScreen(
    state: BackupState,
    actions: SaveActions,
    onContinue: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DataPage(
        modifier = modifier,
        header = {
            ProFlatHeader(
                title = stringResource(if (state.isClearingCloud) R.string.save_backup_title else R.string.save_title),
                eyebrow = stringResource(R.string.clear_title),
                onBack = onBack,
            )
        },
        footer = {
            PageButton(
                text = stringResource(R.string.clear_continue),
                onClick = onContinue,
                enabled = state.isSaved && state.saving == null,
            )
        },
    ) {
        SaveNote(state)
        if (state.cloud != CloudPlace.Unavailable) DrivePlaceCard(state, actions)
        FilePlaceCard(state, onSave = actions.onSaveFile)
        if (state.isClearingCloud) {
            Text(
                text = stringResource(R.string.save_backup_why),
                style = ProExpenseTheme.typography.caption,
                color = ProExpenseTheme.colors.onSurfaceMuted,
                modifier = Modifier.padding(horizontal = ProExpenseTheme.dimensions.space4),
            )
        }
    }
}

@Composable
private fun SaveNote(state: BackupState) {
    val keepFile =
        if (state.file?.hasPassword == true) R.string.save_keep_file_password else R.string.save_keep_file
    val (title, text) =
        when {
            state.isInCloud && state.isInFile -> R.string.save_done_both to keepFile
            state.isInFile && state.cloud == CloudPlace.Unavailable -> R.string.save_done to keepFile
            state.isSaved -> R.string.save_done to R.string.save_done_line
            state.isChanged -> R.string.save_changed to R.string.save_changed_line
            state.isClearingCloud -> null to R.string.save_backup_needed
            else -> null to R.string.save_needed
        }
    ProNoteBox(text = stringResource(text), title = title?.let { stringResource(it) }, isCalm = !state.isChanged)
}

private class SavePreviewStates : PreviewParameterProvider<BackupState> {
    private fun needing(need: CloudNeed) = previewBackup.copy(cloud = previewDrive.copy(need = need))

    override val values =
        sequenceOf(
            previewBackup,
            previewBackup.copy(cloud = CloudPlace.SignedOut()),
            previewBackup.copy(cloud = CloudPlace.Unavailable),
            needing(CloudNeed.RECORDS),
            needing(CloudNeed.ACCESS),
            needing(CloudNeed.ONLINE_MODE),
            needing(CloudNeed.CONNECTION),
            needing(CloudNeed.COPY_PIN),
            needing(CloudNeed.APP_UPDATE),
            previewBackup.copy(saving = BackupPlace.CLOUD),
            previewBackup.copy(cloudVersion = "now"),
            previewBackup.copy(cloudVersion = "now", file = previewFile),
            previewBackup.copy(cloudVersion = "old", file = previewFile.copy(version = "old")),
            previewBackup.copy(cloudProblem = CloudSave.Failed),
            previewBackup.copy(cloudProblem = CloudSave.Damaged),
            previewBackup.copy(hasFileFailed = true),
            previewZip,
            previewZip.copy(saving = BackupPlace.CLOUD),
            previewZip.copy(cloudFile = previewFile),
            previewZip.copy(cloudFile = previewFile, file = previewFile),
            previewZip.copy(cloudFile = previewFile.copy(version = "old")),
            previewZip.copy(cloudProblem = CloudSave.Failed),
            previewZip.copy(cloud = previewDrive.copy(need = CloudNeed.CONNECTION)),
        )
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ClearSavePreview(
    @PreviewParameter(SavePreviewStates::class) state: BackupState,
) {
    ProExpenseTheme { ClearSaveScreen(state, SaveActions(), onContinue = {}, onBack = {}) }
}
