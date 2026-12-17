package com.arduia.expense.feature.sync

import com.arduia.expense.data.ConnectivityModeRepository
import com.arduia.expense.data.SyncAccountRepository
import com.arduia.expense.data.SyncDataRepository
import com.arduia.expense.data.SyncStatusRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

/**
 * REQ-SYNC-1 R13: while automatic sync is on and Drive is connected, a local change queues one sync
 * and opening the app queues one when the last success is older than an hour. Changes made by a
 * sync itself (merge applying Drive records) are ignored.
 */
class AutoSyncCoordinator(
    private val scope: CoroutineScope,
    private val data: SyncDataRepository,
    private val status: SyncStatusRepository,
    private val account: SyncAccountRepository,
    private val engine: SyncEngine,
    private val control: AutoSyncControl,
    private val connectivity: ConnectivityModeRepository,
    private val now: () -> Long,
) {
    fun start() {
        status.status.value.let { control.apply(it.autoEnabled, it.wifiOnly) }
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
        val connected = (account.getState() as? com.arduia.expense.data.Result.Success)?.data?.isConnected == true
        if (st.autoEnabled && connected) control.scheduleSoon(st.wifiOnly)
    }

    private companion object {
        const val STALE_AFTER_MILLIS = 60 * 60 * 1000L
    }
}
