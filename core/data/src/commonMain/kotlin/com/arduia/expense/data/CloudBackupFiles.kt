package com.arduia.expense.data

/** One backup of the user in the cloud (REQ-MORE-5 R29). */
data class CloudBackupFile(
    val id: String,
    val name: String,
    val savedAtEpochMillis: Long,
    /** Null for a file that does not say so. */
    val records: Int? = null,
    val hasPassword: Boolean = false,
)

/** A backup that is to be kept in the cloud. */
class NewCloudBackup(
    val name: String,
    val records: Int,
    val hasPassword: Boolean,
    val content: ByteArray,
)

sealed interface CloudBackups {
    /** The newest first. */
    data class Found(
        val files: List<CloudBackupFile>,
    ) : CloudBackups

    data class NotPossible(
        val need: CloudNeed,
    ) : CloudBackups

    data object Failed : CloudBackups
}

/** The user's backup files in the cloud. Clearing and syncing never touch them (REQ-MORE-5 R27). */
interface CloudBackupFiles {
    /** [mayAsk] opens the question for the permission when it is missing. */
    suspend fun list(mayAsk: Boolean = false): CloudBackups

    /** [CloudSave.Saved] only after the file was read back and is the same. */
    suspend fun save(backup: NewCloudBackup): CloudSave

    suspend fun open(id: String): Result<ByteArray>

    suspend fun delete(id: String): Boolean
}
