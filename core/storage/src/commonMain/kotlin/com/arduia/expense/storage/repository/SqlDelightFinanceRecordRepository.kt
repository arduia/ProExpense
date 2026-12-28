package com.arduia.expense.storage.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOne
import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.RecordChangeSignal
import com.arduia.expense.data.RecordPageCursor
import com.arduia.expense.data.RecordPageFilter
import com.arduia.expense.data.RecordTotals
import com.arduia.expense.data.Result
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.RecordId
import com.arduia.expense.storage.catchingResult
import com.arduia.expense.storage.db.ProExpenseDatabase
import com.arduia.expense.storage.mapping.storedKind
import com.arduia.expense.storage.mapping.toDomain
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class SqlDelightFinanceRecordRepository(
    private val database: ProExpenseDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : FinanceRecordRepository {
    private val queries get() = database.recordQueries

    override suspend fun getAll(): Result<List<FinanceRecord>> =
        withContext(dispatcher) {
            catchingResult {
                queries.selectAllRecords().executeAsList().mapNotNull { runCatching { it.toDomain() }.getOrNull() }
            }
        }

    override suspend fun getById(id: RecordId): Result<FinanceRecord?> =
        withContext(dispatcher) {
            catchingResult { queries.selectRecordById(id.value).executeAsOneOrNull()?.toDomain() }
        }

    override suspend fun upsert(record: FinanceRecord): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                database.transaction { database.writeRecord(record) }
                Unit
            }
        }

    override suspend fun delete(id: RecordId): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                database.transaction {
                    queries.deleteRecord(id.value)
                    database.planQueries.releaseItemLinks(id.value)
                    // REQ-PRD-1 D9: a repeat set on this entry stops with it, from every delete path.
                    database.repeatRuleQueries.stopForRecord(id.value)
                }
                Unit
            }
        }

    override fun observeAll(): Flow<List<FinanceRecord>> =
        queries
            .selectAllRecords()
            .asFlow()
            .mapToList(dispatcher)
            .map { rows -> rows.mapNotNull { runCatching { it.toDomain() }.getOrNull() } }

    override suspend fun getRecordsPage(
        filter: RecordPageFilter,
        cursor: RecordPageCursor?,
        limit: Int,
    ): Result<List<FinanceRecord>> =
        withContext(dispatcher) {
            catchingResult {
                val search = filter.searchArgs()
                queries
                    .selectRecordsPage(
                        kind = filter.kind?.storedKind(),
                        anyCategory = if (filter.categoryIds.isEmpty()) 1L else 0L,
                        categoryIds = filter.categoryIds.map { it.value },
                        currency = filter.currency?.code,
                        fromMillis = filter.fromEpochMillis,
                        toMillis = filter.toEpochMillis,
                        query = search.query,
                        searchCategoryIds = search.categoryIds,
                        searchSplitIds = search.splitIds,
                        amountQuery = search.amount,
                        beforeRecordedAt = cursor?.recordedAtEpochMillis,
                        beforeId = cursor?.recordId?.value,
                        limit = limit.toLong(),
                    ).executeAsList()
                    .mapNotNull { runCatching { it.toDomain() }.getOrNull() }
            }
        }

    override suspend fun getTotals(filter: RecordPageFilter): Result<RecordTotals> =
        withContext(dispatcher) {
            catchingResult {
                val search = filter.searchArgs()
                val row =
                    queries
                        .selectTotals(
                            kind = filter.kind?.storedKind(),
                            anyCategory = if (filter.categoryIds.isEmpty()) 1L else 0L,
                            categoryIds = filter.categoryIds.map { it.value },
                            currency = filter.currency?.code,
                            fromMillis = filter.fromEpochMillis,
                            toMillis = filter.toEpochMillis,
                            query = search.query,
                            searchCategoryIds = search.categoryIds,
                            searchSplitIds = search.splitIds,
                            amountQuery = search.amount,
                        ).executeAsOne()
                RecordTotals(spentCents = row.spentCents, incomeCents = row.incomeCents, count = row.entries.toInt())
            }
        }

    override suspend fun getLatestBefore(
        epochMillis: Long,
        filter: RecordPageFilter,
    ): Result<Long?> =
        when (
            val page = getRecordsPage(filter.copy(fromEpochMillis = null, toEpochMillis = epochMillis - 1), null, 1)
        ) {
            is Result.Success -> Result.Success(page.data.firstOrNull()?.recordedAtEpochMillis)
            is Result.Error -> page
        }

    override suspend fun getCurrencies(): Result<List<CurrencyCode>> =
        withContext(dispatcher) {
            catchingResult { queries.selectCurrencies().executeAsList().map(::CurrencyCode) }
        }

    override suspend fun restore(record: FinanceRecord): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                database.transaction { database.writeRecord(record) }
                Unit
            }
        }

    private fun RecordPageFilter.searchArgs(): SearchArgs {
        val text = query?.trim().orEmpty()
        if (text.isEmpty()) return SearchArgs()
        return SearchArgs(
            query = escapeLike(text),
            categoryIds = searchCategoryIds.map { it.value },
            splitIds =
                queries
                    .selectSplitNames()
                    .executeAsList()
                    .filter { row -> listOf(row.title, row.person_name).any { it.contains(text, ignoreCase = true) } }
                    .map { it.id }
                    .distinct(),
            amount = amountQuery?.takeIf { it.isNotEmpty() }?.let(::escapeLike),
        )
    }

    override suspend fun existsByCategory(categoryId: CategoryId): Result<Boolean> =
        withContext(dispatcher) {
            catchingResult { queries.existsByCategory(categoryId.value).executeAsOne() }
        }

    override fun observeChangeSignal(): Flow<RecordChangeSignal> =
        queries
            .countAndLastUpdate()
            .asFlow()
            .mapToOne(dispatcher)
            .map { RecordChangeSignal(count = it.total, lastUpdatedAtEpochMillis = it.lastUpdatedAt) }
}

private class SearchArgs(
    val query: String? = null,
    val categoryIds: List<String> = emptyList(),
    val splitIds: List<String> = emptyList(),
    val amount: String? = null,
)

/** Makes `%`, `_` and `\` in a search match themselves; the queries use `ESCAPE '\'`. */
private fun escapeLike(text: String): String =
    text
        .replace("\\", "\\\\")
        .replace("%", "\\%")
        .replace("_", "\\_")
