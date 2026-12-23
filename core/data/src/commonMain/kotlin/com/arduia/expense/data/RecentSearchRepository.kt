package com.arduia.expense.data

import kotlinx.coroutines.flow.Flow

/**
 * The Journal's last searches, newest first (US-HIS-2). They can hold names, so they stay in the
 * encrypted database: never exported or synced, and removed with the entries by Clear data.
 */
interface RecentSearchRepository {
    fun observe(): Flow<List<String>>

    /** Puts [term] first; the same words in another letter case replace the earlier entry. */
    suspend fun remember(term: String): Result<Unit>

    suspend fun remove(term: String): Result<Unit>

    suspend fun clear(): Result<Unit>

    companion object {
        const val MAX_RECENT_SEARCHES = 5
    }
}
