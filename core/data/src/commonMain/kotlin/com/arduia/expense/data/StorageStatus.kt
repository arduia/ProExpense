package com.arduia.expense.data

import kotlinx.coroutines.flow.StateFlow

/** What the start screen waits for (REQ-SYNC-3 R35). */
enum class StorageState {
    Opening,

    /** The database is being moved to this app version; a try that failed is undone and repeated. */
    Updating,
    Ready,
}

interface StorageStatus {
    val state: StateFlow<StorageState>
}
