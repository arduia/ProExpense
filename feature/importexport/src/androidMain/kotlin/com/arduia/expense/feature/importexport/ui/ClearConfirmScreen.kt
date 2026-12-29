package com.arduia.expense.feature.importexport.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.arduia.expense.data.DataAmounts
import com.arduia.expense.data.DataKind
import com.arduia.expense.feature.importexport.ClearDataState
import com.arduia.expense.feature.importexport.ClearStep
import com.arduia.expense.feature.importexport.R
import com.arduia.expense.feature.importexport.SavedPlaces
import com.arduia.expense.feature.importexport.ui.components.DataPage
import com.arduia.expense.feature.importexport.ui.components.DriveInfo
import com.arduia.expense.feature.importexport.ui.components.FileInfo
import com.arduia.expense.feature.importexport.ui.components.InfoRow
import com.arduia.expense.feature.importexport.ui.components.PageButton
import com.arduia.expense.feature.importexport.ui.components.PageLabel
import com.arduia.expense.feature.importexport.ui.components.RowsCard
import com.arduia.expense.feature.importexport.ui.components.phoneTitle
import com.arduia.expense.feature.importexport.ui.preview.previewBothPlaces
import com.arduia.expense.feature.importexport.ui.preview.previewClear
import com.arduia.expense.feature.importexport.ui.preview.previewCloudChoice
import com.arduia.expense.feature.importexport.ui.preview.previewCloudFile
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProGlyphTile
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProLoadingMessage
import com.arduia.expense.ui.design.ProNoteBox
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** The one screen with a red button; it says how to get everything back (REQ-MORE-5 R9, R13). */
@Composable
fun ClearConfirmScreen(
    state: ClearDataState,
    places: SavedPlaces,
    onClear: () -> Unit,
    onKeep: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isWorking = state.step == ClearStep.WORKING
    val action = if (state.isStartOver) R.string.clear_start_over else R.string.clear_action
    DataPage(
        modifier = modifier,
        header = {
            ProFlatHeader(
                title = stringResource(if (state.isStartOver) R.string.clear_now_all else R.string.clear_now),
                eyebrow = stringResource(R.string.clear_title),
                onBack = onBack,
                backEnabled = !isWorking,
            )
        },
        footer =
            if (isWorking) {
                null
            } else {
                {
                    PageButton(
                        text = stringResource(action),
                        onClick = onClear,
                        variant = ProButtonVariant.Danger,
                        modifier = Modifier.testTag("clear-now"),
                    )
                    PageButton(
                        text = stringResource(R.string.clear_keep),
                        onClick = onKeep,
                        variant = ProButtonVariant.Secondary,
                    )
                }
            },
    ) {
        if (isWorking) {
            if (state.isClearingCloud) {
                WorkingMessage(R.string.clear_cloud_working, R.string.clear_cloud_working_line)
            } else {
                WorkingMessage(R.string.clear_working, R.string.clear_working_line)
            }
        } else {
            val isInCloudToo = state.cloudChoice.isOn
            PageLabel(stringResource(if (isInCloudToo) R.string.clear_cloud_removed else R.string.clear_removed))
            if (isInCloudToo && state.isStartOver) {
                EverythingInBoth(places)
            } else {
                Removed(state.amounts ?: DataAmounts(), state.kinds, state.isStartOver)
                if (isInCloudToo) Where(places, state.cloudChoice.otherPhones)
            }
            WayBack(places, state.isStartOver)
        }
    }
}

@Composable
internal fun WorkingMessage(
    title: Int,
    line: Int,
) {
    ProLoadingMessage(
        title = stringResource(title),
        detail = stringResource(line),
        modifier = Modifier.fillMaxWidth().padding(top = ProExpenseTheme.dimensions.space44 * WORKING_TOP),
    )
}

private const val WORKING_TOP = 3.4f

@Composable
private fun Removed(
    amounts: DataAmounts,
    kinds: Set<DataKind>,
    isStartOver: Boolean,
) {
    if (isStartOver) {
        RowsCard(
            listOf {
                InfoRow(stringResource(R.string.clear_everything), line = stringResource(R.string.clear_first_time))
            },
        )
        return
    }
    RowsCard(
        kinds.sorted().map { kind ->
            {
                val searches = stringResource(R.string.clear_now_searches)
                InfoRow(
                    title = amounts.listOf(setOf(kind)).orEmpty(),
                    line = searches.takeIf { kind == DataKind.EXPENSES },
                )
            }
        },
    )
}

