package com.arduia.expense.feature.history

import com.arduia.expense.data.RecordTotals
import com.arduia.expense.date.CalendarStart
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.RecordKindFilter
import com.arduia.expense.domain.RecordType
import com.arduia.expense.ui.design.DateSpan
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

/**
 * The one spending rule (REQ-HIS-2 R3): expenses in home currency, as Home and Reports count them.
 * Income is shown beside it and never added.
 */
fun spendingInHomeCents(records: List<FinanceRecord>): Long = centsOf(records, RecordType.EXPENSE)

fun incomeInHomeCents(records: List<FinanceRecord>): Long = centsOf(records, RecordType.INCOME)

private fun centsOf(
    records: List<FinanceRecord>,
    type: RecordType,
): Long = records.filter { it.type == type }.sumOf { it.homeCurrencyMoney.amount.valueInCents }

fun List<FinanceRecord>.totals() = RecordTotals(spendingInHomeCents(this), incomeInHomeCents(this), size)

/** Calendar days to the stored instants and back, in the phone's time zone (REQ-HIS-2 R2). */
object JournalDates {
    fun startMillis(
        day: LocalDate,
        zone: TimeZone,
    ): Long = day.atStartOfDayIn(zone).toEpochMilliseconds()

    /** The last millisecond of [day]: the stored filter includes both ends. */
    fun endMillis(
        day: LocalDate,
        zone: TimeZone,
    ): Long = startMillis(day.plus(1, DateTimeUnit.DAY), zone) - 1

    fun dateOf(
        epochMillis: Long,
        zone: TimeZone,
    ): LocalDate {
        val instant = Instant.fromEpochMilliseconds(epochMillis)
        return instant.toLocalDateTime(zone).date
    }
}

/** What the Journal is narrowed to; survives a week change and clears on leaving the tab. */
data class JournalFilter(
    val kind: RecordKindFilter? = null,
    val categoryIds: Set<String> = emptySet(),
    val currency: String? = null,
) {
    val activeCount: Int
        get() = listOfNotNull(kind, currency).size + if (kind.dropsCategories) 0 else categoryIds.size
    val isActive: Boolean get() = activeCount > 0

    /** A category chip narrows to that category alone; the only chosen one lets go again. */
    fun toggleOnly(categoryId: String): JournalFilter =
        when {
            kind.dropsCategories -> copy(kind = null, categoryIds = setOf(categoryId))
            categoryIds == setOf(categoryId) -> copy(categoryIds = emptySet())
            else -> copy(categoryIds = setOf(categoryId))
        }

    /** Loans kept out of the records have no category and only a loan kind. */
    fun includes(loan: Loan): Boolean =
        !loan.recordAsTransaction &&
            (kind == RecordKindFilter.LOAN || (kind == null && categoryIds.isEmpty())) &&
            (currency == null || loan.money.currency.code == currency)

    fun toHistoryFilter(): RecordHistoryFilter =
        RecordHistoryFilter(
            categoryIds = if (kind.dropsCategories) emptySet() else categoryIds.map(::CategoryId).toSet(),
            kind = kind,
            currency = currency?.let(::CurrencyCode),
        )
}

private val RecordKindFilter?.dropsCategories: Boolean get() = this?.ignoresCategories == true

/** One listed row: a record, or a loan that was kept out of the records and never counts in a total. */
sealed interface JournalEntry {
    val id: String
    val recordedAtEpochMillis: Long

    data class Record(
        val record: FinanceRecord,
    ) : JournalEntry {
        override val id: String get() = record.id.value
        override val recordedAtEpochMillis: Long get() = record.recordedAtEpochMillis
    }

    data class Loan(
        val loan: com.arduia.expense.domain.Loan,
    ) : JournalEntry {
        override val id: String get() = loan.id.value
        override val recordedAtEpochMillis: Long get() = loan.recordedAtEpochMillis
    }
}

data class JournalDay(
    val date: LocalDate,
    val entries: List<JournalEntry>,
    val spentCents: Long,
    val incomeCents: Long,
)

/** Newest day first, newest entry first within it. */
fun journalDays(
    records: List<FinanceRecord>,
    loans: List<Loan>,
    zone: TimeZone,
): List<JournalDay> =
    (records.map(JournalEntry::Record) + loans.map(JournalEntry::Loan))
        .sortedByDescending { it.recordedAtEpochMillis }
        .groupBy { JournalDates.dateOf(it.recordedAtEpochMillis, zone) }
        .map { (date, entries) ->
            val dayRecords = entries.filterIsInstance<JournalEntry.Record>().map { it.record }
            JournalDay(date, entries, spendingInHomeCents(dayRecords), incomeInHomeCents(dayRecords))
        }.sortedByDescending { it.date }

data class JournalWeekSummary(
    val weekStart: LocalDate,
    val spentCents: Long,
    val count: Int,
)

/**
 * One complete answer to what was asked for. The screen replaces the previous one only with another
 * complete one, so a list, its card and its totals always belong together.
 */
sealed interface JournalContent {
    val filter: JournalFilter
    val days: List<JournalDay>
    val totals: RecordTotals

    /** The user's month of the last shown day, and its spending. */
    val month: DateSpan
    val monthSpentCents: Long

    data class Week(
        val weekStart: LocalDate,
        override val filter: JournalFilter,
        override val days: List<JournalDay>,
        override val totals: RecordTotals,
        override val month: DateSpan,
        override val monthSpentCents: Long,
        /** Null when nothing matching is earlier. */
        val previousWeek: JournalWeekSummary?,
        val latestBefore: LocalDate?,
        /** No entry anywhere in the Journal, whatever the week or filter. */
        val isJournalEmpty: Boolean,
        /** Also covers the days of the weeks beside it that the day spinner can show; no total counts those. */
        val daysWithEntries: Set<LocalDate>,
    ) : JournalContent

    data class Range(
        val start: LocalDate,
        val end: LocalDate,
        override val filter: JournalFilter,
        override val days: List<JournalDay>,
        override val totals: RecordTotals,
        override val month: DateSpan,
        override val monthSpentCents: Long,
        val endReached: Boolean,
    ) : JournalContent
}

data class JournalSearchResults(
    val query: String,
    val days: List<JournalDay>,
    val totals: RecordTotals,
    val endReached: Boolean,
)

/** [results] stay those of the last finished search while [query] moves on. */
data class JournalSearch(
    val query: String = "",
    val results: JournalSearchResults? = null,
    val failed: Boolean = false,
) {
    val isSettled: Boolean get() = results != null && results.query == query.trim()
}

data class JournalUiState(
    val today: LocalDate,
    /** What [content] was read with: it changes together with the content, never before it (REQ-MORE-4 C15). */
    val calendarStart: CalendarStart,
    val content: JournalContent? = null,
    /** The day asked for in the middle of the day spinner; ahead of [content] while its week is being read. */
    val centre: LocalDate = today,
    /** Counts the failed reads that sent [centre] back, so the day spinner returns even when the day reads the same. */
    val centreReturns: Int = 0,
    /** The one day [content] is narrowed to; null shows the whole week. */
    val selectedDay: LocalDate? = null,
    /** Set only while there is nothing to show instead. */
    val loadFailed: Boolean = false,
    /** A reload failed while earlier content stays on screen; shown once as a message. */
    val reloadFailed: Boolean = false,
    val isLoadingMore: Boolean = false,
    /** Null while search is closed. */
    val search: JournalSearch? = null,
    val currencies: List<String> = emptyList(),
    val hasUncategorized: Boolean = false,
)
