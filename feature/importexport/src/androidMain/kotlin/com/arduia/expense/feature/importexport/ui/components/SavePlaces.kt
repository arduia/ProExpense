package com.arduia.expense.feature.importexport.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.CloudPlace
import com.arduia.expense.data.CloudSave
import com.arduia.expense.feature.importexport.BackupPlace
import com.arduia.expense.feature.importexport.BackupState
import com.arduia.expense.feature.importexport.R
import com.arduia.expense.feature.importexport.ui.preview.previewBackup
import com.arduia.expense.feature.importexport.ui.preview.previewFile
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProGlyphTile
import com.arduia.expense.ui.design.ProGoogleSignInButton
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProItemDivider
import com.arduia.expense.ui.design.ProMark
import com.arduia.expense.ui.design.ProMarkTile
import com.arduia.expense.ui.design.ProStatePill
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.shared.R as SharedR

/** What the buttons of the two places do. */
class SaveActions(
    val onSignIn: () -> Unit = {},
    val onSaveInCloud: () -> Unit = {},
    val onOpenSync: () -> Unit = {},
    val onEnterCopyPin: () -> Unit = {},
    val onUpdateApp: () -> Unit = {},
    val onSaveFile: () -> Unit = {},
)

/** Where a backup can be: what it is, how it stands, and below it at most one thing to do. */
@Composable
internal fun PlaceCard(
    title: String,
    line: String?,
    isSaved: Boolean,
    leading: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    below: (@Composable () -> Unit)? = null,
) {
    val dimens = ProExpenseTheme.dimensions
    ProCard(modifier = modifier.fillMaxWidth(), padding = 0.dp) {
        Column {
            SavedRow(
                title = title,
                line = line,
                isSaved = isSaved,
                leading = leading,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            below?.let {
                ProItemDivider()
                Column(
                    modifier = Modifier.fillMaxWidth().padding(dimens.space14),
                    verticalArrangement = Arrangement.spacedBy(dimens.space10),
                ) { it() }
            }
        }
    }
}

/** Where something is, and whether it is saved there. */
@Composable
internal fun SavedRow(
    title: String,
    line: String?,
    isSaved: Boolean,
    leading: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    titleStyle: TextStyle = ProExpenseTheme.typography.bodySemiBold,
) {
    // Beside large text there is no room for it: the name of the file would break in the middle.
    val isLargeText = LocalDensity.current.fontScale >= LARGE_TEXT
    InfoRow(
        title = title,
        line = line,
        titleStyle = titleStyle,
        leading = leading,
        trailing = if (isSaved && !isLargeText) ({ SavedPill() }) else null,
        below = {
            if (isSaved && isLargeText) SavedPill(Modifier.padding(top = ProExpenseTheme.dimensions.space8))
        },
        modifier = modifier,
    )
}

private const val LARGE_TEXT = 1.5f

@Composable
private fun SavedPill(modifier: Modifier = Modifier) {
    ProStatePill(stringResource(R.string.save_saved), positive = true, modifier = modifier)
}

@Composable
internal fun DrivePlaceCard(
    state: BackupState,
    actions: SaveActions,
    modifier: Modifier = Modifier,
) {
    val below: (@Composable () -> Unit)? =
        when {
            state.isInCloud || state.cloud == CloudPlace.Loading -> null
            state.saving == BackupPlace.CLOUD -> {
                { WorkLine(stringResource(R.string.save_working)) }
            }
            else -> {
                { DriveStep(state, actions) }
            }
        }
    PlaceCard(
        title = stringResource(if (state.isClearingCloud) R.string.save_backup_drive else R.string.clear_drive),
        line = if (state.isClearingCloud) driveFileLine(state) else driveLine(state),
        isSaved = state.isInCloud,
        leading = { ProMarkTile(ProMark.GoogleDrive) },
        modifier = modifier.testTag("save-drive-card"),
        below = below,
    )
}

@Composable
private fun driveLine(state: BackupState): String? {
    val account = state.cloud as? CloudPlace.SignedIn
    return when {
        state.cloud is CloudPlace.SignedOut -> stringResource(R.string.save_drive_signed_out)
        account == null -> null
        state.isInCloud -> stringResource(R.string.save_checked, account.email)
        state.saving == BackupPlace.CLOUD || state.cloudProblem != null -> account.email
        state.need == CloudNeed.RECORDS -> stringResource(R.string.save_drive_records_off, account.email)
        state.need == null && account.waiting > 0 ->
            pluralStringResource(
                R.plurals.save_drive_waiting,
                account.waiting,
                amountText(account.waiting),
                account.email,
            )
        else -> account.email
    }
}

/** With Drive cleared too, a backup there is a file of its own (REQ-MORE-5 R25). */
@Composable
private fun driveFileLine(state: BackupState): String? {
    val account = state.cloud as? CloudPlace.SignedIn
    val file = state.cloudFile
    return when {
        file != null && state.isInCloud -> stringResource(R.string.save_checked, file.name)
        file != null -> stringResource(R.string.save_backup_drive_old)
        account != null -> stringResource(R.string.save_backup_drive_line, account.email)
        else -> driveLine(state)
    }
}

/** The reason why it is not saved there yet, and the one button that helps. */
@Composable
private fun DriveStep(
    state: BackupState,
    actions: SaveActions,
) {
    val need = state.need
    val signedOut = state.cloud as? CloudPlace.SignedOut
    when {
        need != null -> {
            NeedLine(need)
            NeedButton(need, isBusy = state.saving != null, actions = actions)
        }
        signedOut != null -> {
            if (signedOut.hasFailed) Reason(stringResource(SharedR.string.google_sign_in_failed))
            ProGoogleSignInButton(
                signingIn = signedOut.isSigningIn,
                enabled = state.saving == null,
                onClick = actions.onSignIn,
            )
        }
        else -> {
            val hasProblem = state.cloudProblem != null
            if (hasProblem) {
                val isDamaged = state.cloudProblem == CloudSave.Damaged
                val reason =
                    when {
                        isDamaged -> R.string.save_drive_damaged
                        state.isClearingCloud -> R.string.save_backup_drive_failed
                        else -> R.string.save_drive_failed
                    }
                Reason(stringResource(reason))
            }
            val action = if (state.isClearingCloud) R.string.save_backup_drive_action else R.string.save_drive
            PlaceButton(
                text = stringResource(if (hasProblem) R.string.save_try_again else action),
                onClick = actions.onSaveInCloud,
                isMain = !state.isInFile && !(state.isClearingCloud && hasProblem),
                enabled = state.saving == null,
            )
        }
    }
}

@Composable
private fun NeedLine(need: CloudNeed) {
    val text =
        when (need) {
            CloudNeed.ONLINE_MODE -> R.string.save_drive_paused
            CloudNeed.CONNECTION -> R.string.save_drive_offline
            CloudNeed.ACCESS -> R.string.save_drive_access
            CloudNeed.COPY_PIN -> R.string.save_drive_pin
            CloudNeed.APP_UPDATE -> R.string.save_drive_update
            CloudNeed.RECORDS -> R.string.save_drive_records_line
        }
    if (need == CloudNeed.RECORDS) {
        Text(
            text = stringResource(text),
            style = ProExpenseTheme.typography.caption,
            color = ProExpenseTheme.colors.onSurfaceMuted,
        )
    } else {
        Reason(stringResource(text))
    }
}

@Composable
private fun NeedButton(
    need: CloudNeed,
    isBusy: Boolean,
    actions: SaveActions,
) {
    val (text, onClick) =
        when (need) {
            CloudNeed.ONLINE_MODE -> R.string.save_drive_open_sync to actions.onOpenSync
            CloudNeed.CONNECTION -> R.string.save_try_again to actions.onSaveInCloud
            CloudNeed.ACCESS -> R.string.save_drive_allow to actions.onSaveInCloud
            CloudNeed.COPY_PIN -> R.string.save_drive_enter_pin to actions.onEnterCopyPin
            CloudNeed.APP_UPDATE -> R.string.save_drive_update_app to actions.onUpdateApp
            CloudNeed.RECORDS -> R.string.save_drive_turn_on to actions.onSaveInCloud
        }
    PlaceButton(stringResource(text), onClick, isMain = need == CloudNeed.ACCESS, enabled = !isBusy)
}

/** Blue is the way that works now. */
internal fun BackupState.isFileTheWay(): Boolean {
    val account = cloud as? CloudPlace.SignedIn
    val hasNoWay = need != null && need != CloudNeed.ACCESS
    return !isInCloud && (account == null || hasNoWay || (isClearingCloud && cloudProblem != null))
}

@Composable
internal fun FilePlaceCard(
    state: BackupState,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    isMain: Boolean = state.isFileTheWay(),
    enabled: Boolean = true,
) {
    val file = state.file
    val hasPassword = file?.hasPassword == true
    val below: (@Composable () -> Unit)? =
        when {
            state.isInFile && (!hasPassword || state.isClearingCloud) -> null
            state.isInFile -> {
                { ProtectedLine() }
            }
            state.saving == BackupPlace.FILE -> {
                { WorkLine(stringResource(R.string.save_working)) }
            }
            else -> {
                {
                    if (state.hasFileFailed) Reason(stringResource(R.string.save_file_failed))
                    PlaceButton(
                        text = stringResource(R.string.save_file_action),
                        onClick = onSave,
                        isMain = isMain,
                        enabled = enabled && state.saving == null,
                    )
                }
            }
        }
    PlaceCard(
        title = stringResource(R.string.save_file),
        line = fileLine(state, enabled),
        isSaved = state.isInFile,
        leading = { ProGlyphTile(ProIconGlyph.Note) },
        modifier = modifier.testTag("save-file-card"),
        below = below,
    )
}

@Composable
private fun fileLine(
    state: BackupState,
    enabled: Boolean,
): String {
    val isOnlyFile =
        state.cloud is CloudPlace.SignedOut || state.need == CloudNeed.CONNECTION || state.need == CloudNeed.ONLINE_MODE
    val file = state.file
    return when {
        file != null && state.isInFile -> stringResource(R.string.save_checked, file.name)
        file != null -> stringResource(R.string.save_file_old)
        enabled && isOnlyFile -> stringResource(R.string.save_file_line_offline)
        else -> stringResource(R.string.save_file_line)
    }
}

@Composable
private fun ProtectedLine() {
    Text(
        text = stringResource(R.string.save_file_protected),
        style = ProExpenseTheme.typography.caption,
        color = ProExpenseTheme.colors.onSurfaceMuted,
    )
}

@Composable
internal fun PlaceButton(
    text: String,
    onClick: () -> Unit,
    isMain: Boolean,
    enabled: Boolean,
) {
    PageButton(
        text = text,
        onClick = onClick,
        variant = if (isMain) ProButtonVariant.Primary else ProButtonVariant.Secondary,
        size = ProButtonSize.Md,
        enabled = enabled,
    )
}

@Composable
internal fun Reason(
    text: String,
    style: TextStyle = ProExpenseTheme.typography.captionSemiBold,
    color: Color = ProExpenseTheme.colors.warning,
) {
    Text(
        text = text,
        style = style,
        color = color,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/** Something is going on; its text says what. */
@Composable
internal fun WorkLine(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = ProExpenseTheme.typography.captionSemiBold,
    color: Color = ProExpenseTheme.colors.primaryText,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space10),
        modifier = modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(dimens.space16),
            color = colors.primaryText,
            trackColor = colors.primaryTint,
            strokeWidth = dimens.space2,
        )
        Text(
            text = text,
            style = style,
            color = color,
        )
    }
}

/** Why something is not possible now; nothing is broken. */
@Composable
internal fun CalmReason(text: String) =
    Reason(text, style = ProExpenseTheme.typography.cardNote, color = ProExpenseTheme.colors.onSurfaceMuted)

/** What went wrong. */
@Composable
internal fun ProblemReason(text: String) {
    Reason(text, style = ProExpenseTheme.typography.cardNote, color = ProExpenseTheme.colors.danger)
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun SavePlacesPreview() {
    ProExpenseTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DrivePlaceCard(previewBackup, SaveActions())
            DrivePlaceCard(previewBackup.copy(saving = BackupPlace.CLOUD), SaveActions())
            FilePlaceCard(previewBackup, onSave = {})
            FilePlaceCard(previewBackup.copy(file = previewFile), onSave = {})
        }
    }
}
