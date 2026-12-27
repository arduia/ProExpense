package com.arduia.expense.feature.history

import com.arduia.expense.data.LoanRepository
import com.arduia.expense.data.RecentSearchRepository
import com.arduia.expense.data.RecordChangeSignal
import com.arduia.expense.data.RecordPageCursor
import com.arduia.expense.data.Result
import com.arduia.expense.date.CalendarStart
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.domain.LoanId
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordKindFilter
import com.arduia.expense.domain.RecordType
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

internal val bangkok = TimeZone.of("Asia/Bangkok")

/** What every Journal had before the user could choose: Monday and the 1st. */
internal val monday = CalendarStart(firstDayOfWeek = 1)

/** Wednesday; its week runs May 18–24. */
internal val today = LocalDate(2026, 5, 20)
internal val thisWeek = LocalDate(2026, 5, 18)
internal val lastWeek = LocalDate(2026, 5, 11)

internal fun at(
    date: LocalDate,
    hour: Int = 12,
    minute: Int = 0,
    zone: TimeZone = bangkok,
): Long = LocalDateTime(date.year, date.monthNumber, date.dayOfMonth, hour, minute).toInstant(zone).toEpochMilliseconds()

internal fun entry(
    id: String,
    millis: Long,
    cents: Long = 1_000,
    category: String = "food",
    note: String? = null,
    type: RecordType = RecordType.EXPENSE,
    currency: String = "USD",
) = FinanceRecord(
    id = RecordId(id),
    money = Money(Amount(cents), CurrencyCode(currency)),
    homeCurrencyMoney = Money(Amount(cents), CurrencyCode("USD")),
    categoryId = CategoryId(category),
    type = type,
    note = note,
    recordedAtEpochMillis = millis,
)

internal fun loan(
    id: String,
    millis: Long,
    person: String = "Aiko",
    recorded: Boolean = false,
) = Loan(
    id = LoanId(id),
    personName = person,
    money = Money(Amount(5_000), CurrencyCode("USD")),
    direction = LoanDirection.OWED_TO_ME,
    recordedAtEpochMillis = millis,
    recordAsTransaction = recorded,
)

/** Matches like the stored query; [gate] holds every read open so the in-between state really exists. */
internal class FakeJournalHistory(
    vararg initial: FinanceRecord,
) : HistoryRepository {
    var records: List<FinanceRecord> = initial.toList()
    var gate: CompletableDeferred<Unit>? = null
    var fails = false
    var currencies = listOf("USD")
    val signal = MutableStateFlow(RecordChangeSignal(0, 0))

    fun changeTo(next: List<FinanceRecord>) {
        records = next
        signal.update { RecordChangeSignal(it.count + 1, it.count + 1) }
    }

    override suspend fun getRecords(filter: RecordHistoryFilter): Result<List<FinanceRecord>> = getRecordsPage(filter, null, Int.MAX_VALUE)

    override suspend fun getSummary(
        period: SummaryPeriod,
        anchorEpochMillis: Long,
    ): Result<RecordSummary> = Result.Error("unused")

    override suspend fun getRecordsPage(
        filter: RecordHistoryFilter,
        cursor: RecordPageCursor?,
        limit: Int,
    ): Result<List<FinanceRecord>> {
        gate?.await()
        if (fails) return Result.Error("disk")
        return Result.Success(
            records
                .filter { matches(it, filter) }
                .sortedWith(compareByDescending<FinanceRecord> { it.recordedAtEpochMillis }.thenByDescending { it.id.value })
                .filter { cursor == null || it.isAfter(cursor) }
                .take(limit),
        )
    }

    private fun FinanceRecord.isAfter(cursor: RecordPageCursor) =
        recordedAtEpochMillis < cursor.recordedAtEpochMillis ||
            (recordedAtEpochMillis == cursor.recordedAtEpochMillis && id.value < cursor.recordId.value)

    private fun matches(
        record: FinanceRecord,
        filter: RecordHistoryFilter,
    ): Boolean {
        val term = filter.query
        val amount = filter.amountQuery
        val cents = record.money.amount.valueInCents
        val found =
            term.isNullOrBlank() ||
                record.note?.contains(term, ignoreCase = true) == true ||
                record.categoryId in filter.searchCategoryIds ||
                (amount != null && "${cents / 100}.${(cents % 100).toString().padStart(2, '0')}".contains(amount))
        val kind =
            when (filter.kind) {
                RecordKindFilter.SPENT -> record.type == RecordType.EXPENSE
                RecordKindFilter.INCOME -> record.type == RecordType.INCOME
                RecordKindFilter.SPLIT, RecordKindFilter.LOAN -> false
                null -> true
            }
        return found &&
            kind &&
            (filter.categoryIds.isEmpty() || record.categoryId in filter.categoryIds) &&
            (filter.currency == null || record.money.currency == filter.currency) &&
            record.recordedAtEpochMillis >= (filter.fromEpochMillis ?: Long.MIN_VALUE) &&
            record.recordedAtEpochMillis <= (filter.toEpochMillis ?: Long.MAX_VALUE)
    }

    override suspend fun getCurrencies(): Result<List<CurrencyCode>> = Result.Success(currencies.map(::CurrencyCode))

    override suspend fun hasAnyRecordIn(categoryId: CategoryId): Result<Boolean> =
        Result.Success(records.any { it.categoryId == categoryId })

    override fun observeChangeSignal(): Flow<RecordChangeSignal> = signal
}

internal class FakeLoans(
    private vararg val loans: Loan,
) : LoanRepository {
    override suspend fun getAll(): Result<List<Loan>> = Result.Success(loans.toList())

    override suspend fun getById(id: LoanId): Result<Loan?> = Result.Success(loans.firstOrNull { it.id == id })

    override suspend fun upsert(loan: Loan): Result<Unit> = Result.Success(Unit)

    override suspend fun delete(id: LoanId): Result<Unit> = Result.Success(Unit)

    override suspend fun findByPersonName(personName: String): Result<List<Loan>> = Result.Success(emptyList())

    override fun observeAll(): Flow<List<Loan>> = flowOf(loans.toList())
}

internal class FakeRecents : RecentSearchRepository {
    val terms = MutableStateFlow(emptyList<String>())

    override fun observe(): Flow<List<String>> = terms

    override suspend fun remember(term: String): Result<Unit> = Result.Success(terms.update { listOf(term) + it })

    override suspend fun remove(term: String): Result<Unit> = Result.Success(terms.update { it - term })

    override suspend fun clear(): Result<Unit> = Result.Success(terms.update { emptyList() })
}

internal class FixedClock(
    var millis: Long = at(today, 15),
) : Clock {
    override fun now(): Instant = Instant.fromEpochMilliseconds(millis)
}