@Composable
private fun EverythingInBoth(places: SavedPlaces) {
    val line = if (places.isCloudFile) R.string.clear_cloud_for_good_backup else R.string.clear_cloud_for_good
    RowsCard(
        listOf(
            { PhoneInfo(R.string.clear_cloud_everything, stringResource(R.string.clear_first_time)) },
            { DriveInfo(R.string.clear_cloud_drive, stringResource(line)) },
        ),
    )
}

@Composable
private fun Where(
    places: SavedPlaces,
    otherPhones: List<String>,
) {
    PageLabel(stringResource(R.string.clear_cloud_where))
    val line = if (places.isCloudFile) stringResource(R.string.clear_cloud_backup_stays) else null
    RowsCard(
        listOfNotNull(
            { PhoneInfo(R.string.clear_cloud_this_phone, line = null) },
            { DriveInfo(R.string.clear_drive, line) },
            if (otherPhones.isEmpty()) {
                null
            } else {
                { InfoRow(phoneTitle(otherPhones), line = phonesText(R.plurals.clear_cloud_phone_next, otherPhones)) }
            },
        ),
    )
}

@Composable
private fun PhoneInfo(
    title: Int,
    line: String?,
) = InfoRow(stringResource(title), line = line, leading = { ProGlyphTile(ProIconGlyph.Device) })

/** Only the places where everything is, each with its way in the app. */
@Composable
private fun WayBack(
    places: SavedPlaces,
    isStartOver: Boolean,
) {
    val title = if (places.isCloudFile) R.string.clear_cloud_from else R.string.clear_from_drive
    val fromDrive =
        when {
            places.isCloudFile -> cloudFileLine(isStartOver, places.hasCloudFilePassword)
            !isStartOver -> R.string.clear_from_drive_line
            places.hasCopyPin -> R.string.clear_from_drive_line_pin
            else -> R.string.clear_from_drive_line_all
        }
    val fromFile =
        if (places.hasFilePassword) R.string.clear_from_file_line_password else R.string.clear_from_file_line
    val rows: List<@Composable () -> Unit> =
        listOfNotNull(
            places.email?.let { { DriveInfo(title, stringResource(fromDrive)) } },
            places.fileName?.let { { FileInfo(R.string.clear_from_file, stringResource(fromFile)) } },
        )
    if (rows.isEmpty()) return
    PageLabel(stringResource(R.string.clear_get_back))
    RowsCard(rows)
    if (isStartOver) {
        val isProfileMissing = places.fileName == null && !places.isCloudFile && !places.isProfileKept
        ProNoteBox(
            title = stringResource(R.string.clear_not_saved),
            text =
                stringResource(
                    if (isProfileMissing) R.string.clear_not_saved_line_profile else R.string.clear_not_saved_line,
                ),
        )
    }
}

private fun cloudFileLine(
    isStartOver: Boolean,
    hasPassword: Boolean,
): Int =
    when {
        isStartOver && hasPassword -> R.string.clear_cloud_from_line_password
        isStartOver -> R.string.clear_cloud_from_line
        hasPassword -> R.string.clear_from_file_line_password
        else -> R.string.clear_from_file_line
    }

private class ConfirmPreviewStates : PreviewParameterProvider<Pair<ClearDataState, SavedPlaces>> {
    private val everything = previewClear(ClearStep.CONFIRM, isStartOver = true)
    override val values =
        sequenceOf(
            previewClear(ClearStep.CONFIRM) to previewBothPlaces,
            everything to previewBothPlaces,
            everything to SavedPlaces(email = "maya@example.com", hasCopyPin = true),
            everything.copy(amounts = DataAmounts()) to SavedPlaces(),
            previewClear(ClearStep.WORKING) to previewBothPlaces,
            everything.copy(cloudChoice = previewCloudChoice) to previewCloudFile,
            previewClear(ClearStep.CONFIRM).copy(cloudChoice = previewCloudChoice) to
                previewCloudFile.copy(fileName = null),
            everything.copy(step = ClearStep.WORKING, isClearingCloud = true) to previewCloudFile,
        )
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ClearConfirmPreview(
    @PreviewParameter(ConfirmPreviewStates::class) preview: Pair<ClearDataState, SavedPlaces>,
) {
    ProExpenseTheme { ClearConfirmScreen(preview.first, preview.second, onClear = {}, onKeep = {}, onBack = {}) }
}
