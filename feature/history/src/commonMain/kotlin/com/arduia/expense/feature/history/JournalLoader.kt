package com.arduia.expense.feature.history

import com.arduia.expense.data.LoanRepository
import com.arduia.expense.data.RecordPageCursor
import com.arduia.expense.data.RecordTotals
import com.arduia.expense.data.Result
import com.arduia.expense.date.CalendarStart
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.UNCATEGORIZED_CATEGORY_ID
import com.arduia.expense.ui.design.DateSpan
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus

/** Reads one complete [JournalContent] or search result; any failed read fails the whole load. */
class JournalLoader(
    private val history: HistoryRepository,
    private val loans: LoanRepository,
    private val zone: TimeZone,
) {
    suspend fun week(
        weekStart: LocalDate,
        filter: JournalFilter,
        today: LocalDate,
        calendarStart: CalendarStart,
    ): JournalContent.Week {
        val loans = loans(filter)
        val week = weekStart..weekEnd(weekStart)
        val nearStart = weekStart.plus(-JournalWeek.DAYS_BESIDE_CENTRE, DateTimeUnit.DAY)
        val nearEnd = week.endInclusive.plus(JournalWeek.DAYS_BESIDE_CENTRE, DateTimeUnit.DAY)
        val nearRecords = history.getRecordsPage(filter.between(nearStart, nearEnd), null, Int.MAX_VALUE).orThrow()
        val nearLoans = loans.within(nearStart, nearEnd)
        val records = nearRecords.filter { JournalDates.dateOf(it.recordedAtEpochMillis, zone) in week }
        val weekLoans = nearLoans.within(week.start, week.endInclusive)
        val month = calendarStart.month(minOf(weekEnd(weekStart), maxOf(today, weekStart)))
        val latest = latestBefore(weekStart, filter, loans)
        return JournalContent.Week(
            weekStart = weekStart,
            filter = filter,
            days = journalDays(records, weekLoans, zone),
            totals = records.totals().plusLoans(weekLoans),
            month = month,
            monthSpentCents = monthSpentCents(month, filter),
            previousWeek = latest?.let { previousWeek(weekStart, filter, loans) },
            latestBefore = latest,
            isJournalEmpty = records.isEmpty() && weekLoans.isEmpty() && latest == null && count(JournalFilter()) == 0,
            daysWithEntries =
                (nearRecords.map { it.recordedAtEpochMillis } + nearLoans.map { it.recordedAtEpochMillis })
                    .map { JournalDates.dateOf(it, zone) }
                    .toSet(),
        )
    }

    /** [atLeast] keeps rows that were already on screen when a loaded range is read again. */
    suspend fun range(
        start: LocalDate,
        end: LocalDate,
        filter: JournalFilter,
        calendarStart: CalendarStart,
        atLeast: Int = 0,
    ): JournalContent.Range {
        val scope = filter.between(start, end)
        val page = page(scope, atLeast)
        val loans = loans(filter).within(start, end)
        val month = calendarStart.month(end)
        return JournalContent.Range(
            start = start,
            end = end,
            filter = filter,
            days = journalDays(page.records, loans.reachedBy(page), zone),
            totals = history.getTotals(scope).orThrow().plusLoans(loans),
            month = month,
            monthSpentCents = monthSpentCents(month, filter),
            endReached = page.endReached,
        )
    }

    suspend fun search(
        query: String,
        categoryLabels: Map<String, String>,
        range: ClosedRange<LocalDate>?,
        atLeast: Int = 0,
    ): JournalSearchResults {
        val term = query.trim()
        val amount = JournalSearchText.amountOf(term)
        val everything = JournalFilter()
        val scope =
            (range?.let { everything.between(it.start, it.endInclusive) } ?: everything.toHistoryFilter()).copy(
                query = term,
                searchCategoryIds =
                    categoryLabels
                        .filterValues { it.contains(term, ignoreCase = true) }
                        .keys
                        .map(::CategoryId)
                        .toSet(),
                amountQuery = amount,
            )
        val page = page(scope, atLeast)
        val loans =
            loans(everything)
                .let { all -> range?.let { all.within(it.start, it.endInclusive) } ?: all }
                .filter { it.matches(term, amount) }
        return JournalSearchResults(
            query = term,
            days = journalDays(page.records, loans.reachedBy(page), zone),
            totals = history.getTotals(scope).orThrow().plusLoans(loans),
            endReached = page.endReached,
        )
    }

    suspend fun count(
        filter: JournalFilter,
        range: ClosedRange<LocalDate>? = null,
    ): Int {
        val scope = range?.let { filter.between(it.start, it.endInclusive) } ?: filter.toHistoryFilter()
        val loans = loans(filter).let { all -> range?.let { all.within(it.start, it.endInclusive) } ?: all }
        return history.getTotals(scope).orThrow().count + loans.size
    }

    suspend fun currencies(): List<String> = history.getCurrencies().orThrow().map { it.code }

    suspend fun hasUncategorized(): Boolean = history.hasAnyRecordIn(CategoryId(UNCATEGORIZED_CATEGORY_ID)).orThrow()

    private suspend fun monthSpentCents(
        month: DateSpan,
        filter: JournalFilter,
    ): Long = history.getTotals(filter.between(month.start, month.end)).orThrow().spentCents

    private suspend fun previousWeek(
        weekStart: LocalDate,
        filter: JournalFilter,
        loans: List<Loan>,
    ): JournalWeekSummary {
        val start = JournalWeek.shiftWeeks(weekStart, -1)
        val totals = history.getTotals(filter.between(start, weekEnd(start))).orThrow()
        return JournalWeekSummary(start, totals.spentCents, totals.count + loans.within(start, weekEnd(start)).size)
    }

    private suspend fun latestBefore(
        weekStart: LocalDate,
        filter: JournalFilter,
        loans: List<Loan>,
    ): LocalDate? {
        val before = JournalDates.startMillis(weekStart, zone)
        val record = history.getLatestBefore(before, filter.toHistoryFilter()).orThrow()
        val loan = loans.map { it.recordedAtEpochMillis }.filter { it < before }.maxOrNull()
        return listOfNotNull(record, loan).maxOrNull()?.let { JournalDates.dateOf(it, zone) }
    }

    /** A page always ends with a finished day, so no day total is ever partial (REQ-HIS-2 R4). */
    private suspend fun page(
        scope: RecordHistoryFilter,
        atLeast: Int,
    ): Page {
        val limit = maxOf(atLeast, PAGE_SIZE)
        val first = history.getRecordsPage(scope, null, limit).orThrow()
        val last = first.lastOrNull()
        if (last == null || first.size < limit) return Page(first, endReached = true)
        val dayStart = JournalDates.startMillis(JournalDates.dateOf(last.recordedAtEpochMillis, zone), zone)
        val restOfDay =
            history
                .getRecordsPage(
                    filter = scope.copy(fromEpochMillis = maxOf(dayStart, scope.fromEpochMillis ?: dayStart)),
                    cursor = RecordPageCursor(last.recordedAtEpochMillis, last.id),
                    limit = Int.MAX_VALUE,
                ).orThrow()
        return Page(first + restOfDay, endReached = false, reachedMillis = dayStart)
    }

    private suspend fun loans(filter: JournalFilter): List<Loan> = loans.getAll().orThrow().filter(filter::includes)

    private fun JournalFilter.between(
        start: LocalDate,
        end: LocalDate,
    ): RecordHistoryFilter =
        toHistoryFilter().copy(
            fromEpochMillis = JournalDates.startMillis(start, zone),
            toEpochMillis = JournalDates.endMillis(end, zone),
        )

    private fun List<Loan>.within(
        start: LocalDate,
        end: LocalDate,
    ): List<Loan> = filter { JournalDates.dateOf(it.recordedAtEpochMillis, zone) in start..end }

    private fun List<Loan>.reachedBy(page: Page): List<Loan> = filter { page.endReached || it.recordedAtEpochMillis >= page.reachedMillis }

    private fun Loan.matches(
        term: String,
        amount: String?,
    ): Boolean =
        personName.contains(term, ignoreCase = true) ||
            note?.contains(term, ignoreCase = true) == true ||
            (amount != null && money.amount.toPlainDecimal().contains(amount))

    private fun Amount.toPlainDecimal(): String = "${valueInCents / CENTS}.${(valueInCents % CENTS).toString().padStart(2, '0')}"

    private fun RecordTotals.plusLoans(loans: List<Loan>) = copy(count = count + loans.size)

    private class Page(
        val records: List<FinanceRecord>,
        val endReached: Boolean,
        val reachedMillis: Long = Long.MIN_VALUE,
    )

    companion object {
        const val PAGE_SIZE = 40
        private const val CENTS = 100

        fun weekEnd(weekStart: LocalDate): LocalDate = JournalWeek.days(weekStart).last()
    }
}

internal class JournalReadException(
    message: String,
    cause: Throwable?,
) : Exception(message, cause)

private fun <T> Result<T>.orThrow(): T =
    when (this) {
        is Result.Success -> data
        is Result.Error -> throw JournalReadException(message, cause)
    }
