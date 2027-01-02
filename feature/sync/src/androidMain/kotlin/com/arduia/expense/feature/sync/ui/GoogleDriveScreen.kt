package com.arduia.expense.feature.sync.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.arduia.expense.data.GoogleSignInProblem
import com.arduia.expense.feature.sync.CloudStatus
import com.arduia.expense.feature.sync.DriveItem
import com.arduia.expense.feature.sync.DriveLine
import com.arduia.expense.feature.sync.GoogleDriveUiState
import com.arduia.expense.feature.sync.LastSync
import com.arduia.expense.feature.sync.LockInfo
import com.arduia.expense.feature.sync.R
import com.arduia.expense.feature.sync.RestoreProgress
import com.arduia.expense.feature.sync.settledCloudStatus
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonRing
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProGoogleSignInButton
import com.arduia.expense.ui.design.ProItemDivider
import com.arduia.expense.ui.design.ProMark
import com.arduia.expense.ui.design.ProMarkCard
import com.arduia.expense.ui.design.ProNoteBox
import com.arduia.expense.ui.design.ProStatePill
import com.arduia.expense.ui.design.ProSwitchItem
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.proToastFloor
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

class GoogleDriveActions(
    val onBack: () -> Unit = {},
    val onProfile: (Boolean) -> Unit = {},
    val onRecords: (Boolean) -> Unit = {},
    val onSignIn: () -> Unit = {},
    val onSyncNow: () -> Unit = {},
    val onAllowAccess: () -> Unit = {},
    val onAuto: (Boolean) -> Unit = {},
    val onWifiOnly: (Boolean) -> Unit = {},
    val onSignOut: () -> Unit = {},
    /** Add, or change, the Drive PIN. */
    val onPin: () -> Unit = {},
    val onEnterPin: () -> Unit = {},
    val onCheck: () -> Unit = {},
    val onOnline: (Boolean) -> Unit = {},
    val onDeleteCopy: () -> Unit = {},
)

/** What to keep, as chosen before the first sign-in; both by default (REQ-SYNC-2 R3). */
data class DriveChoice(
    val profile: Boolean = true,
    val records: Boolean = true,
) {
    val isAny: Boolean get() = profile || records
}

/** Stateless "More → Cloud sync": one account, what it keeps, and how that goes (REQ-SYNC-2, REQ-SYNC-3 R38). */
@Composable
fun GoogleDriveScreen(
    state: GoogleDriveUiState,
    cloud: CloudStatus,
    choice: DriveChoice,
    actions: GoogleDriveActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(ProExpenseTheme.colors.paper)
                .statusBarsPadding()
                .navigationBarsPadding(),
    ) {
        ProFlatHeader(title = stringResource(R.string.drive_title), onBack = actions.onBack)
        when (state) {
            GoogleDriveUiState.Unavailable, GoogleDriveUiState.Loading -> Unit
            is GoogleDriveUiState.SignedOut -> SignedOutBody(state, choice, actions, Modifier.weight(1f))
            is GoogleDriveUiState.SignedIn -> SignedInBody(state, cloud, actions, Modifier.weight(1f))
        }
    }
}

@Composable
private fun SignedOutBody(
    state: GoogleDriveUiState.SignedOut,
    choice: DriveChoice,
    actions: GoogleDriveActions,
    modifier: Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    val scroll = rememberScrollState()
    // With large text or on a small screen the message is below the visible part.
    LaunchedEffect(state.problem) {
        if (state.problem != null) {
            withFrameNanos { }
            scroll.animateScrollTo(scroll.maxValue)
        }
    }
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .verticalScroll(scroll)
                .padding(horizontal = dimens.screenPadding)
                .padding(top = dimens.space18),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(dimens.space20)) {
            Intro()
            Section(R.string.drive_section_choose, note = R.string.drive_folder_note) {
                DriveItemsCard(
                    profile = DriveItem(choice.profile, DriveLine.NONE),
                    records = DriveItem(choice.records, DriveLine.NONE),
                    onProfile = actions.onProfile,
                    onRecords = actions.onRecords,
                    enabled = !state.signingIn,
                )
            }
            ProCard(modifier = Modifier.fillMaxWidth(), padding = 0.dp) { OnlineModeRow(state.offline, actions) }
        }
        state.problem?.takeIf { !state.signingIn }?.let {
            ProNoteBox(
                text = stringResource(it.message),
                isCalm = it == GoogleSignInProblem.CLOSED,
                modifier = Modifier.padding(top = dimens.space18).testTag("drive-problem"),
            )
        }
    }
    BottomBar {
        ProGoogleSignInButton(signingIn = state.signingIn, enabled = choice.isAny, onClick = actions.onSignIn)
        Text(
            text = stringResource(if (choice.isAny) R.string.drive_before else R.string.drive_choose_one),
            style = ProExpenseTheme.typography.caption,
            color = ProExpenseTheme.colors.onSurfaceMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun Intro() {
    val colors = ProExpenseTheme.colors
    val typography = ProExpenseTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space8)) {
        Text(stringResource(R.string.drive_heading), style = typography.heroGreeting, color = colors.onSurface)
        Text(stringResource(R.string.drive_intro), style = typography.body, color = colors.onSurfaceVariant)
    }
}

