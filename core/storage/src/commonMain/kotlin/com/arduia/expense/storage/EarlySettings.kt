package com.arduia.expense.storage

import com.arduia.expense.storage.repository.AppMetaSnapshot

/** The settings while the database is still being updated. Both answers are null once it can be asked itself. */
interface EarlySettings {
    suspend fun read(): AppMetaSnapshot?

    /** Null also for a change that has to wait for the database. */
    suspend fun update(transform: (AppMetaSnapshot) -> AppMetaSnapshot): AppMetaSnapshot?
}

/** Wrong PINs counted while the database is being updated. */
internal const val LOCK_DURING_UPDATE = "lock_during_update"
