package com.arduia.expense.feature.sync

import com.arduia.expense.data.Result

/** [checksum] changes with the content; [createdAt] is Drive's own time as sortable text. */
data class RemoteFile(
    val id: String,
    val name: String,
    val label: String? = null,
    val checksum: String = "",
    val createdAt: String = "",
    /** Only on a ZIP the user saved here (REQ-MORE-5 R27). */
    val backup: BackupMark? = null,
) {
    /** Belongs to the user, not to the copy: no sync, clearing or new copy may delete it. */
    val isBackup: Boolean get() = backup != null
}

/** What the list of backups says without downloading them; Google can read it too. */
data class BackupMark(
    val records: Int?,
    val hasPassword: Boolean,
)

/** What happened in the folder since a token; [token] is where the next question starts. */
data class RemoteChanges(
    val files: List<RemoteFile>,
    val removed: Set<String>,
    val token: String,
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
        /** Kept beside a new file as a private property; it stays when the file is replaced. */
        label: String? = null,
    ): Result<RemoteFile>

    /** For a backup, which may be larger than the 5 MB that [upload] can take. A part of it is never kept. */
    suspend fun uploadLarge(
        name: String,
        bytes: ByteArray,
        mark: BackupMark,
    ): Result<RemoteFile>

    suspend fun delete(fileId: String): Result<Unit>

    /** The token from which later changes are seen. */
    suspend fun startToken(): Result<String>

    suspend fun changesSince(token: String): Result<RemoteChanges>
}
