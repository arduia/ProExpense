package com.arduia.expense.feature.sync

import com.arduia.expense.data.MergeReport
import com.arduia.expense.data.Result
import com.arduia.expense.data.SyncDataRepository
import com.arduia.expense.data.SyncFailureKind
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * The readable files of Drive formats 1 to 3 (REQ-SYNC-3 R20): merged as those versions did, and deleted once
 * everything is in the new files. Safe to repeat, so a sync that ends in between is simply done again.
 */
class LegacyDriveImport(
    private val data: SyncDataRepository,
) {
    internal suspend fun run(
        drive: DriveRemoteDataSource,
        files: List<RemoteFile>,
    ): MergeReport {
        val texts = files.associate { it.name to drive.download(it.id).orStop().decodeToString() }
        // Rows are applied one by one, so a stop waits until all of them are in.
        val merged = withContext(NonCancellable) { data.mergeRemote(texts) }
        currentCoroutineContext().ensureActive()
        return when (merged) {
            is Result.Success -> merged.data
            is Result.Error -> throw SyncStopped(SyncFailureKind.UNREADABLE)
        }
    }

    internal companion object {
        fun isLegacy(file: RemoteFile) = file.label == null && file.name.endsWith(".csv")
    }
}
