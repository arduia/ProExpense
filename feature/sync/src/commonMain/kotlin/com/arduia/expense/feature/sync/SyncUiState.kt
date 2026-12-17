package com.arduia.expense.feature.sync

import com.arduia.expense.data.SyncAccountState
import com.arduia.expense.data.SyncFailureKind
import com.arduia.expense.data.SyncStatus

/** What the last attempt left on screen (REQ-SYNC-1 R8, R9): the previous result stays while a new sync runs. */
data class SyncResultSummary(
    val lastSuccessAtEpochMillis: Long?,
    val sent: Int,
    val received: Int,
    val firstSync: Boolean,
    val failure: SyncFailureKind?,
)

sealed interface SyncUiState {
    /** The stored state has not been read yet; shown as a blank screen, never as "Not connected". */
    data object Loading : SyncUiState

    data object NotConnected : SyncUiState

    data class Connected(
        val email: String,
        val autoEnabled: Boolean,
        val wifiOnly: Boolean,
        val syncing: Boolean,
        val result: SyncResultSummary,
        /** The master offline switch is on: sync is paused, nothing was disconnected. */
        val offline: Boolean = false,
    ) : SyncUiState
}

internal fun buildSyncUiState(
    account: SyncAccountState?,
    status: SyncStatus,
    syncing: Boolean,
    offline: Boolean = false,
): SyncUiState =
    when {
        account == null -> SyncUiState.Loading
        !account.isConnected -> SyncUiState.NotConnected
        else ->
            SyncUiState.Connected(
                email = account.connectedAccountEmail.orEmpty(),
                autoEnabled = status.autoEnabled,
                wifiOnly = status.wifiOnly,
                syncing = syncing,
                offline = offline,
                result =
                    SyncResultSummary(
                        lastSuccessAtEpochMillis = status.lastSuccessAtEpochMillis,
                        sent = status.lastSent,
                        received = status.lastReceived,
                        firstSync = status.lastWasFirstSync,
                        failure = status.lastFailure,
                    ),
            )
    }
