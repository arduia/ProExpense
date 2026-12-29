package com.arduia.expense.feature.sync

import com.arduia.expense.data.CloudBackupFile
import com.arduia.expense.data.CloudBackupFiles
import com.arduia.expense.data.CloudBackups
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.CloudSave
import com.arduia.expense.data.NewCloudBackup
import com.arduia.expense.data.Result
import com.arduia.expense.feature.sync.profile.DriveAccessResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.datetime.Instant

/**
 * The user's ZIPs in Drive's private folder (REQ-MORE-5 R27, R29, R30). Saving runs in the app's own [scope], so
 * leaving the screen does not leave a file there that nobody compared.
 */
class DriveBackupFiles(
    private val scope: CoroutineScope,
    private val backup: DriveBackup,
    private val connection: DriveConnection,
    private val remote: () -> DriveRemoteDataSource,
) : CloudBackupFiles {
    override suspend fun list(mayAsk: Boolean): CloudBackups =
        inDrive(mayAsk, onNeed = CloudBackups::NotPossible, onFailed = { CloudBackups.Failed }) { drive ->
            val files = drive.listFiles().orStop().filter { it.isBackup }
            CloudBackups.Found(files.sortedByDescending { it.createdAt }.map { it.toBackup() })
        }

    override suspend fun save(backup: NewCloudBackup): CloudSave = scope.async { send(backup) }.await()

    private suspend fun send(backup: NewCloudBackup): CloudSave =
        inDrive(mayAsk = true, onNeed = CloudSave::NotPossible, onFailed = { CloudSave.Failed }) { drive ->
            val mark = BackupMark(backup.records, backup.hasPassword)
            val sent = drive.uploadLarge(backup.name, backup.content, mark).orStop()
            val back = drive.download(sent.id)
            val isSame = back is Result.Success && back.data.contentEquals(backup.content)
            if (!isSame) drive.delete(sent.id)
            back.orStop()
            if (isSame) CloudSave.Saved else CloudSave.Failed
        }

    override suspend fun open(id: String): Result<ByteArray> = remote().download(id)

    override suspend fun delete(id: String): Boolean = remote().delete(id) is Result.Success

    private suspend fun <T> inDrive(
        mayAsk: Boolean,
        onNeed: (CloudNeed) -> T,
        onFailed: () -> T,
        block: suspend (DriveRemoteDataSource) -> T,
    ): T {
        val need =
            backup.connectionNeed()
                ?: CloudNeed.ACCESS.takeIf { connection.access(mayAsk) == DriveAccessResult.NotGiven }
        if (need != null) return onNeed(need)
        return try {
            block(remote())
        } catch (e: SyncStopped) {
            e.kind.need()?.let(onNeed) ?: onFailed()
        }
    }

    private fun RemoteFile.toBackup() =
        CloudBackupFile(
            id = id,
            name = name,
            savedAtEpochMillis =
                try {
                    Instant.parse(createdAt).toEpochMilliseconds()
                } catch (_: IllegalArgumentException) {
                    0
                },
            records = backup?.records,
            hasPassword = backup?.hasPassword == true,
        )
}
