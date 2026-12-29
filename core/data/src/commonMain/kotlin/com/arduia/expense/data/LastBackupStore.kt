package com.arduia.expense.data

import kotlinx.coroutines.flow.Flow

enum class LastBackupPlace {
    FILE,
    DRIVE,
}

/** The last backup that was read back from its place and was the same (REQ-IE-2 R4, R9). */
data class LastBackup(
    val savedAtEpochMillis: Long,
    val records: Int,
    val place: LastBackupPlace,
    /** What [ClearDataRepository.observeVersion] said when it was saved; another value means changed since. */
    val version: String,
)

/** Kept on this phone only: never synced, never in a backup. */
interface LastBackupStore {
    fun observe(): Flow<LastBackup?>

    suspend fun save(backup: LastBackup): Result<Unit>

    suspend fun forget(): Result<Unit>
}
