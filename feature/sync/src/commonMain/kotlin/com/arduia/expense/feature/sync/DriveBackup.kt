package com.arduia.expense.feature.sync

import com.arduia.expense.data.CloudBackup
import com.arduia.expense.data.CloudDeletion
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.CloudPlace
import com.arduia.expense.data.CloudSave
import com.arduia.expense.data.GoogleSignInProblem
import com.arduia.expense.data.SyncFailureKind
import com.arduia.expense.feature.sync.profile.DriveAccessResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapLatest

/**
 * Google Drive as the backup before something is removed (REQ-MORE-5 R5, R15, R21). Saving and deleting run in the
 * app's own [scope], so leaving the screen does not leave them half done.
 */
class DriveBackup(
    private val scope: CoroutineScope,
    private val controller: GoogleDriveController,
    private val connection: DriveConnection,
    private val records: RecordSync,
    private val remote: () -> DriveRemoteDataSource,
) : CloudBackup {
    private val rows = records.parts.rows

    @OptIn(ExperimentalCoroutinesApi::class)
    override val place: Flow<CloudPlace> =
        combine(controller.state, connection.online, rows.observeChanges(), ::Triple)
            .mapLatest { (state, isOnline) -> placeOf(state, isOnline) }
            .distinctUntilChanged()

    private suspend fun placeOf(
        state: GoogleDriveUiState,
        isOnline: Boolean,
    ): CloudPlace =
        when (state) {
            GoogleDriveUiState.Unavailable -> CloudPlace.Unavailable
            GoogleDriveUiState.Loading -> CloudPlace.Loading
            is GoogleDriveUiState.SignedOut ->
                CloudPlace.SignedOut(
                    isSigningIn = state.signingIn,
                    need = connectionNeed(state.offline, isOnline),
                    hasFailed = state.problem != null && state.problem != GoogleSignInProblem.CLOSED,
                )
            is GoogleDriveUiState.SignedIn -> {
                val need = connectionNeed(state.offline, isOnline) ?: state.recordsNeed()
                CloudPlace.SignedIn(
                    email = state.email,
                    need = need,
                    waiting = if (need == null) waiting() else 0,
                    hasCopyPin = state.lock?.hasPin == true,
                    isProfileKept = state.profile.line == DriveLine.DONE,
                )
            }
        }

    private fun connectionNeed(
        isPaused: Boolean,
        isOnline: Boolean,
    ): CloudNeed? =
        when {
            isPaused -> CloudNeed.ONLINE_MODE
            !isOnline -> CloudNeed.CONNECTION
            else -> null
        }

    private fun GoogleDriveUiState.SignedIn.recordsNeed(): CloudNeed? =
        when {
            !records.on -> CloudNeed.RECORDS
            accessNeeded -> CloudNeed.ACCESS
            pinNeeded -> CloudNeed.COPY_PIN
            records.line == DriveLine.NEWER_APP -> CloudNeed.APP_UPDATE
            else -> null
        }

    private suspend fun waiting(): Int = rows.segmentsToSend().sumOf { rows.read(it).changes }

    override suspend fun signIn(keepRecords: Boolean) =
        controller.signIn(
            keepProfile = false,
            keepRecords = keepRecords,
            fill = false,
            onRefused = {},
        )

    override suspend fun saveNow(): CloudSave = scope.async { save() }.await()

    /** Drive cannot be reached at all; the user can change it. */
    internal suspend fun connectionNeed(): CloudNeed? {
        connection.ready()
        val state = controller.state.value as? GoogleDriveUiState.SignedIn
        return connectionNeed(state?.offline == true, connection.online.value)
    }

    private suspend fun save(): CloudSave {
        val need = connectionNeed()
        val state = controller.state.value as? GoogleDriveUiState.SignedIn
        if (need != null) return CloudSave.NotPossible(need)
        var isRefused = state == null
        // Also asks Google's permission; the sync in it is the one that brings an earlier copy here.
        if (state != null && (!state.records.on || state.accessNeeded)) {
            controller.keep(keepProfile = false, keepRecords = true, onRefused = { isRefused = true })
        }
        return if (isRefused) CloudSave.NotPossible(CloudNeed.ACCESS) else sendEverything()
    }

    /** What arrived may have to be sent again, joined with what is here; then it takes another round. */
    internal suspend fun sendEverything(): CloudSave {
        var answer: CloudSave = CloudSave.Failed
        repeat(MAX_ROUNDS) {
            val outcome = records.engine.syncNext()
            answer = answerOf(outcome)
            val isSettled = outcome !is SyncOutcome.Done || !rows.hasSomethingToSend()
            if (isSettled) return answer
            answer = CloudSave.Failed
        }
        return answer
    }

    private fun answerOf(outcome: SyncOutcome): CloudSave =
        when (outcome) {
            is SyncOutcome.Done -> if (outcome.damaged == 0) CloudSave.Saved else CloudSave.Damaged
            is SyncOutcome.Failed -> outcome.kind.need()?.let(CloudSave::NotPossible) ?: CloudSave.Failed
            SyncOutcome.Skipped, SyncOutcome.Unanswered -> CloudSave.Failed
        }

    override suspend fun otherPhones(): List<String> = rows.otherPhones()

    override suspend fun deleteCopy(): CloudDeletion = scope.async { delete() }.await()

    private suspend fun delete(): CloudDeletion {
        connection.ready()
        val wasOpen = records.status.status.value.isDeletionOpen
        val access = connection.access(mayAsk = true)
        if (access == DriveAccessResult.Offline) {
            return if (wasOpen) CloudDeletion.NOT_FINISHED else CloudDeletion.OFFLINE
        }
        val hadRecords = connection.recordsOn()
        controller.stopRecords()
        return try {
            deleteCopy(remote()) { leaveCopy() }
            records.status.setDeletionOpen(false)
            CloudDeletion.DONE
        } catch (e: SyncStopped) {
            when {
                records.status.status.value.isDeletionOpen -> CloudDeletion.NOT_FINISHED
                else -> {
                    // Nothing was changed in Drive, so everything goes on as before.
                    if (hadRecords) controller.startRecords()
                    if (e.kind == SyncFailureKind.OFFLINE) CloudDeletion.OFFLINE else CloudDeletion.REFUSED
                }
            }
        }
    }

    /** From here on the copy is no longer one: its key and what this phone knew about its files are of no use. */
    private suspend fun leaveCopy() {
        records.status.setDeletionOpen(true)
        records.parts.keys.forget()
        rows.forgetFiles()
    }

    private companion object {
        const val MAX_ROUNDS = 3
    }
}

/** What the user can do about it; null when it is up to Drive. */
internal fun SyncFailureKind.need(): CloudNeed? =
    when (this) {
        SyncFailureKind.OFFLINE -> CloudNeed.CONNECTION
        SyncFailureKind.ACCESS_NEEDED -> CloudNeed.ACCESS
        SyncFailureKind.PIN_NEEDED -> CloudNeed.COPY_PIN
        SyncFailureKind.NEWER_VERSION -> CloudNeed.APP_UPDATE
        SyncFailureKind.COPY_DELETED -> CloudNeed.RECORDS
        SyncFailureKind.DRIVE_ERROR, SyncFailureKind.UNREADABLE -> null
    }
