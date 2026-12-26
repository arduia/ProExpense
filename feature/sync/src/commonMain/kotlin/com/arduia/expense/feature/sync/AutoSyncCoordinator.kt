package com.arduia.expense.feature.sync

import com.arduia.expense.data.ConnectivityModeRepository
import com.arduia.expense.data.SyncDataRepository
import com.arduia.expense.data.SyncStatusRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/**
 * REQ-SYNC-1 R13: while automatic sync and records are on, a local change queues one sync
 * and opening the app queues one when the last success is older than an hour. Changes made by a
 * sync itself (merge applying Drive records) are ignored.
 */
class AutoSyncCoordinator(
    private val scope: CoroutineScope,
    private val data: SyncDataRepository,
    private val status: SyncStatusRepository,
    private val isOn: suspend () -> Boolean,
    private val engine: SyncEngine,
    private val control: AutoSyncControl,
    private val connectivity: ConnectivityModeRepository,
    private val now: () -> Long,
) {
    fun start() {
        scope.launch { status.status.value.let { control.apply(it.autoEnabled && isOn(), it.wifiOnly) } }
        data
            .observeChangeToken()
            .drop(1)
            .onEach {
                if (engine.phase.value != SyncPhase.Running) queueIfEnabled()
            }.launchIn(scope)
        connectivity.offline
            .drop(1)
            .onEach { offline -> if (!offline) queueIfEnabled() }
            .launchIn(scope)
    }

    suspend fun onAppOpen() {
        val st = status.status.value
        val last = st.lastSuccessAtEpochMillis
        if (last == null || now() - last > STALE_AFTER_MILLIS) queueIfEnabled()
    }

    private suspend fun queueIfEnabled() {
        if (connectivity.offline.value) return
        val st = status.status.value
        if (st.autoEnabled && isOn()) control.scheduleSoon(st.wifiOnly)
    }

    private companion object {
        const val STALE_AFTER_MILLIS = 60 * 60 * 1000L
    }
}
