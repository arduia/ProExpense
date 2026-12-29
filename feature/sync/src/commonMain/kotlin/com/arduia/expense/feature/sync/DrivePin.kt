package com.arduia.expense.feature.sync

import com.arduia.expense.data.ConnectivityModeRepository
import com.arduia.expense.data.SyncFailureKind
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Wrong tries on this phone. They outlive the app and the account, so neither resets the wait (R27). */
data class PinTries(
    val wrong: Int = 0,
    val waitUntilEpochMillis: Long = 0,
)

interface PinTryStore {
    suspend fun tries(): PinTries

    suspend fun keepTries(tries: PinTries)
}

enum class DrivePinResult { DONE, WRONG_PIN, HINT_HAS_PIN, OFFLINE, FAILED }

/** The optional PIN that a new phone needs before it gets the records (REQ-SYNC-3 R23–R29). */
class DrivePin(
    private val remote: () -> DriveRemoteDataSource,
    private val parts: SyncParts,
    private val tryStore: PinTryStore,
    private val connectivity: ConnectivityModeRepository,
    private val now: () -> Long,
    /** Trying a PIN is slow on purpose. */
    private val compute: CoroutineDispatcher = Dispatchers.Default,
) {
    private val keys = parts.keys

    /** How long to wait before the next try. */
    suspend fun waitMillis(): Long {
        val tries = tryStore.tries()
        val left = tries.waitUntilEpochMillis - now()
        if (left <= MAX_WAIT) return left.coerceAtLeast(0)
        // The clock was set back. The wait starts again from here, or it would last until the clock catches up.
        tryStore.keepTries(tries.copy(waitUntilEpochMillis = now() + MAX_WAIT))
        return MAX_WAIT
    }

    /** The hint of the copy, or null when there is none or Drive cannot be reached. */
    suspend fun hint(): String? =
        try {
            withContext(compute) { keys.hintOf(newestKey().second) }
        } catch (_: SyncStopped) {
            null
        }

    suspend fun open(pin: String): DrivePinResult =
        inDrive { drive ->
            val file = newestKey(drive).second
            if (keys.unlock(file, pin)) {
                tryStore.keepTries(PinTries())
                parts.rows.forgetFiles()
                DrivePinResult.DONE
            } else {
                countWrongTry()
                DrivePinResult.WRONG_PIN
            }
        }

    /** Null turns the PIN off. One small file changes; no record is sent again. */
    suspend fun change(
        pin: String?,
        hint: String = "",
    ): DrivePinResult {
        if (pin != null && pin in digitsOf(hint)) return DrivePinResult.HINT_HAS_PIN
        return inDrive { drive ->
            keys.relock(drive, keyFiles(drive), pin, hint.trim())
            DrivePinResult.DONE
        }
    }

    /** The PIN is not known here, so whatever could be one in [hint] is tried. */
    suspend fun changeHint(hint: String): DrivePinResult =
        inDrive { drive ->
            val (remoteFile, file) = newestKey(drive)
            val hasPin = digitsOf(hint).windowed(PIN_LENGTH).distinct().any { keys.opens(file, it) }
            if (hasPin) {
                DrivePinResult.HINT_HAS_PIN
            } else {
                keys.changeHint(drive, remoteFile, file, hint.trim())
                DrivePinResult.DONE
            }
        }

    /** Deletes the copy nobody can open. The key goes last, so that an interruption leaves the question. */
    suspend fun startNew(): DrivePinResult =
        inDrive { drive ->
            val (locks, others) = drive.listFiles().orStop().partition { KeyFile.numberIn(it.name) != null }
            val records = others.filter { it.name != SyncRun.PROFILE_FILE && !it.isBackup }
            (records + locks).forEach { drive.delete(it.id).orStop() }
            keys.forget()
            parts.rows.forgetFiles()
            DrivePinResult.DONE
        }

    private suspend fun countWrongTry() {
        val wrong = tryStore.tries().wrong + 1
        val wait = if (wrong < FREE_TRIES) 0 else FIRST_WAIT shl minOf(wrong - FREE_TRIES, MAX_DOUBLINGS)
        tryStore.keepTries(PinTries(wrong, now() + wait.coerceAtMost(MAX_WAIT)))
    }

    private suspend fun keyFiles(drive: DriveRemoteDataSource) =
        drive
            .listFiles()
            .orStop()
            .filter { KeyFile.numberIn(it.name) != null }

    private suspend fun newestKey(drive: DriveRemoteDataSource = remote()): Pair<RemoteFile, KeyFile> {
        val newest = newestKeyOf(keyFiles(drive)) ?: throw SyncStopped(SyncFailureKind.UNREADABLE)
        val file = KeyFile.parse(drive.download(newest.id).orStop()) ?: throw SyncStopped(SyncFailureKind.UNREADABLE)
        return newest to file
    }

    private suspend fun inDrive(block: suspend (DriveRemoteDataSource) -> DrivePinResult): DrivePinResult {
        if (connectivity.offline.value) return DrivePinResult.OFFLINE
        return try {
            withContext(compute) { block(remote()) }
        } catch (e: SyncStopped) {
            if (e.kind == SyncFailureKind.OFFLINE) DrivePinResult.OFFLINE else DrivePinResult.FAILED
        }
    }

    companion object {
        const val PIN_LENGTH = 6
        const val HINT_LENGTH = 60
        private const val FREE_TRIES = 5
        private const val FIRST_WAIT = 30_000L
        private const val MAX_WAIT = 3_600_000L
        private const val MAX_DOUBLINGS = 10

        /** "48 29-13" and digits of other scripts give the PIN away as well. */
        private fun digitsOf(text: String) = text.mapNotNull { it.digitToIntOrNull() }.joinToString("")
    }
}
