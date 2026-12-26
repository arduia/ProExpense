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
import com.arduia.expense.feature.sync.GoogleDriveController
import com.arduia.expense.feature.sync.GoogleDriveUiState
import com.arduia.expense.feature.sync.R
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.design.ProToastKind
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.koin.compose.koinInject

/** "More → Google Drive": the choice before sign-in, the removal question and the toast around the screen. */
@Composable
fun GoogleDriveFlow(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    controller: GoogleDriveController = koinInject(),
) {
    val state by controller.state.collectAsState()
    val context = LocalContext.current
    var toast by remember { mutableStateOf<ProToastData?>(null) }
    var keepProfile by rememberSaveable { mutableStateOf(true) }
    var keepRecords by rememberSaveable { mutableStateOf(true) }
    var isRemoving by rememberSaveable { mutableStateOf(false) }
    var hasTried by rememberSaveable { mutableStateOf(false) }
    val isSignedIn = state is GoogleDriveUiState.SignedIn

    LaunchedEffect(controller) {
        controller.declined.collect { toast = driveDeclinedToast(context, it) }
    }

    Box(modifier = modifier.fillMaxSize()) {
        GoogleDriveScreen(
            // An answer to a try made elsewhere or earlier is not shown here.
            state = if (hasTried) state else state.withoutProblem(),
            choice = DriveChoice(keepProfile, keepRecords),
            actions =
                GoogleDriveActions(
                    onBack = onBack,
                    onProfile = { if (isSignedIn) controller.setProfile(it) else keepProfile = it },
                    onRecords = { if (isSignedIn) controller.setRecords(it) else keepRecords = it },
                    onSignIn = {
                        hasTried = true
                        controller.signIn(keepProfile, keepRecords)
                    },
                    onSyncNow = controller::syncNow,
                    onAllowAccess = controller::allowAccess,
                    onAuto = controller::setAuto,
                    onWifiOnly = controller::setWifiOnly,
                    onRemove = { isRemoving = true },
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
        ProToastHost(toast = toast, onDismiss = { toast = null })
    }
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
