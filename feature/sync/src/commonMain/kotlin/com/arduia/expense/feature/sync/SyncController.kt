package com.arduia.expense.feature.sync

import com.arduia.expense.data.ConnectivityModeRepository
import com.arduia.expense.data.Result
import com.arduia.expense.data.SyncAccountRepository
import com.arduia.expense.data.SyncStatusRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Platform seam for the automatic sync (REQ-SYNC-1 R13): schedules or cancels the background work. */
interface AutoSyncControl {
    fun apply(
        autoEnabled: Boolean,
        wifiOnly: Boolean,
    )

    /** Queues one automatic sync after a short delay; a newer request replaces a pending one. */
    fun scheduleSoon(wifiOnly: Boolean)
}

/**
 * Owns the sync screen's state and actions. The stored account is read once (the state is
 * [SyncUiState.Loading] until then) and a running sync keeps the previous result on screen.
 */
class SyncController(
    private val scope: CoroutineScope,
    private val account: SyncAccountRepository,
    private val status: SyncStatusRepository,
    private val engine: SyncEngine,
    private val connectDrive: ConnectDriveAccountUseCase,
    private val disconnectDrive: DisconnectDriveAccountUseCase,
    private val autoControl: AutoSyncControl,
    private val connectivity: ConnectivityModeRepository,
) {
    private val stored = MutableStateFlow<com.arduia.expense.data.SyncAccountState?>(null)

    val state: StateFlow<SyncUiState> =
        combine(stored, status.status, engine.phase, connectivity.offline) { acct, st, phase, offline ->
            buildSyncUiState(acct, st, phase == SyncPhase.Running, offline)
        }.stateIn(scope, SharingStarted.Eagerly, SyncUiState.Loading)

    init {
        refresh()
    }

    fun refresh() {
        scope.launch {
            (account.getState() as? Result.Success)?.let { stored.value = it.data }
        }
    }

    fun connect(onResult: (Result<Unit>) -> Unit = {}) {
        scope.launch {
            val result = connectDrive()
            refresh()
            onResult(result)
        }
    }

    fun syncNow() {
        scope.launch { engine.sync() }
    }

    fun setAuto(enabled: Boolean) {
        status.setAuto(enabled)
        autoControl.apply(enabled, status.status.value.wifiOnly)
    }

    fun setWifiOnly(wifiOnly: Boolean) {
        status.setWifiOnly(wifiOnly)
        autoControl.apply(status.status.value.autoEnabled, wifiOnly)
    }

    fun disconnect() {
        scope.launch {
            status.setAuto(false)
            autoControl.apply(false, true)
            disconnectDrive()
            status.reset()
            refresh()
        }
    }
}
