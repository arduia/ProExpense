package com.arduia.expense.data

import kotlinx.coroutines.flow.StateFlow

/** What the start screen waits for (REQ-SYNC-3 R35). */
enum class StorageState {
    Opening,

    /** The database is being moved to this app version. */
    Updating,
    Ready,

    /** The update was undone; the records are as they were. */
    Failed,
}

interface StorageStatus {
    val state: StateFlow<StorageState>

    /** Tries the update once more after [StorageState.Failed]. */
    fun retry()
}
