package com.arduia.expense.feature.importexport.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.CloudPlace
import com.arduia.expense.feature.importexport.BackupPageState
import com.arduia.expense.feature.importexport.BackupPlace
import com.arduia.expense.feature.importexport.R
import com.arduia.expense.feature.importexport.ui.components.CalmReason
import com.arduia.expense.feature.importexport.ui.components.InfoRow
import com.arduia.expense.feature.importexport.ui.components.PlaceButton
import com.arduia.expense.feature.importexport.ui.components.ProblemReason
import com.arduia.expense.feature.importexport.ui.components.Reason
import com.arduia.expense.feature.importexport.ui.components.RowsCard
import com.arduia.expense.feature.importexport.ui.preview.previewBackupPage
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProGlyphTile
import com.arduia.expense.ui.design.ProGoogleSignInButton
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProMark
import com.arduia.expense.ui.design.ProMarkTile
import com.arduia.expense.ui.design.ProRadioMark
import com.arduia.expense.ui.design.proSelectableClickable
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.shared.R as SharedR

/** Where it goes. Choosing sends nothing, and why a place cannot be used stands right below it (REQ-IE-2 R5, R7). */
@Composable
internal fun BackupPlaces(
    state: BackupPageState,
    actions: BackupTabsActions,
) {
    val isDrive = state.place == BackupPlace.CLOUD
    val wasDrive = remember { isDrive }
    val drive: List<@Composable () -> Unit> =
        if (state.cloud == CloudPlace.Unavailable) {
            emptyList()
        } else {
            listOf { DriveChoice(state, isDrive, actions) }
        }
    val isDriveInTheWay = state.hasFailed || state.need != null || state.cloud is CloudPlace.SignedOut
    val step: @Composable () -> Unit = {
        DriveStep(state, actions, Modifier.comesIntoView(state.hasFailed || isDrive != wasDrive))
    }
    val driveStep: List<@Composable () -> Unit> =
        if (isDrive && isDriveInTheWay && state.saving == null) listOf(step) else emptyList()
    val file: @Composable () -> Unit = {
        PlaceChoice(
            title = stringResource(R.string.save_file),
            line = stringResource(R.string.backup_file_line),
            isChosen = !isDrive,
            enabled = state.saving == null,
            onChoose = { actions.onChoose(BackupPlace.FILE) },
            modifier = Modifier.testTag("place-file"),
            leading = { ProGlyphTile(ProIconGlyph.Note) },
        )
    }
    RowsCard(drive + driveStep + file, modifier = Modifier.selectableGroup())
    if (!isDrive && state.hasFailed) {
        ProCard(
            modifier = Modifier.comesIntoView(true).fillMaxWidth(),
            padding = ProExpenseTheme.dimensions.space14,
        ) {
            ProblemReason(stringResource(R.string.backup_file_failed))
        }
    }
}

@Composable
private fun DriveChoice(
    state: BackupPageState,
    isChosen: Boolean,
    actions: BackupTabsActions,
) {
    val line =
        when (val cloud = state.cloud) {
            is CloudPlace.SignedIn -> cloud.email
            is CloudPlace.SignedOut -> stringResource(R.string.backup_not_connected)
            else -> null
        }
    PlaceChoice(
        title = stringResource(R.string.clear_drive),
        line = line,
        isChosen = isChosen,
        enabled = state.saving == null,
        onChoose = { actions.onChoose(BackupPlace.CLOUD) },
        modifier = Modifier.testTag("place-drive"),
        isLineCut = true,
        leading = { ProMarkTile(ProMark.GoogleDrive) },
    )
}

@Composable
private fun PlaceChoice(
    title: String,
    line: String?,
    isChosen: Boolean,
    enabled: Boolean,
    onChoose: () -> Unit,
    modifier: Modifier = Modifier,
    isLineCut: Boolean = false,
    leading: @Composable () -> Unit,
) {
    InfoRow(
        title = title,
        line = line,
        isLineCut = isLineCut,
        leading = leading,
        trailing = { ProRadioMark(isChosen) },
        modifier =
            modifier.proSelectableClickable(
                selected = isChosen,
                onClick = onChoose,
                enabled = enabled,
                role = Role.RadioButton,
            ),
    )
}

/** On a small phone the reason can lie below the button that is off because of it. */
@Composable
private fun Modifier.comesIntoView(isWanted: Boolean): Modifier {
    val view = remember { BringIntoViewRequester() }
    LaunchedEffect(isWanted) {
        // It has no place yet when the page opens with it.
        withFrameNanos {}
        if (isWanted) view.bringIntoView()
    }
    return bringIntoViewRequester(view)
}

/** The reason, and the one thing that helps. */
@Composable
private fun DriveStep(
    state: BackupPageState,
    actions: BackupTabsActions,
    modifier: Modifier = Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    val signedOut = state.cloud as? CloudPlace.SignedOut
    Column(
        modifier = modifier.fillMaxWidth().padding(dimens.space14),
        verticalArrangement = Arrangement.spacedBy(dimens.space10),
    ) {
        when {
            signedOut != null -> {
                CalmReason(stringResource(R.string.backup_drive_signed_out))
                if (signedOut.hasFailed) Reason(stringResource(SharedR.string.google_sign_in_failed))
                ProGoogleSignInButton(
                    signingIn = signedOut.isSigningIn,
                    enabled = true,
                    onClick = actions.onSignIn,
                )
            }
            state.need != null -> NeedStep(state.need, actions)
            else -> ProblemReason(stringResource(R.string.backup_drive_failed))
        }
    }
}

@Composable
private fun NeedStep(
    need: CloudNeed,
    actions: BackupTabsActions,
) {
    val (reason, button) =
        when (need) {
            CloudNeed.ONLINE_MODE -> R.string.backup_drive_paused to R.string.save_drive_open_sync
            CloudNeed.ACCESS -> R.string.backup_drive_access to R.string.save_drive_allow
            else -> R.string.backup_drive_offline to R.string.save_try_again
        }
    CalmReason(stringResource(reason))
    PlaceButton(
        text = stringResource(button),
        onClick = if (need == CloudNeed.ONLINE_MODE) actions.onOpenSync else actions.onAskDrive,
        isMain = false,
        enabled = true,
    )
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun BackupPlacesPreview() {
    ProExpenseTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BackupPlaces(previewBackupPage, BackupTabsActions())
            BackupPlaces(previewBackupPage.copy(cloud = CloudPlace.SignedOut()), BackupTabsActions())
            BackupPlaces(previewBackupPage.copy(cloud = CloudPlace.Unavailable), BackupTabsActions())
        }
    }
}
