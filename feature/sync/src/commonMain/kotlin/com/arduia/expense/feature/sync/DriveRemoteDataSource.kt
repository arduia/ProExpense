package com.arduia.expense.feature.sync

import com.arduia.expense.data.Result

data class RemoteFile(
    val id: String,
    val name: String,
)

/** Failure causes the engine maps to a user-facing reason (REQ-SYNC-1 R8). */
class DriveOfflineException(
    cause: Throwable? = null,
) : Exception("No connection to Drive", cause)

class DriveSignInExpiredException : Exception("Drive sign-in expired")

/** Google gives no permission without asking the user (REQ-SYNC-2 R7). */
class DriveAccessNeededException : Exception("Drive access needed")

class DriveApiException(
    val status: Int,
) : Exception("Drive answered $status")

/**
 * Drive REST v3 transport for the synced file set, scoped to the private `appDataFolder`. A plain
 * interface so `commonTest` can fake it. Errors carry one of the exceptions above as `cause`.
 */
interface DriveRemoteDataSource {
    suspend fun listFiles(): Result<List<RemoteFile>>

    suspend fun download(fileId: String): Result<ByteArray>

    suspend fun upload(
        name: String,
        existingFileId: String?,
        bytes: ByteArray,
    ): Result<RemoteFile>
}
