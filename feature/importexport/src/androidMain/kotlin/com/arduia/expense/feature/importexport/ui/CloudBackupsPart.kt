package com.arduia.expense.feature.importexport.ui

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.arduia.expense.data.CloudBackupFile
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.CloudPlace
import com.arduia.expense.feature.importexport.CloudImportState
import com.arduia.expense.feature.importexport.R
import com.arduia.expense.feature.importexport.ui.components.CalmReason
import com.arduia.expense.feature.importexport.ui.components.DriveInfo
import com.arduia.expense.feature.importexport.ui.components.InfoRow
import com.arduia.expense.feature.importexport.ui.components.PageLabel
import com.arduia.expense.feature.importexport.ui.components.PlaceButton
import com.arduia.expense.feature.importexport.ui.components.PlaceCard
import com.arduia.expense.feature.importexport.ui.components.ProblemReason
import com.arduia.expense.feature.importexport.ui.components.Reason
import com.arduia.expense.feature.importexport.ui.components.RowsCard
import com.arduia.expense.feature.importexport.ui.components.WorkLine
import com.arduia.expense.feature.importexport.ui.preview.previewCloudBackups
import com.arduia.expense.feature.importexport.ui.preview.previewRestoreTab
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProGoogleSignInButton
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProItemDivider
import com.arduia.expense.ui.design.ProMark
import com.arduia.expense.ui.design.ProMarkTile
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.design.proIconClickable
import com.arduia.expense.ui.design.rememberDateRangeText
import com.arduia.expense.ui.design.rememberLast
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import java.util.Date
import com.arduia.expense.shared.R as SharedR

/** What can be done with the backups in Google Drive. */
class CloudImportActions(
    val onSignIn: () -> Unit = {},
    val onTryAgain: () -> Unit = {},
    val onOpenSync: () -> Unit = {},
    val onOpen: (CloudBackupFile) -> Unit = {},
    /** Null closes the question. */
    val onAskToDelete: (CloudBackupFile?) -> Unit = {},
    val onDelete: () -> Unit = {},
)

/** The user's backups in Google Drive, or why they are not shown (REQ-IE-2 R12). */
@Composable
internal fun CloudBackupsPart(
    state: CloudImportState,
    actions: CloudImportActions,
) {
    val place = state.place
    if (place == CloudPlace.Unavailable) return
    val files = state.files
    PageLabel(stringResource(R.string.import_cloud))
    when {
        place is CloudPlace.SignedOut -> SignInCard(place, actions.onSignIn)
        place is CloudPlace.SignedIn && (state.need != null || state.hasFailed) ->
            NotShownCard(place.email, state.need, actions)
        files == null ->
            ProCard(modifier = Modifier.fillMaxWidth(), padding = ProExpenseTheme.dimensions.space14) {
                WorkLine(
                    text = stringResource(R.string.import_cloud_looking),
                    style = ProExpenseTheme.typography.body,
                    color = ProExpenseTheme.colors.onSurface,
                )
            }
        files.isEmpty() ->
            RowsCard(
                listOf {
                    DriveInfo(R.string.import_cloud_none, stringResource(R.string.import_cloud_none_line))
                },
            )
        else -> RowsCard(files.map { file -> { BackupRow(file, state, actions) } })
    }
}

@Composable
private fun SignInCard(
    place: CloudPlace.SignedOut,
    onSignIn: () -> Unit,
) {
    PlaceCard(
        title = stringResource(R.string.import_cloud_sign_in),
        line = stringResource(R.string.import_cloud_sign_in_line),
        isSaved = false,
        leading = { ProMarkTile(ProMark.GoogleDrive) },
        below = {
            if (place.hasFailed) Reason(stringResource(SharedR.string.google_sign_in_failed))
            ProGoogleSignInButton(signingIn = place.isSigningIn, enabled = true, onClick = onSignIn)
        },
    )
}

@Composable
private fun NotShownCard(
    email: String,
    need: CloudNeed?,
    actions: CloudImportActions,
) {
    val (reason, button) =
        when (need) {
            CloudNeed.ONLINE_MODE -> R.string.save_drive_paused to R.string.save_drive_open_sync
            CloudNeed.CONNECTION -> R.string.save_drive_offline to R.string.save_try_again
            CloudNeed.ACCESS -> R.string.save_drive_access to R.string.save_drive_allow
            else -> R.string.import_cloud_refused to R.string.save_try_again
        }
    PlaceCard(
        title = stringResource(R.string.import_cloud_not_shown),
        line = email,
        isSaved = false,
        leading = { ProMarkTile(ProMark.GoogleDrive) },
        below = {
            CalmReason(stringResource(reason))
            PlaceButton(
                text = stringResource(button),
                onClick = if (need == CloudNeed.ONLINE_MODE) actions.onOpenSync else actions.onTryAgain,
                isMain = false,
                enabled = true,
            )
        },
    )
}

