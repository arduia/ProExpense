package com.arduia.expense.feature.sync

import com.arduia.expense.data.ConnectivityModeRepository
import com.arduia.expense.data.SyncFailureKind
import com.arduia.expense.data.SyncStatusRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class SyncTrigger { MANUAL, AUTO }

sealed interface SyncPhase {
    data object Idle : SyncPhase

    data class Running(
        /** The copy is being brought to this phone for the first time. */
        val restore: RestoreProgress? = null,
        /** The copy is being moved to the encrypted files (REQ-SYNC-3 R20). */
        val updatePercent: Int? = null,
    ) : SyncPhase
}

sealed interface SyncOutcome {
    data class Done(
        val sent: Int,
        val received: Int,
        /** Files that could not be used; everything else was synced. */
        val damaged: Int = 0,
    ) : SyncOutcome

    data class Failed(
        val kind: SyncFailureKind,
    ) : SyncOutcome

    /** Records are off, the app is offline, or another sync is running; also a sync that was stopped. */
    data object Skipped : SyncOutcome

    /** The user has not said yet what happens to the records that were here before the sign-in. */
    data object Unanswered : SyncOutcome
}

/** With WorkManager's growing waits from half a minute to about two hours; then the next change or start sends it. */
private const val MAX_RETRIES = 8

/** Whether an automatic sync is worth another try: only the connection or Google may be better by themselves. */
internal fun SyncOutcome.isWorthARetry(triesBefore: Int): Boolean {
    val mayPass = setOf(SyncFailureKind.OFFLINE, SyncFailureKind.DRIVE_ERROR)
    return this is SyncOutcome.Failed && kind in mayPass && triesBefore < MAX_RETRIES
}

/** Whether records are kept in Drive. The sync itself turns it off when another phone deleted the copy. */
fun interface RecordsSwitch {
    suspend fun isOn(): Boolean

    suspend fun turnOff() = Unit
}

/**
 * Runs one sync at a time (REQ-SYNC-3); [SyncRun] is the sync itself. Nothing runs unless records are on
 * (REQ-SYNC-2 R10); [remote] is opened anew for every run.
 */
class SyncEngine(
    private val remote: () -> DriveRemoteDataSource,
    private val parts: SyncParts,
    private val status: SyncStatusRepository,
    private val records: RecordsSwitch,
    private val connectivity: ConnectivityModeRepository,
    private val account: AccountGate = AccountGate.Open,
    private val now: () -> Long,
) {
    private val lock = Mutex()
    private val mutablePhase = MutableStateFlow<SyncPhase>(SyncPhase.Idle)
    val phase: StateFlow<SyncPhase> = mutablePhase.asStateFlow()

    private suspend fun isOn() = records.isOn()

    private val mutableEnded = MutableStateFlow(0)

    /** Syncs that have ended since the app started; counted before [phase] is idle again. */
    val ended: StateFlow<Int> = mutableEnded.asStateFlow()

    private val running = MutableStateFlow<Deferred<SyncOutcome>?>(null)

    suspend fun sync(): SyncOutcome {
        // Master offline switch: nothing starts, nothing is recorded as a failure.
        val mayStart = !connectivity.offline.value && isOn()
        if (!mayStart || !lock.tryLock()) return SyncOutcome.Skipped
        return try {
            mutablePhase.value = SyncPhase.Running()
            stoppable().also(::record)
        } finally {
            running.value = null
            mutableEnded.value++
            mutablePhase.value = SyncPhase.Idle
            lock.unlock()
        }
    }

    /** Like [sync], after one that already runs: that one may have begun before the latest change. */
    suspend fun syncNext(): SyncOutcome {
        while (true) {
            lock.withLock { }
            val outcome = sync()
            val isInTheWay = outcome == SyncOutcome.Skipped && !connectivity.offline.value && isOn()
            if (!isInTheWay) return outcome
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
            is SyncOutcome.Done -> status.recordSuccess(outcome.sent, outcome.received, now(), outcome.damaged)
            is SyncOutcome.Failed -> status.recordFailure(outcome.kind, now())
            SyncOutcome.Skipped, SyncOutcome.Unanswered -> Unit
        }
    }

    /** The entries stay here; the key and the files are of a copy that is gone (REQ-MORE-5 R16). */
    private suspend fun leaveDeletedCopy() {
        records.turnOff()
        parts.keys.forget()
        parts.rows.forgetFiles()
    }

    private suspend fun run(remote: DriveRemoteDataSource): SyncOutcome =
        try {
            if (account.mayGoOn(remote)) {
                val result = SyncRun(remote, parts) { mutablePhase.value = it }.run()
                account.keep(remote, result.hasAccountNews)
                SyncOutcome.Done(result.sent, result.received, result.damaged)
            } else {
                SyncOutcome.Unanswered
            }
        } catch (e: SyncStopped) {
            if (e.kind == SyncFailureKind.COPY_DELETED) leaveDeletedCopy()
            SyncOutcome.Failed(e.kind)
        }
}
