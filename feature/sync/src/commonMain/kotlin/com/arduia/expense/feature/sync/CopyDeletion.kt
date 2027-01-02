package com.arduia.expense.feature.sync

import com.arduia.expense.data.SyncFailureKind

/** Other phones may still be sending; each time around finds what came meanwhile. */
private const val MAX_ROUNDS = 5

/**
 * Deletes the records in Drive for good (REQ-MORE-5 R15, R16). The note goes first, so that no other phone goes on
 * with half a copy or writes it again.
 */
internal suspend fun deleteCopy(
    drive: DriveRemoteDataSource,
    onNoted: suspend () -> Unit,
) {
    val format = drive.listFiles().orStop().firstOrNull { it.name == SyncRun.FORMAT_FILE }
    drive.upload(SyncRun.FORMAT_FILE, format?.id, SyncRun.DELETED_JSON.encodeToByteArray()).orStop()
    onNoted()
    deleteRecords(drive)
}

/**
 * Everything but the note, the profile, which has its own switch and key, and the user's backups (R27). The locks go
 * last. Without [withAccount] the account and the locks stay too: they may be newer than the deletion.
 */
internal suspend fun deleteRecords(
    drive: DriveRemoteDataSource,
    withAccount: Boolean = true,
) {
    repeat(MAX_ROUNDS) {
        val kept = setOf(SyncRun.FORMAT_FILE, SyncRun.PROFILE_FILE)
        val left =
            drive.listFiles().orStop().filter { it.name !in kept && !it.isBackup && (withAccount || !it.isOfAccount()) }
        if (left.isEmpty()) return
        val (locks, rows) = left.partition { KeyFile.numberIn(it.name) != null }
        (rows + locks).forEach { drive.delete(it.id).orStop() }
    }
    throw SyncStopped(SyncFailureKind.DRIVE_ERROR)
}

private fun RemoteFile.isOfAccount() = AccountFolder.numberIn(name) != null || KeyFile.numberIn(name) != null
