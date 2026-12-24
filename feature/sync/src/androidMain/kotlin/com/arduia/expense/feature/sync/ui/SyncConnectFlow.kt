package com.arduia.expense.feature.sync.ui

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import com.arduia.expense.data.Result
import com.arduia.expense.data.SyncFailureKind
import com.arduia.expense.feature.sync.DriveAuthManager
import com.arduia.expense.feature.sync.DriveAuthManagerImpl
import com.arduia.expense.feature.sync.R
import com.arduia.expense.feature.sync.SyncController
import com.arduia.expense.feature.sync.SyncUiState
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.design.ProToastKind
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.koin.compose.koinInject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "SyncConnectFlow"

/** Stateful entry for "More → Google Drive Sync" (REQ-SYNC-1): wires [SyncController] to the screen. */
@Composable
fun SyncConnectFlow(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    controller: SyncController = koinInject(),
    authManager: DriveAuthManager = koinInject(),
) {
    val context = LocalContext.current
    val state by controller.state.collectAsState()
    var toast by remember { mutableStateOf<ProToastData?>(null) }
    var showDisconnectConfirm by remember { mutableStateOf(false) }
    var isConnecting by remember { mutableStateOf(false) }
    val connectErrorMessage = stringResource(R.string.sync_connect_error)

    LaunchedEffect(Unit) { controller.refresh() }

    Box(modifier = modifier.fillMaxSize()) {
        MoreSyncScreen(
            state = state,
            lastSyncedLabel = (state as? SyncUiState.Connected)?.lastLabel(),
            onConnect = {
                if (!isConnecting) {
                    // Credential Manager needs a foreground Activity, which only this screen can supply.
                    (authManager as? DriveAuthManagerImpl)?.activity = context as? ComponentActivity
                    isConnecting = true
                    controller.connect { result ->
                        isConnecting = false
                        if (result is Result.Error && result.message != DriveAuthManager.SIGN_IN_CANCELLED_MESSAGE) {
                            Log.w(TAG, "connect failed: ${result.message}")
                            toast = ProToastData(ProToastKind.Problem, connectErrorMessage)
                        }
                    }
                }
            },
            onSyncNow = controller::syncNow,
            onDisconnect = { showDisconnectConfirm = true },
            onAutoChange = controller::setAuto,
            onWifiOnlyChange = controller::setWifiOnly,
            onBack = onBack,
            isConnecting = isConnecting,
        )

        ProAlertDialog(
            visible = showDisconnectConfirm,
            icon = ProIconGlyph.Close,
            iconTint = ProExpenseTheme.colors.danger,
            iconBackground = ProExpenseTheme.colors.dangerTint,
            title = stringResource(R.string.sync_disconnect_confirm_title),
            body = AnnotatedString(stringResource(R.string.sync_disconnect_confirm_body)),
            confirmLabel = stringResource(R.string.sync_disconnect_confirm_action),
            onConfirm = {
                showDisconnectConfirm = false
                controller.disconnect()
            },
            dismissLabel = stringResource(R.string.sync_disconnect_confirm_cancel),
            onDismiss = { showDisconnectConfirm = false },
            confirmVariant = ProButtonVariant.Danger,
        )

        ProToastHost(toast = toast, onDismiss = { toast = null })
    }
}

@Composable
private fun SyncUiState.Connected.lastLabel(): String? {
    val at = result.lastSuccessAtEpochMillis
    return when {
        at == null -> stringResource(R.string.sync_status_never_synced)
        result.failure != null -> stringResource(R.string.sync_status_last_successful, formatSyncTime(at))
        else -> stringResource(R.string.sync_status_last_synced, formatSyncTime(at))
    }
}

private fun formatSyncTime(epochMillis: Long): String = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(epochMillis))

@androidx.compose.ui.tooling.preview.Preview(
    name = "Sync connect flow",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun SyncConnectFlowPreview() {
    ProExpenseTheme {
        SyncConnectFlow(onBack = {})
    }
}

/** The More row's one-line state (REQ-SYNC-1 R9): connection, running, paused or needs reconnecting. */
@Composable
fun syncRowSummary(state: SyncUiState): String =
    when {
        state !is SyncUiState.Connected -> stringResource(R.string.more_sync_not_connected)
        state.syncing -> stringResource(R.string.more_sync_syncing)
        state.result.failure == SyncFailureKind.SIGN_IN_EXPIRED -> stringResource(R.string.more_sync_failed)
        state.result.failure != null -> stringResource(R.string.more_sync_paused)
        state.result.lastSuccessAtEpochMillis != null ->
            stringResource(R.string.more_sync_synced, formatSyncTime(state.result.lastSuccessAtEpochMillis))
        else -> stringResource(R.string.more_sync_connected_as, state.email)
    }
