package com.arduia.expense.data

import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordKindFilter
import kotlinx.coroutines.flow.Flow

/**
 * SQL-pushdown filter for [FinanceRecordRepository.getRecordsPage] and
 * [FinanceRecordRepository.getTotals] — every field is a predicate that's skipped when null or empty.
 */
data class RecordPageFilter(
    // Any of these categories; ignored when [kind] is SPLIT or LOAN. Also excludes Split/Loan records
    // even though they're bookkeeped under a sentinel category id (see RecordKind) — a "Shopping"
    // filter should only ever return genuine Shopping expenses.
    val categoryIds: Set<CategoryId> = emptySet(),
    val kind: RecordKindFilter? = null,
    val fromEpochMillis: Long? = null,
    val toEpochMillis: Long? = null,
    val currency: CurrencyCode? = null,
    // Matched as plain text against the note and the names of linked people, splits and plans.
    val query: String? = null,
    // Categories whose shown name matches [query]; names are localised, so the caller resolves them.
    val searchCategoryIds: Set<CategoryId> = emptySet(),
    // [query] as a plain decimal ("1234.5") when it can be an amount.
    val amountQuery: String? = null,
)

/** Totals in home currency of every record a filter matches, not only the loaded page. */
data class RecordTotals(
    val spentCents: Long = 0,
    val incomeCents: Long = 0,
    val count: Int = 0,
)

/** Keyset pagination cursor — the last row of the previous page. `null` requests the first page. */
data class RecordPageCursor(
    val recordedAtEpochMillis: Long,
    val recordId: RecordId,
)

/** Cheap change signal so a paged view can tell "something changed" apart from "load everything again". */
data class RecordChangeSignal(
    val count: Long,
    val lastUpdatedAtEpochMillis: Long,
)

interface FinanceRecordRepository {
    suspend fun getAll(): Result<List<FinanceRecord>>

    suspend fun getById(id: RecordId): Result<FinanceRecord?>

    suspend fun upsert(record: FinanceRecord): Result<Unit>

    suspend fun delete(id: RecordId): Result<Unit>

    /** Live, ordered view of every record — backs auto-updating screens (Home, Journal). */
    fun observeAll(): Flow<List<FinanceRecord>>

    /**
     * Re-derives the stored record's checksum and compares it to the persisted one.
     * `Success(true)` = intact; `Success(false)` = tampered/corrupt or no checksum; `Error` when the
     * record is missing or the read fails.
     */
    suspend fun verifyIntegrity(id: RecordId): Result<Boolean>

    /** Keyset-paginated, filter-pushdown page of records ordered by recorded_at DESC, id DESC. */
    suspend fun getRecordsPage(
        filter: RecordPageFilter = RecordPageFilter(),
        cursor: RecordPageCursor? = null,
        limit: Int,
    ): Result<List<FinanceRecord>>

    suspend fun getTotals(filter: RecordPageFilter): Result<RecordTotals> = unsupported()

    /** When the newest record before [epochMillis] that matches [filter] was recorded, or null when there is none. */
    suspend fun getLatestBefore(
        epochMillis: Long,
        filter: RecordPageFilter = RecordPageFilter(),
    ): Result<Long?> = unsupported()

    /** Every currency at least one record was entered in. */
    suspend fun getCurrencies(): Result<List<CurrencyCode>> = unsupported()

    /**
     * Puts a just-deleted [record] back (Undo) and withdraws its deletion, so a later sync keeps it.
     * A repeat rule or plan item link that the delete released is not restored.
     */
    suspend fun restore(record: FinanceRecord): Result<Unit> = unsupported()

    /** Whether any record is currently assigned to [categoryId] — backs the Uncategorized filter chip. */
    suspend fun existsByCategory(categoryId: CategoryId): Result<Boolean>

    /** Live (count, lastUpdatedAt) signal — lets a paged view detect mutations without re-fetching everything. */
    fun observeChangeSignal(): Flow<RecordChangeSignal>
}

private fun unsupported(): Result.Error = Result.Error("Not supported by this repository")
