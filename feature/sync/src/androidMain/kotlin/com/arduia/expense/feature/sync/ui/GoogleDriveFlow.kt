package com.arduia.expense.feature.sync.ui

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.feature.sync.DriveDeclined
import com.arduia.expense.feature.sync.DrivePinController
import com.arduia.expense.feature.sync.DrivePinDone
import com.arduia.expense.feature.sync.DuplicateController
import com.arduia.expense.feature.sync.GoogleDriveController
import com.arduia.expense.feature.sync.GoogleDriveUiState
import com.arduia.expense.feature.sync.R
import com.arduia.expense.feature.sync.asksForPin
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.design.ProToastKind
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.koin.compose.koinInject

/** "More → Cloud sync": the choice before sign-in, the removal question and the toast around the screen. */
@Composable
fun GoogleDriveFlow(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    controller: GoogleDriveController = koinInject(),
    pin: DrivePinController = koinInject(),
    duplicates: DuplicateController = koinInject(),
    /** Asks for the app's own PIN first when there is one, then goes on. */
    confirm: (then: () -> Unit) -> Unit = { it() },
    onDeleteCopy: (isUnfinished: Boolean) -> Unit = {},
) {
    val state by controller.state.collectAsState()
    val cloud by controller.cloudStatus.collectAsState()
    val context = LocalContext.current
    var toast by remember { mutableStateOf<ProToastData?>(null) }
    var keepProfile by rememberSaveable { mutableStateOf(true) }
    var keepRecords by rememberSaveable { mutableStateOf(true) }
    var isRemoving by rememberSaveable { mutableStateOf(false) }
    var hasTried by rememberSaveable { mutableStateOf(false) }
    var isManagingPin by rememberSaveable { mutableStateOf(false) }
    var isChecking by rememberSaveable { mutableStateOf(false) }
    val lock = (state as? GoogleDriveUiState.SignedIn)?.lock
    val isSignedIn = state is GoogleDriveUiState.SignedIn

    var isPinDue by rememberSaveable { mutableStateOf(false) }
    val isPinNeeded = state.asksForPin && (state as? GoogleDriveUiState.SignedIn)?.isAsking == false
    // Once after each time records are turned on here; later the PIN row offers it.
    LaunchedEffect(isPinDue, isPinNeeded, isRemoving) {
        if (isPinDue && isPinNeeded && !isRemoving) {
            isPinDue = false
            pin.startEntry()
        }
    }

    LaunchedEffect(controller) {
        controller.declined.collect { toast = driveDeclinedToast(context, it) }
    }

    DuplicateHost(
        isOpen = isChecking && isSignedIn,
        controller = duplicates,
        onClose = { isChecking = false },
        modifier = modifier,
    ) {
        DrivePinHost(controller = pin) {
            GoogleDriveScreen(
                // An answer to a try made elsewhere or earlier is not shown here.
                state = if (hasTried) state else state.withoutProblem(),
                cloud = cloud,
                choice = DriveChoice(keepProfile, keepRecords),
                actions =
                    GoogleDriveActions(
                        onBack = {
                            controller.copyDeletionSeen()
                            onBack()
                        },
                        onProfile = { if (isSignedIn) controller.setProfile(it) else keepProfile = it },
                        onRecords = {
                            if (isSignedIn) {
                                isPinDue = it
                                controller.setRecords(it)
                            } else {
                                keepRecords = it
                            }
                        },
                        onSignIn = {
                            hasTried = true
                            isPinDue = keepRecords
                            controller.signIn(keepProfile, keepRecords)
                        },
                        onSyncNow = controller::syncNow,
                        onAllowAccess = controller::allowAccess,
                        onAuto = controller::setAuto,
                        onWifiOnly = controller::setWifiOnly,
                        onRemove = { isRemoving = true },
                        onPin = { if (lock?.hasPin == true) confirm { isManagingPin = true } else pin.startSetup() },
                        onEnterPin = pin::startEntry,
                        onCheck = { isChecking = true },
                        onOnline = { controller.setOffline(!it) },
                        onDeleteCopy = {
                            onDeleteCopy((state as? GoogleDriveUiState.SignedIn)?.isDeletionOpen == true)
                        },
                    ),
            )
            RemoveAccountDialog(
                visible = isRemoving && isSignedIn,
                onConfirm = {
                    isRemoving = false
                    hasTried = false
                    controller.remove()
                },
                onDismiss = { isRemoving = false },
            )
            ManagePin(
                isOpen = isManagingPin && lock?.hasPin == true,
                hint = lock?.hint,
                pin = pin,
                onClose = { isManagingPin = false },
            )
            ProToastHost(toast = toast, onDismiss = { toast = null })
        }
    }
}

/** The sheet for a PIN that is on, and the question before it is turned off. */
@Composable
private fun ManagePin(
    isOpen: Boolean,
    hint: String?,
    pin: DrivePinController,
    onClose: () -> Unit,
) {
    val answer by pin.answer.collectAsState()
    var isTurningOff by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(pin) {
        pin.done.collect { if (it == DrivePinDone.OFF) isTurningOff = false }
    }
    ProBottomSheetHost(visible = isOpen, title = stringResource(R.string.drive_pin_title), onClose = onClose) {
        DrivePinSheetContent(
            hint = hint,
            onChangePin = {
                onClose()
                pin.startSetup()
            },
            onChangeHint = {
                onClose()
                pin.startSetup(isHintOnly = true)
            },
            onTurnOff = {
                onClose()
                isTurningOff = true
            },
        )
    }
    DrivePinOffDialog(
        visible = isTurningOff,
        answer = answer,
        onConfirm = pin::turnOff,
        onDismiss = {
            isTurningOff = false
            pin.leaveQuestion()
        },
    )
}

private fun GoogleDriveUiState.withoutProblem(): GoogleDriveUiState =
    if (this is GoogleDriveUiState.SignedOut) copy(problem = null) else this

private val DriveDeclined.message: Int
    get() =
        when (this) {
            DriveDeclined.PROFILE -> R.string.drive_declined_profile
            DriveDeclined.RECORDS -> R.string.drive_declined_records
            DriveDeclined.BOTH -> R.string.drive_declined_both
        }

/** The toast for a permission that was not given; nothing is wrong, so it is a note (REQ-SYNC-2 R6). */
fun driveDeclinedToast(
    context: Context,
    declined: DriveDeclined,
): ProToastData = ProToastData(ProToastKind.Note, context.getString(declined.message))

@Composable
fun RemoveAccountDialog(
    visible: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    ProAlertDialog(
        visible = visible,
        icon = ProIconGlyph.User,
        iconTint = ProExpenseTheme.colors.danger,
        iconBackground = ProExpenseTheme.colors.dangerTint,
        title = stringResource(R.string.drive_remove_title),
        body = AnnotatedString(stringResource(R.string.drive_remove_body)),
        confirmLabel = stringResource(R.string.drive_remove_confirm),
        onConfirm = onConfirm,
        dismissLabel = stringResource(R.string.drive_remove_cancel),
        onDismiss = onDismiss,
        confirmVariant = ProButtonVariant.Danger,
        dismissOnBack = true,
    )
}

@Preview(
    name = "Google Drive — remove question",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun RemoveAccountPreview() {
    ProExpenseTheme {
        Box(Modifier.fillMaxSize()) { RemoveAccountDialog(visible = true, onConfirm = {}, onDismiss = {}) }
    }
}
