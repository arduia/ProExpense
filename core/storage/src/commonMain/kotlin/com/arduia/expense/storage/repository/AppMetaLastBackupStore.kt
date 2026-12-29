package com.arduia.expense.storage.repository

import com.arduia.expense.data.LastBackup
import com.arduia.expense.data.LastBackupPlace
import com.arduia.expense.data.LastBackupStore
import com.arduia.expense.data.Result
import com.arduia.expense.storage.catchingResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class AppMetaLastBackupStore(
    private val store: AppMetaLocalStore,
) : LastBackupStore {
    override fun observe(): Flow<LastBackup?> = store.observe().map { it.lastBackup }.distinctUntilChanged()

    override suspend fun save(backup: LastBackup): Result<Unit> = write(backup)

    override suspend fun forget(): Result<Unit> = write(null)

    private suspend fun write(backup: LastBackup?): Result<Unit> =
        catchingResult {
            store.update { it.copy(lastBackup = backup) }
            Unit
        }
}

private const val FILE_CODE = 0L
private const val DRIVE_CODE = 1L

internal fun LastBackupPlace.toCode(): Long = if (this == LastBackupPlace.DRIVE) DRIVE_CODE else FILE_CODE

internal fun lastBackupOf(
    savedAt: Long?,
    records: Long?,
    place: Long?,
    version: String?,
): LastBackup? {
    if (savedAt == null || version == null) return null
    val savedTo = if (place == DRIVE_CODE) LastBackupPlace.DRIVE else LastBackupPlace.FILE
    return LastBackup(savedAt, records?.toInt() ?: 0, savedTo, version)
}