@Composable
private fun AccountCard(
    state: GoogleDriveUiState.SignedIn,
    actions: GoogleDriveActions,
) {
    ProMarkCard(
        mark = ProMark.GoogleDrive,
        title = state.email,
        line = stringResource(R.string.drive_account_line),
        below = {
            ProItemDivider()
            OnlineModeRow(state.offline, actions)
        },
    ) {
        val status = if (state.isOnline) R.string.cloud_online else R.string.cloud_offline
        ProStatePill(stringResource(status), positive = state.isOnline, modifier = Modifier.testTag("cloud-status"))
    }
}

@Composable
private fun SignedInBody(
    state: GoogleDriveUiState.SignedIn,
    cloud: CloudStatus,
    actions: GoogleDriveActions,
    modifier: Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = dimens.screenPadding, vertical = dimens.space18),
        verticalArrangement = Arrangement.spacedBy(dimens.space18),
    ) {
        if (state.isCopyDeleted) {
            ProNoteBox(
                title = stringResource(R.string.drive_copy_gone_title),
                text = stringResource(R.string.drive_copy_gone_line),
                modifier = Modifier.testTag("drive-copy-gone"),
            )
        } else {
            CloudStatusCard(cloud, hasPin = state.lock?.hasPin == true)
        }
        AccountCard(state, actions)
        Section(R.string.drive_section_kept, note = if (state.isOn) null else R.string.drive_nothing_sent) {
            DriveItemsCard(
                profile = state.profile,
                records = state.records,
                onProfile = actions.onProfile,
                onRecords = actions.onRecords,
                signedIn = SignedInRecords(state, cloud),
                onPin = actions.onPin,
            )
        }
        if (state.toCheck > 0) {
            Section(R.string.drive_section_check) { ToCheckCard(state.toCheck, actions.onCheck) }
        }
        // A deletion that is not finished is offered although records are off by then.
        if (state.hasRecordSettings || state.isDeletionOpen) {
            Section(R.string.drive_section_records) {
                RecordSettingsCard(state, actions)
            }
        }
        ProTextAction(
            text = stringResource(R.string.drive_sign_out),
            onClick = actions.onSignOut,
            style = ProExpenseTheme.typography.bodySemiBold,
            color = ProExpenseTheme.colors.danger,
            modifier = Modifier.align(Alignment.CenterHorizontally).testTag("drive-sign-out"),
        )
    }
    // The bar in the card already says how it goes, and there is nothing to start.
    val isMoving = state.restore != null || state.updatePercent != null
    if (state.isOn && !isMoving) BottomBar { SyncButton(state, actions) }
}

/** Pauses every cloud feature at once; nothing is disconnected (REQ-SYNC-3 R38). */
@Composable
private fun OnlineModeRow(
    offline: Boolean,
    actions: GoogleDriveActions,
) {
    ProSwitchItem(
        title = stringResource(R.string.cloud_online_mode),
        subtitle = stringResource(if (offline) R.string.cloud_online_mode_off else R.string.cloud_online_mode_on),
        checked = !offline,
        onChange = actions.onOnline,
        modifier = Modifier.testTag("cloud-online"),
    )
}

@Composable
private fun Section(
    title: Int,
    note: Int? = null,
    content: @Composable () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val typography = ProExpenseTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space8)) {
        Text(
            text = stringResource(title).uppercase(),
            style = typography.eyebrow,
            color = colors.primaryText,
            modifier = Modifier.semantics { heading() },
        )
        content()
        note?.let { Text(stringResource(it), style = typography.caption, color = colors.onSurfaceMuted) }
    }
}

/** Always on screen, whatever the text size; toasts sit above it. */
@Composable
private fun BottomBar(content: @Composable () -> Unit) {
    val dimens = ProExpenseTheme.dimensions
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .proToastFloor()
                .padding(horizontal = dimens.screenPadding)
                .padding(top = dimens.space8, bottom = dimens.space24),
        verticalArrangement = Arrangement.spacedBy(dimens.space8),
    ) { content() }
}