@Composable
private fun BackupRow(
    file: CloudBackupFile,
    state: CloudImportState,
    actions: CloudImportActions,
) {
    val dimens = ProExpenseTheme.dimensions
    val isIdle = state.busy == null
    val time = backupTime(file)
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            InfoRow(
                title = time,
                line = backupLine(file),
                leading = { ProMarkTile(ProMark.GoogleDrive) },
                modifier =
                    Modifier
                        .weight(1f)
                        .proClickable(
                            onClick = { actions.onOpen(file) },
                            shape = RectangleShape,
                            enabled = isIdle,
                            role = Role.Button,
                        ).testTag("cloud-backup"),
            )
            Box(Modifier.size(dimens.touchTargetMin), contentAlignment = Alignment.Center) {
                if (state.busy == file) {
                    OpeningRing()
                } else {
                    ProIcon(
                        glyph = ProIconGlyph.Trash,
                        contentDescription = stringResource(R.string.import_cloud_delete, time),
                        tint = if (isIdle) ProExpenseTheme.colors.onSurfaceMuted else ProExpenseTheme.colors.lineStrong,
                        size = dimens.space20,
                        modifier =
                            Modifier.proIconClickable(onClick = { actions.onAskToDelete(file) }, enabled = isIdle),
                    )
                }
            }
        }
        val problem =
            when (file) {
                state.notOpened -> R.string.import_cloud_not_opened
                state.notDeleted -> R.string.import_cloud_not_deleted
                else -> null
            }
        problem?.let {
            ProItemDivider()
            Box(Modifier.padding(dimens.space14)) {
                ProblemReason(stringResource(it))
            }
        }
    }
}

@Composable
private fun OpeningRing() {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val opening = stringResource(R.string.import_cloud_opening)
    CircularProgressIndicator(
        modifier =
            Modifier.size(dimens.space18).semantics {
                contentDescription = opening
                liveRegion = LiveRegionMode.Polite
            },
        color = colors.primaryText,
        trackColor = colors.primaryTint,
        strokeWidth = dimens.space2,
    )
}

@Composable
private fun backupLine(file: CloudBackupFile): String {
    val records = file.records?.let { amountOf(R.plurals.import_cloud_records, it) } ?: file.name
    return if (file.hasPassword) stringResource(R.string.import_cloud_password, records) else records
}

/** "Dec 29, 2026, 10:42 AM", in the phone's language and clock. */
@Composable
internal fun backupTime(file: CloudBackupFile): String = timeText(file.savedAtEpochMillis)

@Composable
internal fun timeText(epochMillis: Long): String {
    val context = LocalContext.current
    val time = DateFormat.getTimeFormat(context).format(Date(epochMillis))
    return stringResource(R.string.import_cloud_time, dayText(epochMillis), time)
}

@Composable
private fun dayText(epochMillis: Long): String {
    val day =
        Instant
            .fromEpochMilliseconds(epochMillis)
            .toLocalDateTime(TimeZone.currentSystemDefault())
            .date
    return rememberDateRangeText(currentYear = day.year).format(day, SharedR.string.date_range_pattern_day_year)
}

@Composable
fun DeleteBackupDialog(
    file: CloudBackupFile?,
    onDelete: () -> Unit,
    onKeep: () -> Unit,
) {
    val shown = rememberLast(file) ?: return
    ProAlertDialog(
        visible = file != null,
        icon = ProIconGlyph.Trash,
        iconTint = ProExpenseTheme.colors.danger,
        iconBackground = ProExpenseTheme.colors.dangerTint,
        title = stringResource(R.string.import_cloud_ask),
        body = AnnotatedString(stringResource(R.string.import_cloud_ask_line, dayText(shown.savedAtEpochMillis))),
        confirmLabel = stringResource(R.string.import_cloud_ask_yes),
        onConfirm = onDelete,
        dismissLabel = stringResource(R.string.import_cloud_ask_no),
        onDismiss = onKeep,
        confirmVariant = ProButtonVariant.Danger,
        dismissOnBack = true,
        areButtonsStacked = true,
    )
}

private class CloudBackupsPreviews : PreviewParameterProvider<CloudImportState> {
    private val list = previewCloudBackups
    private val file = list.files.orEmpty().first()
    override val values =
        sequenceOf(
            list,
            list.copy(files = null),
            list.copy(files = emptyList()),
            list.copy(place = CloudPlace.SignedOut()),
            list.copy(need = CloudNeed.CONNECTION),
            list.copy(need = CloudNeed.ONLINE_MODE),
            list.copy(need = CloudNeed.ACCESS),
            list.copy(hasFailed = true),
            list.copy(busy = file),
            list.copy(notOpened = file),
            list.copy(asked = file),
        )
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun CloudBackupsPreview(
    @PreviewParameter(CloudBackupsPreviews::class) state: CloudImportState,
) {
    ProExpenseTheme {
        BackupTabsScreen(previewRestoreTab, state, BackupTabsActions())
    }
}
