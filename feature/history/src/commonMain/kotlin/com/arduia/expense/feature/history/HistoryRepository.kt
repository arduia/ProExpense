package com.arduia.expense.feature.history

import com.arduia.expense.data.RecordChangeSignal
import com.arduia.expense.data.RecordPageCursor
import com.arduia.expense.data.RecordTotals
import com.arduia.expense.data.Result
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.RecordKindFilter
import kotlinx.coroutines.flow.Flow

/** Splits and loans have no category: [kind] SPLIT or LOAN ignores [categoryIds] — see [RecordKindFilter]. */
data class RecordHistoryFilter(
    val categoryIds: Set<CategoryId> = emptySet(),
    val kind: RecordKindFilter? = null,
    val currency: CurrencyCode? = null,
    val fromEpochMillis: Long? = null,
    val toEpochMillis: Long? = null,
    val query: String? = null,
    /** Categories whose shown name matches [query]. */
    val searchCategoryIds: Set<CategoryId> = emptySet(),
    /** [query] as a plain decimal when it can be an amount. */
    val amountQuery: String? = null,
)

enum class SummaryPeriod {
    DAILY,
    WEEKLY,
    MONTHLY,
}

data class RecordSummary(
    val period: SummaryPeriod,
    val totalInHomeCurrency: Money,
    val recordCount: Int,
)

interface HistoryRepository {
    suspend fun getRecords(filter: RecordHistoryFilter = RecordHistoryFilter()): Result<List<FinanceRecord>>

    suspend fun getSummary(
        period: SummaryPeriod,
        anchorEpochMillis: Long,
    ): Result<RecordSummary>

    /** Keyset-paginated, filter-pushed-down Journal page — `cursor = null` requests the first page. */
    suspend fun getRecordsPage(
        filter: RecordHistoryFilter = RecordHistoryFilter(),
        cursor: RecordPageCursor? = null,
        limit: Int,
    ): Result<List<FinanceRecord>>

    /** Totals of every match in home currency, by the spending rule of [spendingInHomeCents]. */
    suspend fun getTotals(filter: RecordHistoryFilter): Result<RecordTotals> =
        when (val all = getRecordsPage(filter, null, Int.MAX_VALUE)) {
            is Result.Success -> Result.Success(all.data.totals())
            is Result.Error -> all
        }

    /** When the newest match before [epochMillis] was recorded; null when nothing is earlier. */
    suspend fun getLatestBefore(
        epochMillis: Long,
        filter: RecordHistoryFilter,
    ): Result<Long?> =
        when (
            val page = getRecordsPage(filter.copy(fromEpochMillis = null, toEpochMillis = epochMillis - 1), null, 1)
        ) {
            is Result.Success -> Result.Success(page.data.firstOrNull()?.recordedAtEpochMillis)
            is Result.Error -> page
        }

    /** Every currency entries were made in — the filter offers a currency only when there are several. */
    suspend fun getCurrencies(): Result<List<CurrencyCode>> = Result.Success(emptyList())

    /** Whether any record is currently assigned to [categoryId] — backs the Uncategorized filter chip. */
    suspend fun hasAnyRecordIn(categoryId: CategoryId): Result<Boolean>

    /** Live (count, lastUpdatedAt) signal a paged view can watch to know when to reload. */
    fun observeChangeSignal(): Flow<RecordChangeSignal>
}
