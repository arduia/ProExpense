package com.arduia.expense.feature.sync

import com.arduia.expense.data.AccountFile
import com.arduia.expense.data.AccountUpload
import com.arduia.expense.data.SyncFailureKind
import com.arduia.expense.feature.sync.SegmentCipher.Companion.NONCE_BYTES

/** The account files in Drive's hidden folder, locked with the key of the copy and so with the Drive PIN, if any. */
internal class AccountFolder(
    private val parts: SyncParts,
) {
    class Content(
        val files: List<AccountFile>,
        /** Another phone has kept records here. */
        val hasRecords: Boolean,
        val profileFileId: String?,
        internal val dataKey: ByteArray?,
        internal val nextNumber: Int,
    )

    /** With [mayBegin] the folder gets its key when it has none; otherwise nothing in it changes. */
    suspend fun read(
        drive: DriveRemoteDataSource,
        mayBegin: Boolean,
    ): Content {
        val files = drive.listFiles().orStop()
        val hasKey = files.any { KeyFile.numberIn(it.name) != null }
        val dataKey = if (hasKey || mayBegin) key(drive, files) else null
        val accounts = files.filter { numberIn(it.name) != null }.sortedWith(compareBy({ it.createdAt }, { it.id }))
        return Content(
            files = dataKey?.let { key -> accounts.mapNotNull { open(drive, it, key) } }.orEmpty(),
            hasRecords = files.any { it.label != null || LegacyDriveImport.isLegacy(it) },
            profileFileId = files.firstOrNull { it.name == SyncRun.PROFILE_FILE }?.id,
            dataKey = dataKey,
            nextNumber = (accounts.maxOfOrNull { checkNotNull(numberIn(it.name)) } ?: 0) + 1,
        )
    }

    suspend fun write(
        drive: DriveRemoteDataSource,
        content: Content,
        upload: AccountUpload,
    ) {
        val nonce = parts.cipher.random(NONCE_BYTES)
        val sealed = parts.cipher.seal(upload.text.encodeToByteArray(), checkNotNull(content.dataKey), nonce, BOUND)
        drive.upload(nameOf(content.nextNumber), upload.replaces, nonce + sealed).orStop()
    }

    private suspend fun key(
        drive: DriveRemoteDataSource,
        files: List<RemoteFile>,
    ): ByteArray {
        val isKeyLost = parts.keys.current() == null
        return when (val answer = parts.keys.settle(drive, files)) {
            is KeyAnswer.PinNeeded -> throw SyncStopped(SyncFailureKind.PIN_NEEDED)
            is KeyAnswer.Ready -> {
                if (answer.isAnother) leaveFilesOfAnotherKey(drive, parts.rows, isKeyLost)
                answer.dataKey
            }
        }
    }

    /** Null when it cannot be read: then its phone writes it again. */
    private suspend fun open(
        drive: DriveRemoteDataSource,
        file: RemoteFile,
        key: ByteArray,
    ): AccountFile? {
        val bytes = drive.download(file.id).orStop().takeIf { it.size > NONCE_BYTES } ?: return null
        val plain = parts.cipher.open(bytes.copyOfRange(NONCE_BYTES, bytes.size), key, bytes.copyOf(NONCE_BYTES), BOUND)
        return plain?.let { AccountFile(file.id, it.decodeToString()) }
    }

    companion object {
        private const val PREFIX = "account-"
        private val BOUND = "proexpense-account-v1".encodeToByteArray()

        private fun nameOf(number: Int) = "$PREFIX$number"

        fun numberIn(name: String): Int? = name.takeIf { it.startsWith(PREFIX) }?.removePrefix(PREFIX)?.toIntOrNull()
    }
}
