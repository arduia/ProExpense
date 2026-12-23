package com.arduia.expense.storage.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.arduia.expense.data.RecentSearchRepository
import com.arduia.expense.data.RecentSearchRepository.Companion.MAX_RECENT_SEARCHES
import com.arduia.expense.data.Result
import com.arduia.expense.shared.currentEpochMillis
import com.arduia.expense.storage.catchingResult
import com.arduia.expense.storage.db.RecentSearchQueries
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class SqlDelightRecentSearchRepository(
    private val queries: RecentSearchQueries,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : RecentSearchRepository {
    override fun observe(): Flow<List<String>> = queries.selectRecent(MAX_RECENT_SEARCHES.toLong()).asFlow().mapToList(dispatcher)

    override suspend fun remember(term: String): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                val cleaned = term.trim()
                if (cleaned.isNotEmpty()) {
                    queries.transaction {
                        // Two searches can land in the same millisecond; the newest must still come first.
                        val searchedAt = maxOf(currentEpochMillis(), queries.latestSearchedAt().executeAsOne() + 1)
                        queries.upsertSearch(cleaned, searchedAt)
                        queries.deleteBeyond(MAX_RECENT_SEARCHES.toLong())
                    }
                }
            }
        }

    override suspend fun remove(term: String): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                queries.deleteSearch(term)
                Unit
            }
        }

    override suspend fun clear(): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                queries.deleteAllSearches()
                Unit
            }
        }
}
