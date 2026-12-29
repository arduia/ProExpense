package com.arduia.expense.feature.importexport.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.arduia.expense.feature.importexport.ClearDataState
import com.arduia.expense.feature.importexport.ClearStep
import com.arduia.expense.feature.importexport.CloudResult
import com.arduia.expense.feature.importexport.R
import com.arduia.expense.feature.importexport.SavedPlaces
import com.arduia.expense.feature.importexport.ui.components.DataPage
import com.arduia.expense.feature.importexport.ui.components.DriveInfo
import com.arduia.expense.feature.importexport.ui.components.FileInfo
import com.arduia.expense.feature.importexport.ui.components.PageButton
import com.arduia.expense.feature.importexport.ui.components.RowsCard
import com.arduia.expense.feature.importexport.ui.preview.previewClear
import com.arduia.expense.feature.importexport.ui.preview.previewCloudChoice
import com.arduia.expense.feature.importexport.ui.preview.previewCloudFile
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProMessageState
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** What happened, and where the backup is (REQ-MORE-5 R13). */
@Composable
fun ClearResultScreen(
    state: ClearDataState,
    onDone: () -> Unit,
    onTryAgain: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        state.step == ClearStep.FAILED -> NotCleared(state.cloudResult, onTryAgain, onDone, modifier)
        state.isStartOver -> StartedOver(state, onDone, modifier)
        else -> SomeCleared(state, onDone, modifier)
    }
}

/** The app was closed in the middle of Start over; this ends by itself (R11). */
@Composable
fun ClearFinishingScreen(modifier: Modifier = Modifier) {
    BackHandler {}
    DataPage(modifier) { WorkingMessage(R.string.clear_finishing, R.string.clear_finishing_line) }
}

@Composable
private fun ResultHeader(onBack: () -> Unit) {
    ProFlatHeader(
        title = stringResource(R.string.clear_title),
        eyebrow = stringResource(R.string.more_back),
        onBack = onBack,
        backContentDescription = stringResource(R.string.more_back),
    )
}

@Composable
private fun SomeCleared(
    state: ClearDataState,
    onDone: () -> Unit,
    modifier: Modifier,
) {
    val kinds = state.chosen
    val names = state.removed.listOf(kinds, isSentence = true).orEmpty()
    val amount = kinds.sumOf { state.removed[it] }
    val isLater = state.cloudResult == CloudResult.LATER
    val line =
        when (state.cloudResult) {
            null -> R.plurals.clear_done_line
            CloudResult.LATER -> R.plurals.clear_cloud_later_line
            else -> R.plurals.clear_cloud_done_line
        }
    val phones = state.cloudChoice.otherPhones
    val follows =
        if (state.cloudResult == CloudResult.CLEARED && phones.isNotEmpty()) {
            phonesText(R.plurals.clear_cloud_phone_follows, phones)
        } else {
            null
        }
    DataPage(
        modifier = modifier,
        header = { ResultHeader(onDone) },
        footer = { PageButton(stringResource(R.string.clear_done_action), onClick = onDone) },
    ) {
        ProMessageState(
            glyph = ProIconGlyph.Check,
            title = stringResource(if (isLater) R.string.clear_cloud_later else R.string.clear_done),
            body = listOfNotNull(pluralStringResource(line, amount, names), follows).joinToString(" "),
        )
        BackupCard(state.places, isStartOver = false)
    }
}

@Composable
private fun StartedOver(
    state: ClearDataState,
    onStart: () -> Unit,
    modifier: Modifier,
) {
    BackHandler(onBack = onStart)
    DataPage(
        modifier = modifier,
        footer = { PageButton(stringResource(R.string.clear_start), onClick = onStart) },
    ) {
        ProMessageState(
            glyph = ProIconGlyph.Check,
            title = stringResource(R.string.clear_done_all),
            body =
                stringResource(
                    if (state.cloudResult == CloudResult.CLEARED) {
                        R.string.clear_cloud_done_all
                    } else {
                        R.string.clear_done_all_line
                    },
                ),
        )
        BackupCard(state.places, isStartOver = true)
    }
}