@Composable
private fun SyncButton(
    state: GoogleDriveUiState.SignedIn,
    actions: GoogleDriveActions,
) {
    val isWorking = state.isWorking && !state.isAsking
    val isPinNeeded = state.pinNeeded && !state.isAsking
    val text =
        when {
            isWorking -> R.string.drive_line_syncing
            state.offline -> R.string.drive_paused_offline
            state.accessNeeded && !state.isAsking -> R.string.drive_allow_access
            isPinNeeded -> R.string.drive_enter_pin
            else -> R.string.drive_sync_now
        }
    ProButton(
        text = stringResource(text),
        onClick = {
            when {
                isWorking -> Unit
                state.accessNeeded -> actions.onAllowAccess()
                isPinNeeded -> actions.onEnterPin()
                else -> actions.onSyncNow()
            }
        },
        size = ProButtonSize.Lg,
        // Working is not faded: it is going on, not unavailable.
        enabled = !state.isAsking && (isWorking || !state.offline),
        leading = if (isWorking) ({ ProButtonRing() }) else null,
        maxLines = 2,
        fillMaxWidth = true,
        modifier = Modifier.testTag("drive-sync").semantics { if (isWorking) disabled() },
    )
}

private class DrivePreviewStates : PreviewParameterProvider<GoogleDriveUiState> {
    private val done = DriveItem(on = true, line = DriveLine.DONE)
    private val off = DriveItem(on = false, line = DriveLine.NONE)
    private val on =
        GoogleDriveUiState.SignedIn(
            email = "maya@example.com",
            profile = done,
            records = done,
            lastSync = LastSync(System.currentTimeMillis(), sent = 3, received = 2, isFirst = false),
            autoEnabled = true,
            lock = LockInfo(hasPin = false, hint = null),
        )

    private fun both(line: DriveLine) = on.copy(profile = DriveItem(true, line), records = DriveItem(true, line))

    override val values =
        sequenceOf(
            GoogleDriveUiState.Loading,
            GoogleDriveUiState.SignedOut(),
            GoogleDriveUiState.SignedOut(signingIn = true),
            GoogleDriveUiState.SignedOut(problem = GoogleSignInProblem.OFFLINE),
            GoogleDriveUiState.SignedOut(problem = GoogleSignInProblem.CLOSED),
            on,
            both(DriveLine.WORKING).copy(lastSync = null, autoEnabled = false),
            on.copy(records = off),
            on.copy(profile = off),
            on.copy(profile = off, records = off),
            on.copy(records = DriveItem(true, DriveLine.ASKING), hasRecordSettings = false),
            both(DriveLine.ACCESS_NEEDED).copy(accessNeeded = true),
            both(DriveLine.PAUSED).copy(offline = true),
            on.copy(records = DriveItem(true, DriveLine.NO_CONNECTION)),
            on.copy(records = DriveItem(true, DriveLine.REFUSED)),
            on.copy(records = DriveItem(true, DriveLine.NEWER_APP)),
            on.copy(records = DriveItem(true, DriveLine.UNREADABLE)),
            on.copy(lock = LockInfo(hasPin = true, hint = null)),
            on.copy(records = DriveItem(true, DriveLine.PIN_NEEDED), lock = null, pinNeeded = true),
            on.copy(records = DriveItem(true, DriveLine.NO_CONNECTION), lock = null, pinNeeded = true),
            GoogleDriveUiState.SignedOut(offline = true),
            on.copy(
                records = DriveItem(true, DriveLine.WORKING),
                restore = RestoreProgress(listOf("2026-12", "2026-11", "2026-10"), total = 12),
            ),
            on.copy(records = DriveItem(true, DriveLine.WORKING), updatePercent = 60, lock = null),
            on.copy(damagedFiles = 1),
            on.copy(toCheck = 1),
            on.copy(toCheck = 3),
            on.copy(records = off, isCopyDeleted = true),
            on.copy(records = off, isDeletionOpen = true),
        )
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun GoogleDriveScreenPreview(
    @PreviewParameter(DrivePreviewStates::class) state: GoogleDriveUiState,
) {
    ProExpenseTheme { Box { GoogleDriveScreen(state, settledCloudStatus(state), DriveChoice(), GoogleDriveActions()) } }
}

@Preview(
    name = "Google Drive — nothing chosen (dark)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun GoogleDriveNothingChosenPreview() {
    ProExpenseTheme(darkTheme = true) {
        val nothing = DriveChoice(profile = false, records = false)
        val signedOut = GoogleDriveUiState.SignedOut()
        GoogleDriveScreen(signedOut, settledCloudStatus(signedOut), nothing, GoogleDriveActions())
    }
}
