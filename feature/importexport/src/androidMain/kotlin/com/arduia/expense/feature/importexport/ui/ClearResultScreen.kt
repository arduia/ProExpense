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
import com.arduia.expense.feature.importexport.R
import com.arduia.expense.feature.importexport.SavedPlaces
import com.arduia.expense.feature.importexport.ui.components.DataPage
import com.arduia.expense.feature.importexport.ui.components.PageButton
import com.arduia.expense.feature.importexport.ui.components.RowsCard
import com.arduia.expense.feature.importexport.ui.preview.previewClear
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
        state.step == ClearStep.FAILED -> NothingRemoved(onTryAgain, onDone, modifier)
        state.isStartOver -> StartedOver(state.places, onDone, modifier)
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
    DataPage(
        modifier = modifier,
        header = { ResultHeader(onDone) },
        footer = { PageButton(stringResource(R.string.clear_done_action), onClick = onDone) },
    ) {
        ProMessageState(
            glyph = ProIconGlyph.Check,
            title = stringResource(R.string.clear_done),
            body = pluralStringResource(R.plurals.clear_done_line, amount, names),
        )
        BackupCard(state.places, isStartOver = false)
    }
}

@Composable
private fun StartedOver(
    places: SavedPlaces,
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
            body = stringResource(R.string.clear_done_all_line),
        )
        BackupCard(places, isStartOver = true)
    }
}

@Composable
private fun NothingRemoved(
    onTryAgain: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier,
) {
    DataPage(
        modifier = modifier,
        header = { ResultHeader(onClose) },
        footer = {
            PageButton(stringResource(R.string.save_try_again), onClick = onTryAgain)
            PageButton(stringResource(R.string.clear_close), onClick = onClose, variant = ProButtonVariant.Secondary)
        },
    ) {
        ProMessageState(
            glyph = ProIconGlyph.Warning,
            title = stringResource(R.string.clear_failed),
            body = stringResource(R.string.clear_failed_line),
        )
    }
}

@Composable
private fun ColumnScope.BackupCard(
    places: SavedPlaces,
    isStartOver: Boolean,
) {
    val driveLine = if (isStartOver) stringResource(R.string.clear_from_drive_line_all) else places.email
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
        )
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