/** Also when only this phone is left, Drive being cleared: nothing was removed here (R28). */
@Composable
private fun NotCleared(
    cloudResult: CloudResult?,
    onTryAgain: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier,
) {
    val isHalf = cloudResult == CloudResult.PARTLY || cloudResult == CloudResult.CLEARED
    val line =
        when (cloudResult) {
            CloudResult.PARTLY -> R.string.clear_cloud_partly_line
            CloudResult.CLEARED -> R.string.clear_cloud_phone_failed_line
            CloudResult.FAILED -> R.string.clear_cloud_failed_line
            else -> R.string.clear_failed_line
        }
    DataPage(
        modifier = modifier,
        header = { ResultHeader(onClose) },
        footer = {
            PageButton(stringResource(R.string.save_try_again), onClick = onTryAgain)
            PageButton(
                text = stringResource(if (isHalf) R.string.drive_copy_later else R.string.clear_close),
                onClick = onClose,
                variant = ProButtonVariant.Secondary,
            )
        },
    ) {
        ProMessageState(
            glyph = ProIconGlyph.Warning,
            title = stringResource(if (isHalf) R.string.drive_copy_not_finished else R.string.clear_failed),
            body = stringResource(line),
        )
    }
}

@Composable
private fun ColumnScope.BackupCard(
    places: SavedPlaces,
    isStartOver: Boolean,
) {
    val driveLine =
        when {
            places.isCloudFile && isStartOver -> stringResource(R.string.clear_cloud_from_line)
            places.isCloudFile -> stringResource(R.string.clear_from_file_line)
            isStartOver -> stringResource(R.string.clear_from_drive_line_all)
            else -> places.email
        }
    val fileLine = if (isStartOver) stringResource(R.string.clear_backup_file_line_all) else places.fileName
    val rows: List<@Composable () -> Unit> =
        listOfNotNull(
            places.email?.let { { DriveInfo(R.string.clear_backup_drive, driveLine.orEmpty()) } },
            places.fileName?.let { { FileInfo(R.string.clear_backup_file, fileLine.orEmpty()) } },
        )
    if (rows.isNotEmpty()) {
        Spacer(Modifier.height(ProExpenseTheme.dimensions.space4))
        RowsCard(rows)
    }
}

private class ResultPreviewStates : PreviewParameterProvider<ClearDataState> {
    override val values =
        sequenceOf(
            previewClear(ClearStep.DONE),
            previewClear(ClearStep.DONE, isStartOver = true),
            previewClear(ClearStep.DONE, isStartOver = true).copy(places = SavedPlaces()),
            previewClear(ClearStep.FAILED),
            cloud(ClearStep.DONE, CloudResult.CLEARED, isStartOver = true),
            cloud(ClearStep.DONE, CloudResult.CLEARED),
            cloud(ClearStep.DONE, CloudResult.LATER),
            cloud(ClearStep.FAILED, CloudResult.FAILED, isStartOver = true),
            cloud(ClearStep.FAILED, CloudResult.PARTLY, isStartOver = true),
            cloud(ClearStep.FAILED, CloudResult.CLEARED, isStartOver = true),
        )

    private fun cloud(
        step: ClearStep,
        result: CloudResult,
        isStartOver: Boolean = false,
    ) = previewClear(step, isStartOver)
        .copy(cloudChoice = previewCloudChoice, cloudResult = result, places = previewCloudFile)
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ClearResultPreview(
    @PreviewParameter(ResultPreviewStates::class) state: ClearDataState,
) {
    ProExpenseTheme { ClearResultScreen(state, onDone = {}, onTryAgain = {}) }
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ClearFinishingPreview() {
    ProExpenseTheme { ClearFinishingScreen() }
}
