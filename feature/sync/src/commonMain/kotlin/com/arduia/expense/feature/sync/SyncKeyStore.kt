package com.arduia.expense.feature.sync

import com.arduia.expense.data.SyncFailureKind

/** Where this phone keeps the key to the copy, so the lock is only opened once (REQ-SYNC-3 R10, R25). */
interface LocalKeyStore {
    suspend fun read(): HeldKey?

    /** False when it was not stored. */
    suspend fun write(key: HeldKey): Boolean

    suspend fun clear()
}

class HeldKey(
    val dataKey: ByteArray,
    val number: Int,
    val hasPin: Boolean,
)

sealed interface KeyAnswer {
    /** [isAnother]: the copy has a key this phone did not have, so nothing it knew about the files holds any more. */
    class Ready(
        val dataKey: ByteArray,
        val isAnother: Boolean,
    ) : KeyAnswer

    data class PinNeeded(
        val file: KeyFile,
    ) : KeyAnswer
}

class SyncKeyStore(
    private val local: LocalKeyStore,
    private val cipher: SegmentCipher,
    private val accountId: () -> String?,
) {
    suspend fun current(): HeldKey? = local.read()

    suspend fun forget() = local.clear()

    /** Finds the key that opens the copy; the first phone makes it. */
    internal suspend fun settle(
        drive: DriveRemoteDataSource,
        files: List<RemoteFile>,
    ): KeyAnswer {
        val held = local.read()
        val newest = newestOf(files) ?: return make(drive, held)
        val file = KeyFile.parse(drive.download(newest.id).orStop()) ?: throw SyncStopped(SyncFailureKind.UNREADABLE)
        return when {
            held != null && file.isFor(cipher, held.dataKey) -> keep(held.dataKey, file, isAnother = false)
            file.lock.hasPin -> KeyAnswer.PinNeeded(file)
            else ->
                file
                    .open(cipher, account())
                    ?.let { keep(it, file, isAnother = true) }
                    ?: throw SyncStopped(SyncFailureKind.UNREADABLE)
        }
    }

    private suspend fun make(
        drive: DriveRemoteDataSource,
        held: HeldKey?,
    ): KeyAnswer {
        val dataKey = cipher.random(SegmentCipher.KEY_BYTES)
        val file = KeyFile.make(cipher, account(), dataKey, number = 1)
        val mine = drive.upload(KeyFile.nameOf(1), null, file.render()).orStop()
        val winner = newestOf(drive.listFiles().orStop()) ?: mine
        // Another phone was first; its key is the one both use.
        if (winner.id != mine.id) {
            drive.delete(mine.id).orStop()
            return settle(drive, listOf(winner))
        }
        return keep(dataKey, file, isAnother = held != null)
    }

    private suspend fun keep(
        dataKey: ByteArray,
        file: KeyFile,
        isAnother: Boolean,
    ): KeyAnswer {
        val held = local.read()
        val isStored = held != null && held.dataKey.contentEquals(dataKey) && held.number == file.lock.number
        if (!isStored && !local.write(HeldKey(dataKey, file.lock.number, file.lock.hasPin))) {
            throw SyncStopped(SyncFailureKind.UNREADABLE)
        }
        return KeyAnswer.Ready(dataKey, isAnother)
    }

    /**
     * The highest number counts. Two phones may use the same number: of two first keys the earlier one stays, because
     * rows are already locked with it; of two later locks the last one, as with every other change.
     */
    private fun newestOf(files: List<RemoteFile>): RemoteFile? {
        val keys = files.filter { KeyFile.numberIn(it.name) != null }
        val highest = keys.maxOfOrNull { checkNotNull(KeyFile.numberIn(it.name)) }
        val same = keys.filter { KeyFile.numberIn(it.name) == highest }.sortedWith(compareBy({ it.createdAt }, { it.id }))
        return if (highest == 1) same.firstOrNull() else same.lastOrNull()
    }

    private fun account() = accountId() ?: throw SyncStopped(SyncFailureKind.ACCESS_NEEDED)
}
