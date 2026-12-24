package com.arduia.expense.feature.reports

import com.arduia.expense.domain.RecordType
import com.arduia.expense.ui.design.DateSpan
import kotlinx.datetime.LocalDate

/** A week the Choose dates sheet offers, with what it cost. */
data class ReportWeek(
    val period: ReportPeriod,
    val spentCents: Long,
)

/** Everything Choose dates needs (REQ-REP-2 R2): from the first entry to today, nothing outside. */
data class ReportDates(
    val allowed: DateSpan,
    /** Newest first; the first one is the running week. */
    val weeks: List<ReportWeek>,
    /** The newest day with an entry, where an empty period can lead (C28). */
    val latestEntryDay: LocalDate?,
) {
    val years: List<Int> get() = (allowed.start.year..allowed.end.year).toList()

    /** The month or year has at least one day the sheet may offer. */
    fun offers(period: ReportPeriod): Boolean = period.end >= allowed.start && period.start <= allowed.end
}

internal fun ReportInputs.dates(firstDayOfWeek: Int): ReportDates {
    val allowed = DateSpan(firstDay ?: today, today)
    val spent =
        personal
            .filter { it.record.type == RecordType.EXPENSE }
            .groupBy { ReportPeriod.week(it.day, firstDayOfWeek).start }
            .mapValues { (_, entries) -> entries.sumOf { it.record.homeCurrencyMoney.amount.valueInCents } }
    val weeks =
        generateSequence(ReportPeriod.week(today, firstDayOfWeek)) { it.previous() }
            .takeWhile { it.end >= allowed.start }
            .map { ReportWeek(it, spent[it.start] ?: 0) }
            .toList()
    return ReportDates(allowed, weeks, latestEntryDay)
}
