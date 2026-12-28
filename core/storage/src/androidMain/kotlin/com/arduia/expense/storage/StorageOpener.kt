package com.arduia.expense.storage

import com.arduia.expense.data.StorageState
import com.arduia.expense.data.StorageStatus
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Opens the database away from the main thread. [create] is told by its argument when an update begins. A failed
 * update keeps the old database and is tried again by itself, without a word to the user (REQ-SYNC-3 R35). A
 * failure without an update does not pass by itself, so it is thrown.
 */
class StorageOpener<S : Any>(
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val create: (onUpdate: () -> Unit) -> S,
) : StorageStatus {
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val current = MutableStateFlow(StorageState.Opening)
    private var storage: S? = null

    override val state: StateFlow<StorageState> = current.asStateFlow()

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

    /** Waits for an opening that is under way, so background work and the screens share one database. */
    @Synchronized
    fun open(): S =
        storage ?: create { current.value = StorageState.Updating }.also {
            storage = it
            current.value = StorageState.Ready
        }

    private companion object {
        const val FIRST_PAUSE_MILLIS = 1_000L
        const val LONGEST_PAUSE_MILLIS = 60_000L
    }
}
