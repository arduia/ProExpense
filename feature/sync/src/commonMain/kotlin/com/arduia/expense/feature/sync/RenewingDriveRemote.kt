package com.arduia.expense.feature.sync

import com.arduia.expense.data.Result
import com.arduia.expense.feature.sync.profile.DriveAccessResult
import com.arduia.expense.feature.sync.profile.DriveFolder

/**
 * Drive for one record sync. The token comes from Google without a window and lives in memory only. One that
 * Drive rejects is replaced once per run; a second rejection is an ordinary Drive problem, because a full or
 * busy Drive answers 403 too (REQ-SYNC-2 R6).
 */
class RenewingDriveRemote(
    private val connection: DriveConnection,
    private val folder: DriveFolder,
) : DriveRemoteDataSource {
    private class Opened(
        val token: String,
        val drive: DriveRemoteDataSource,
    )

    private var opened: Opened? = null
    private var isRenewed = false

    override suspend fun listFiles(): Result<List<RemoteFile>> = request { it.listFiles() }

    override suspend fun download(fileId: String): Result<ByteArray> = request { it.download(fileId) }

    override suspend fun upload(
        name: String,
        existingFileId: String?,
        bytes: ByteArray,
        label: String?,
    ): Result<RemoteFile> = request { it.upload(name, existingFileId, bytes, label) }

    override suspend fun uploadLarge(
        name: String,
        bytes: ByteArray,
        mark: BackupMark,
    ): Result<RemoteFile> = request { it.uploadLarge(name, bytes, mark) }

    override suspend fun delete(fileId: String): Result<Unit> = request { it.delete(fileId) }

    override suspend fun startToken(): Result<String> = request { it.startToken() }

    override suspend fun changesSince(token: String): Result<RemoteChanges> = request { it.changesSince(token) }

    private suspend fun <T> request(call: suspend (DriveRemoteDataSource) -> Result<T>): Result<T> {
        val first = once(call)
        val rejected = opened
        if (!first.isRejected() || isRenewed || rejected == null) return first.settled()
        isRenewed = true
        opened = null
        connection.discard(rejected.token)
        return once(call).settled()
    }

    private suspend fun <T> once(call: suspend (DriveRemoteDataSource) -> Result<T>): Result<T> =
        when (val drive = open()) {
            is Result.Success -> call(drive.data)
            is Result.Error -> drive
        }

    private suspend fun open(): Result<DriveRemoteDataSource> {
        val problem =
            when (val answer = if (opened == null) connection.access(mayAsk = false) else null) {
                null -> null
                is DriveAccessResult.Granted -> {
                    opened = Opened(answer.token, folder.open(answer.token))
                    null
                }
                DriveAccessResult.NotGiven -> DriveAccessNeededException()
                DriveAccessResult.Offline -> DriveOfflineException()
                DriveAccessResult.Failed -> DriveApiException(NO_ANSWER)
            }
        val drive = opened?.drive
        return if (drive != null) Result.Success(drive) else Result.Error(problem?.message.orEmpty(), problem)
    }

    private fun Result<*>.isRejected(): Boolean {
        val cause = (this as? Result.Error)?.cause
        return cause is DriveSignInExpiredException || (cause as? DriveApiException)?.status == HTTP_FORBIDDEN
    }

    private fun <T> Result<T>.settled(): Result<T> {
        val isExpired = (this as? Result.Error)?.cause is DriveSignInExpiredException
        if (!isExpired) return this
        return DriveApiException(HTTP_UNAUTHORIZED).let { Result.Error(it.message.orEmpty(), it) }
    }

    private companion object {
        const val NO_ANSWER = 0
        const val HTTP_UNAUTHORIZED = 401
        const val HTTP_FORBIDDEN = 403
    }
}
