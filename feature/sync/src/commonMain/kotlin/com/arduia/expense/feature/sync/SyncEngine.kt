package com.arduia.expense.feature.sync

import com.arduia.expense.data.ConnectivityModeRepository
import com.arduia.expense.data.MergeReport
import com.arduia.expense.data.Result
import com.arduia.expense.data.SyncDataRepository
import com.arduia.expense.data.SyncFailureKind
import com.arduia.expense.data.SyncStatusRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

enum class SyncTrigger { MANUAL, AUTO }

sealed interface SyncPhase {
    data object Idle : SyncPhase

    data object Running : SyncPhase
}

sealed interface SyncOutcome {
    data class Done(
        val sent: Int,
        val received: Int,
    ) : SyncOutcome

    data class Failed(
        val kind: SyncFailureKind,
    ) : SyncOutcome

    /** Records are off, the app is offline, or another sync is running; also a sync that was stopped. */
    data object Skipped : SyncOutcome
}

/**
 * REQ-SYNC-1: one sync = pull the Drive copy, merge it per record, then upload only the files whose
 * text changed, `format.json` last. A newer remote format stops the run before anything changes (R6).
 * Nothing runs unless records are on (REQ-SYNC-2 R10); [remote] is opened anew for every run.
 */
class SyncEngine(
    private val remote: () -> DriveRemoteDataSource,
    private val data: SyncDataRepository,
    private val status: SyncStatusRepository,
    private val isOn: suspend () -> Boolean,
    private val connectivity: ConnectivityModeRepository,
    private val now: () -> Long,
) {
    private val lock = Mutex()
    private val mutablePhase = MutableStateFlow<SyncPhase>(SyncPhase.Idle)
    val phase: StateFlow<SyncPhase> = mutablePhase.asStateFlow()

    private val running = MutableStateFlow<Deferred<SyncOutcome>?>(null)

    suspend fun sync(): SyncOutcome {
        // Master offline switch: nothing starts, nothing is recorded as a failure.
        val mayStart = !connectivity.offline.value && isOn()
        if (!mayStart || !lock.tryLock()) return SyncOutcome.Skipped
        return try {
            mutablePhase.value = SyncPhase.Running
            stoppable().also(::record)
        } finally {
            running.value = null
            mutablePhase.value = SyncPhase.Idle
            lock.unlock()
        }
    }

    /** Ends a running sync and waits for it. Call it after records were turned off, so none starts again. */
    suspend fun stop() {
        running.value?.cancel()
        lock.withLock { }
    }

    private suspend fun stoppable(): SyncOutcome =
        coroutineScope {
            val run = async(start = CoroutineStart.LAZY) { run(remote()) }
            running.value = run
            // Asked again: stop() may have come before there was a run to cancel.
            if (!isOn()) run.cancel()
            try {
                run.await()
            } catch (_: CancellationException) {
                ensureActive()
                SyncOutcome.Skipped
            }
        }

    private fun record(outcome: SyncOutcome) {
        when (outcome) {
            is SyncOutcome.Done -> status.recordSuccess(outcome.sent, outcome.received, now())
            is SyncOutcome.Failed -> status.recordFailure(outcome.kind, now())
            SyncOutcome.Skipped -> Unit
        }
    }

    private suspend fun run(remote: DriveRemoteDataSource): SyncOutcome {
        val remoteFiles =
            when (val listed = remote.listFiles()) {
                is Result.Error -> return SyncOutcome.Failed(listed.kind())
                is Result.Success -> listed.data.associateBy { it.name }
            }
        val version = remoteFiles[FORMAT_FILE]?.let { readVersion(remote, it) } ?: 1
        if (version == UNREADABLE_VERSION) return SyncOutcome.Failed(SyncFailureKind.UNREADABLE)
        if (version > FORMAT_VERSION) return SyncOutcome.Failed(SyncFailureKind.NEWER_VERSION)

        val remoteText = mutableMapOf<String, String>()
        for ((name, file) in remoteFiles) {
            if (!name.endsWith(".csv")) continue
            when (val bytes = remote.download(file.id)) {
                is Result.Error -> return SyncOutcome.Failed(bytes.kind())
                is Result.Success -> remoteText[name] = bytes.data.decodeToString()
            }
        }
        val report =
            when (val merged = mergeWhole(remoteText)) {
                is Result.Error -> return SyncOutcome.Failed(SyncFailureKind.UNREADABLE)
                is Result.Success -> merged.data
            }
        val local =
            when (val exported = data.exportFiles()) {
                is Result.Error -> return SyncOutcome.Failed(SyncFailureKind.UNREADABLE)
                is Result.Success -> exported.data
            }
        for ((name, text) in local) {
            if (remoteText[name] == text) continue
            val sent = remote.upload(name, remoteFiles[name]?.id, text.encodeToByteArray())
            if (sent is Result.Error) return SyncOutcome.Failed(sent.kind())
        }
        if (version != FORMAT_VERSION) {
            val sent = remote.upload(FORMAT_FILE, remoteFiles[FORMAT_FILE]?.id, FORMAT_JSON.encodeToByteArray())
            if (sent is Result.Error) return SyncOutcome.Failed(sent.kind())
        }
        return SyncOutcome.Done(sent = report.toSend, received = report.received)
    }

    /** Rows are applied one by one, so a stop waits until all of them are in. */
    private suspend fun mergeWhole(files: Map<String, String>): Result<MergeReport> {
        val merged = withContext(NonCancellable) { data.mergeRemote(files) }
        currentCoroutineContext().ensureActive()
        return merged
    }

    private suspend fun readVersion(
        remote: DriveRemoteDataSource,
        file: RemoteFile,
    ): Int =
        when (val bytes = remote.download(file.id)) {
            is Result.Error -> UNREADABLE_VERSION
            is Result.Success ->
                VERSION_PATTERN
                    .find(bytes.data.decodeToString())
                    ?.groupValues
                    ?.get(1)
                    ?.toIntOrNull() ?: UNREADABLE_VERSION
        }

    private fun Result.Error.kind(): SyncFailureKind =
        when (cause) {
            is DriveOfflineException -> SyncFailureKind.OFFLINE
            is DriveAccessNeededException -> SyncFailureKind.ACCESS_NEEDED
            else -> SyncFailureKind.DRIVE_ERROR
        }

    companion object {
        const val FORMAT_FILE = "format.json"
        const val FORMAT_VERSION = 3
        private const val FORMAT_JSON = "{\"version\":$FORMAT_VERSION}"
        private const val UNREADABLE_VERSION = -1
        private val VERSION_PATTERN = Regex("\"version\"\\s*:\\s*(\\d+)")
    }
}
