package com.arduia.expense.feature.sync

import com.arduia.expense.data.CloudCheck
import com.arduia.expense.data.CloudClearing
import com.arduia.expense.data.CloudDeletion
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.CloudSave
import com.arduia.expense.feature.sync.profile.ProfileCopy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async

/**
 * Clears Google Drive together with this phone (REQ-MORE-5 R22 to R28). Like [DriveBackup] it works in the app's own
 * [scope]: an interrupted deletion is worse than a finished one.
 */
class DriveClearing(
    private val scope: CoroutineScope,
    private val backup: DriveBackup,
    private val connection: DriveConnection,
    private val profile: ProfileCopy,
    private val records: RecordSync,
    private val remote: () -> DriveRemoteDataSource,
) : CloudClearing {
    override suspend fun prepare(): CloudCheck = scope.async { check() }.await()

    private suspend fun check(): CloudCheck {
        backup.connectionNeed()?.let { return CloudCheck.NotPossible(it) }
        return try {
            when {
                // An earlier try began to delete the copy: all of it is here, and joining the rest would bring it back.
                records.status.status.value.isDeletionOpen -> CloudCheck.Ready()
                connection.recordsOn() || hasCopy() -> bringEverything()
                else -> CloudCheck.NotPossible(CloudNeed.RECORDS)
            }
        } catch (e: SyncStopped) {
            e.kind.need()?.let(CloudCheck::NotPossible) ?: CloudCheck.Failed
        }
    }

    /** Records are off here, but this account may have a copy of another phone, or of this one before. */
    private suspend fun hasCopy(): Boolean {
        connection.access(mayAsk = true)
        val files = remote().listFiles().orStop()
        // The key may be there for the account alone.
        val hasAccount = files.any { AccountFolder.numberIn(it.name) != null }
        return files.any {
            it.label != null || LegacyDriveImport.isLegacy(it) || (!hasAccount && KeyFile.numberIn(it.name) != null)
        }
    }

    private suspend fun bringEverything(): CloudCheck =
        when (val answer = backup.saveNow()) {
            CloudSave.Saved -> CloudCheck.Ready(backup.otherPhones())
            CloudSave.Damaged -> CloudCheck.Damaged
            CloudSave.Failed -> CloudCheck.Failed
            is CloudSave.NotPossible -> CloudCheck.NotPossible(answer.need)
        }

    override suspend fun clearEverything(): CloudDeletion = scope.async { clear() }.await()

    /** The account may have been saved again while its copy was still on. */
    private fun RemoteFile.isOfAccount() = AccountFolder.numberIn(name) != null || KeyFile.numberIn(name) != null

    private suspend fun clear(): CloudDeletion {
        val records = backup.deleteCopy()
        if (records != CloudDeletion.DONE) return records
        // Or the next change of the profile would write it again.
        profile.stopCopy()
        return try {
            val drive = remote()
            drive
                .listFiles()
                .orStop()
                .filter { it.name == SyncRun.PROFILE_FILE || it.isOfAccount() }
                .forEach { drive.delete(it.id).orStop() }
            CloudDeletion.DONE
        } catch (_: SyncStopped) {
            CloudDeletion.NOT_FINISHED
        }
    }

    override suspend fun sendDeletions(): Boolean =
        scope
            .async {
                // A file of another phone that cannot be read does not keep anything of this phone there.
                backup.connectionNeed() == null && backup.sendEverything() in setOf(CloudSave.Saved, CloudSave.Damaged)
            }.await()
}
