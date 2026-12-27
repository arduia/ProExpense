package com.arduia.expense.storage

import com.arduia.expense.data.StorageState
import com.arduia.expense.data.StorageStatus
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Opens the database away from the main thread and says how far it is. [create] is told by its argument when an
 * update begins; a failure after that keeps the old database and waits for [retry]. A failure without an update
 * is not something the user can fix, so it is thrown.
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
            try {
                open()
            } catch (
                @Suppress("TooGenericExceptionCaught") e: Exception,
            ) {
                if (current.value != StorageState.Failed) throw e
            }
        }
    }

    override fun retry() {
        if (current.compareAndSet(StorageState.Failed, StorageState.Updating)) start()
    }

    /** Waits for an opening that is under way, so background work and the screens share one database. */
    @Synchronized
    fun open(): S {
        storage?.let { return it }
        var updating = false
        return try {
            create {
                updating = true
                current.value = StorageState.Updating
            }.also {
                storage = it
                current.value = StorageState.Ready
            }
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            if (updating) current.value = StorageState.Failed
            throw e
        }
    }
}
