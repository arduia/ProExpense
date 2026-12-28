package com.arduia.expense.feature.sync

import com.arduia.expense.data.ConnectivityModeRepository
import com.arduia.expense.data.SyncRowRepository
import com.arduia.expense.data.SyncStatusRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/**
 * REQ-SYNC-1 R13, REQ-SYNC-3 R44: while automatic sync and records are on, a local change queues one sync, and so
 * do opening the app and changing the switches while something is not sent yet. Opening the app also queues one
 * when the last success is older than an hour. Changes made by a sync itself (merge applying Drive records) are
 * ignored; one the user makes while it runs is sent after it.
 */
class AutoSyncCoordinator(
    private val scope: CoroutineScope,
    private val rows: SyncRowRepository,
    private val status: SyncStatusRepository,
    private val isOn: suspend () -> Boolean,
    private val engine: SyncEngine,
    private val control: AutoSyncControl,
    private val connectivity: ConnectivityModeRepository,
    private val now: () -> Long,
) {
    fun start() {
        scope.launch { status.status.value.let { control.apply(it.autoEnabled && isOn(), it.wifiOnly) } }
        rows
            .observeChanges()
            .drop(1)
            .onEach { if (!isRunning()) queueIfEnabled() }
            .launchIn(scope)
        engine.phase
            .map { it != SyncPhase.Idle }
            .distinctUntilChanged()
            .drop(1)
            .onEach { isRunning -> if (!isRunning) queueWhatCameMeanwhile() }
            .launchIn(scope)
        status.status
            .map { it.autoEnabled to it.wifiOnly }
            .distinctUntilChanged()
            .drop(1)
            .onEach { if (!isRunning()) queueWhatWaits() }
            .launchIn(scope)
        connectivity.offline
            .drop(1)
            .onEach { offline -> if (!offline) queueIfEnabled() }
            .launchIn(scope)
    }

    suspend fun onAppOpen() {
        val st = status.status.value
        val last = st.lastSuccessAtEpochMillis
        if (last == null || now() - last > STALE_AFTER_MILLIS) queueIfEnabled() else queueWhatWaits()
    }

    private fun isRunning() = engine.phase.value != SyncPhase.Idle

    private suspend fun queueWhatCameMeanwhile() {
        // After a failure the next change or the next start of the app tries again.
        val hasFailed = status.status.value.lastFailure != null
        if (!hasFailed) queueWhatWaits()
    }

    private suspend fun queueWhatWaits() {
        if (status.status.value.autoEnabled && isOn() && rows.hasSomethingToSend()) queueIfEnabled()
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
