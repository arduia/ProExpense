package com.arduia.expense.storage

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class StorageState {
    Opening,

    /** The database is being moved to this app version; a try that failed is undone and repeated. */
    Updating,
    Ready,
}

/**
 * Opens the database away from the main thread. [create] is told by its argument when an update begins. A failed
 * update keeps the old database and is tried again by itself, without a word to the user (REQ-SYNC-3 R35). A
 * failure without an update does not pass by itself, so it is thrown.
 */
class StorageOpener<S : Any>(
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val create: (onUpdate: () -> Unit) -> S,
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val current = MutableStateFlow(StorageState.Opening)

    @Volatile
    private var storage: S? = null

    val state: StateFlow<StorageState> = current.asStateFlow()

    fun start() {
        scope.launch {
            var pause = FIRST_PAUSE_MILLIS
            while (!isOpen()) {
                delay(pause)
                pause = (pause * 2).coerceAtMost(LONGEST_PAUSE_MILLIS)
            }
        }
    }

    private fun isOpen(): Boolean =
        try {
            open()
            true
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            if (current.value != StorageState.Updating) throw e
            false
        }

    /** Waits for an opening that is under way, so everybody shares one database. */
    fun open(): S = storage ?: openOnce()

    @Synchronized
    private fun openOnce(): S =
        storage ?: create { current.value = StorageState.Updating }.also {
            storage = it
            current.value = StorageState.Ready
        }

    private companion object {
        const val FIRST_PAUSE_MILLIS = 1_000L
        const val LONGEST_PAUSE_MILLIS = 60_000L
    }
}
