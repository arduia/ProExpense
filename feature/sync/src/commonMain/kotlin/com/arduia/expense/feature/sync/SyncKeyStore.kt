package com.arduia.expense.feature.sync

import com.arduia.expense.data.SegmentCipher
import com.arduia.expense.data.SyncFailureKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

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
    val hint: String? = null,
)

/** What the screens may know about the lock of the copy. */
data class LockInfo(
    val hasPin: Boolean,
    val hint: String?,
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
    /** Whatever was locked with the key is not known to be there any more. */
    private val onForgotten: suspend () -> Unit = {},
    private val accountId: () -> String?,
) {
    private val mutableLock = MutableStateFlow<LockInfo?>(null)

    /** Null while this phone has no key, or has not looked yet. */
    val lock: StateFlow<LockInfo?> = mutableLock.asStateFlow()

    suspend fun current(): HeldKey? = local.read().also(::tell)

    suspend fun forget() {
        local.clear()
        tell(null)
        onForgotten()
    }

    private fun tell(key: HeldKey?) {
        mutableLock.value = key?.let { LockInfo(it.hasPin, it.hint) }
    }

    internal fun hintOf(file: KeyFile): String? = file.hint(cipher, account())

    internal fun opens(
        file: KeyFile,
        pin: String,
    ): Boolean = file.open(cipher, account(), pin) != null

    /** False when it is not the right PIN. */
    internal suspend fun unlock(
        file: KeyFile,
        pin: String,
    ): Boolean {
        // It was turned off elsewhere meanwhile, so there is nothing to answer any more.
        val dataKey = file.open(cipher, account(), pin.takeIf { file.lock.hasPin }) ?: return false
        store(dataKey, file)
        return true
    }

    /** The same key behind a new lock, in a new file; the ones before it go (R28). */
    internal suspend fun relock(
        drive: DriveRemoteDataSource,
        files: List<RemoteFile>,
        pin: String?,
        hint: String,
    ) {
        val held = local.read()
        val newest = newestKeyOf(files)
        val current = newest?.let { KeyFile.parse(drive.download(it.id).orStop()) }
        // Another copy, or none: the next sync finds out, and only then can its lock be changed.
        if (held == null || current?.isFor(cipher, held.dataKey) != true) throw SyncStopped(SyncFailureKind.UNREADABLE)
        val file = KeyFile.make(cipher, account(), held.dataKey, current.lock.number + 1, pin, hint)
        drive.upload(KeyFile.nameOf(file.lock.number), null, file.render()).orStop()
        // The new file counts already, whether or not these are gone.
        files.forEach { drive.delete(it.id) }
        store(held.dataKey, file)
    }

    internal suspend fun changeHint(
        drive: DriveRemoteDataSource,
        remoteFile: RemoteFile,
        file: KeyFile,
        hint: String,
    ) {
        val held = local.read()
        if (held == null || !file.isFor(cipher, held.dataKey)) throw SyncStopped(SyncFailureKind.UNREADABLE)
        val changed = file.withHint(cipher, account(), hint)
        drive.upload(remoteFile.name, remoteFile.id, changed.render()).orStop()
        store(held.dataKey, changed)
    }

    /** Finds the key that opens the copy; the first phone makes it. */
    internal suspend fun settle(
        drive: DriveRemoteDataSource,
        files: List<RemoteFile>,
    ): KeyAnswer {
        val held = local.read()
        val newest = newestKeyOf(files) ?: return make(drive, held)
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
        val winner = newestKeyOf(drive.listFiles().orStop()) ?: mine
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
        store(dataKey, file)
        return KeyAnswer.Ready(dataKey, isAnother)
    }

    private suspend fun store(
        dataKey: ByteArray,
        file: KeyFile,
    ) {
        val held = local.read()
        val hint = hintOf(file)
        val isStored =
            held != null && held.dataKey.contentEquals(dataKey) && held.number == file.lock.number && held.hint == hint
        val key = if (isStored) held else HeldKey(dataKey, file.lock.number, file.lock.hasPin, hint)
        if (!isStored && !local.write(checkNotNull(key))) throw SyncStopped(SyncFailureKind.UNREADABLE)
        tell(key)
    }

    private fun account() = accountId() ?: throw SyncStopped(SyncFailureKind.ACCESS_NEEDED)
}

/**
 * The highest number counts. Two phones may use the same number: of two first keys the earlier one stays, because
 * rows are already locked with it; of two later locks the last one, as with every other change.
 */
internal fun newestKeyOf(files: List<RemoteFile>): RemoteFile? {
    val keys = files.filter { KeyFile.numberIn(it.name) != null }
    val highest = keys.maxOfOrNull { checkNotNull(KeyFile.numberIn(it.name)) }
    val same = keys.filter { KeyFile.numberIn(it.name) == highest }.sortedWith(compareBy({ it.createdAt }, { it.id }))
    return if (highest == 1) same.firstOrNull() else same.lastOrNull()
}
