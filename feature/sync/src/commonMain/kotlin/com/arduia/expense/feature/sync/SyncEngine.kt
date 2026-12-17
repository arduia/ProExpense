package com.arduia.expense.feature.sync

import com.arduia.expense.data.ConnectivityModeRepository
import com.arduia.expense.data.Result
import com.arduia.expense.data.SyncAccountRepository
import com.arduia.expense.data.SyncDataRepository
import com.arduia.expense.data.SyncFailureKind
import com.arduia.expense.data.SyncStatusRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex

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

    /** Another sync was already running; nothing was started. */
    data object Skipped : SyncOutcome
}

/**
 * REQ-SYNC-1: one sync = pull the Drive copy, merge it per record, then upload only the files whose
 * text changed, `format.json` last. A newer remote format stops the run before anything changes (R6).
 */
class SyncEngine(
    private val remote: DriveRemoteDataSource,
    private val data: SyncDataRepository,
    private val status: SyncStatusRepository,
    private val account: SyncAccountRepository,
    private val connectivity: ConnectivityModeRepository,
    private val now: () -> Long,
) {
    private val lock = Mutex()
    private val mutablePhase = MutableStateFlow<SyncPhase>(SyncPhase.Idle)
    val phase: StateFlow<SyncPhase> = mutablePhase.asStateFlow()

    suspend fun sync(): SyncOutcome {
        // Master offline switch: nothing starts, nothing is recorded as a failure.
        if (connectivity.offline.value) return SyncOutcome.Skipped
        if (!lock.tryLock()) return SyncOutcome.Skipped
        mutablePhase.value = SyncPhase.Running
        return try {
            val outcome = run()
            when (outcome) {
                is SyncOutcome.Done -> {
                    status.recordSuccess(outcome.sent, outcome.received, now())
                    account.setLastSyncAt(now())
                }
                is SyncOutcome.Failed -> status.recordFailure(outcome.kind, now())
                SyncOutcome.Skipped -> Unit
            }
            outcome
        } finally {
            mutablePhase.value = SyncPhase.Idle
            lock.unlock()
        }
    }

    private suspend fun run(): SyncOutcome {
        val remoteFiles =
            when (val listed = remote.listFiles()) {
                is Result.Error -> return SyncOutcome.Failed(listed.kind())
                is Result.Success -> listed.data.associateBy { it.name }
            }
        val version = remoteFiles[FORMAT_FILE]?.let { readVersion(it) } ?: 1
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
            when (val merged = data.mergeRemote(remoteText)) {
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

    private suspend fun readVersion(file: RemoteFile): Int =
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
            is DriveSignInExpiredException -> SyncFailureKind.SIGN_IN_EXPIRED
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
