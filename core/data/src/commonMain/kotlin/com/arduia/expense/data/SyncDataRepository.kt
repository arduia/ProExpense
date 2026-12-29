package com.arduia.expense.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** What one merge did on this phone: records taken from Drive, and records Drive still lacks (REQ-SYNC-1 R3). */
data class MergeReport(
    val received: Int,
    val toSend: Int,
)

/**
 * The phone's side of Drive sync (REQ-SYNC-1): the export file set with change times, and the
 * per-record merge of a Drive copy into the local data. The Drive transport lives in `feature:sync`.
 */
interface SyncDataRepository {
    /** The synced file set by file name (expenses, people files, deletions), stable order and text. */
    suspend fun exportFiles(): Result<Map<String, String>>

    /**
     * Merges the Drive copy into local data: for the same id the newest change wins, Drive wins ties,
     * deletions carry over (R3, R4). Safe to repeat — a second run with the same files changes nothing.
     */
    suspend fun mergeRemote(files: Map<String, String>): Result<MergeReport>

    /** Changes whenever a synced record or deletion changes, for the automatic sync (R13). */
    fun observeChangeToken(): Flow<Long>
}

enum class SyncFailureKind {
    OFFLINE,

    /** Google gives no permission without asking the user (REQ-SYNC-2 R7). */
    ACCESS_NEEDED,
    DRIVE_ERROR,
    UNREADABLE,

    /** The copy has a Drive PIN this phone was not given yet (REQ-SYNC-3 R25). */
    PIN_NEEDED,
    NEWER_VERSION,

    /** Another phone deleted the copy (REQ-MORE-5 R16). */
    COPY_DELETED,
}

/** Persisted result and settings of Drive sync, shown on the sync screen and the More row (R8, R9, R13). */
data class SyncStatus(
    val autoEnabled: Boolean = true,
    val wifiOnly: Boolean = false,
    val lastSuccessAtEpochMillis: Long? = null,
    val lastSent: Int = 0,
    val lastReceived: Int = 0,
    val lastWasFirstSync: Boolean = false,
    /** Files in Drive that cannot be used until the phone that wrote them writes them again (REQ-SYNC-3 R14). */
    val damagedFiles: Int = 0,
    val lastFailure: SyncFailureKind? = null,
    val lastFailureAtEpochMillis: Long? = null,
    /** The records in Drive are locked for this phone; another failure after that does not open them. */
    val pinNeeded: Boolean = false,
    /** Another phone deleted the copy; said until it was seen or records are turned on again (REQ-MORE-5 R16). */
    val isCopyDeleted: Boolean = false,
    /** This phone began to delete the copy, and a part of it may be left (REQ-MORE-5 R15). */
    val isDeletionOpen: Boolean = false,
)

interface SyncStatusRepository {
    val status: StateFlow<SyncStatus>

    fun setAuto(enabled: Boolean)

    fun setWifiOnly(wifiOnly: Boolean)

    fun recordSuccess(
        sent: Int,
        received: Int,
        atEpochMillis: Long,
        damagedFiles: Int = 0,
    )

    fun recordFailure(
        kind: SyncFailureKind,
        atEpochMillis: Long,
    )

    /** The right PIN was given, or the locked copy is gone: nothing asks for it any more (REQ-SYNC-3 R36). */
    fun pinEntered()

    /** Records are turned on again, so a deleted copy is no news any more. */
    fun copyWanted()

    /** That another phone deleted the copy was read. */
    fun copyDeletionSeen()

    fun setDeletionOpen(isOpen: Boolean)

    /** Forgets the last result and the settings — used when the account is removed (R13). */
    fun reset()

    /** Someone who already syncs keeps the settings they saw, also those that were never changed (R14). */
    fun keepEarlierDefaults()
}
