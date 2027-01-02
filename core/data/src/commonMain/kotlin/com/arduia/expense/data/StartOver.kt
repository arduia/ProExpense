package com.arduia.expense.data

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Something personal kept outside the database: preferences, files, a reminder that is planned. Start over clears
 * all of them; `PersonalDataTest` fails for a place that is not registered (REQ-MORE-5 R12).
 */
fun interface PersonalDataStore {
    suspend fun clear()
}

/** Remembers over a restart that Start over has begun (REQ-MORE-5 R11). */
interface StartOverMark {
    var isSet: Boolean
}

/** Brings the app back to its first launch: after Clear data, and as the last way out of a forgotten PIN (R12, R19). */
class StartOver(
    private val data: ClearDataRepository,
    private val cloud: CloudRecords,
    private val stores: List<PersonalDataStore>,
    private val mark: StartOverMark,
    /** What the app needs at once again, such as a new account. */
    private val begin: suspend () -> Unit = {},
) {
    private val lock = Mutex()

    /** True when the app was closed in the middle; then [finish] has to end before anything else is shown. */
    val isUnfinished: Boolean get() = mark.isSet

    suspend operator fun invoke(): Result<Unit> = withContext(NonCancellable) { lock.withLock { run() } }

    /** Ends what an earlier start of the app began; whoever asks second only waits. */
    suspend fun finish() {
        withContext(NonCancellable) { lock.withLock { if (mark.isSet) run() } }
    }

    /** The account goes first: otherwise emptying the phone would be sent to Drive as a change. */
    private suspend fun run(): Result<Unit> {
        mark.isSet = true
        cloud.removeAccount()
        val cleared = data.clearAll()
        if (cleared is Result.Success) stores.forEach { store -> runCatching { store.clear() } }
        // Whatever happened: a mark left behind would remove what the user enters from here on.
        mark.isSet = false
        if (cleared is Result.Success) begin()
        return cleared
    }
}
