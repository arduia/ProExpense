package com.arduia.expense.ui.design

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

private const val SATURDAY = 6
private const val DAYS_PER_WEEK = 7
private const val DAYS_AROUND_TODAY = 6
private const val DECEMBER = 12
private const val LAST_DAY_OF_DECEMBER = 31

private fun LocalDate.plusDays(days: Int): LocalDate = plus(days, DateTimeUnit.DAY)

private fun monthSpan(first: LocalDate): DateSpan {
    val nextMonth = first.plus(1, DateTimeUnit.MONTH)
    return DateSpan(first, nextMonth.minus(1, DateTimeUnit.DAY))
}

/** One-tap ranges of the date range picker (REQ-UI-4 R6). */
enum class DateRangePreset {
    Today,
    ThisWeekend,
    NextWeekend,
    Next7Days,
    Last7Days,
    ThisMonth,
    LastMonth,
    ThisYear,
    ;

    fun rangeFor(today: LocalDate): DateSpan =
        when (this) {
            Today -> DateSpan(today, today)
            ThisWeekend -> thisWeekend(today)
            NextWeekend -> thisWeekend(today).end.let { DateSpan(it.plusDays(SATURDAY), it.plusDays(DAYS_PER_WEEK)) }
            Next7Days -> DateSpan(today, today.plusDays(DAYS_AROUND_TODAY))
            Last7Days -> DateSpan(today.plusDays(-DAYS_AROUND_TODAY), today)
            ThisMonth -> monthSpan(LocalDate(today.year, today.monthNumber, 1))
            LastMonth -> monthSpan(LocalDate(today.year, today.monthNumber, 1).minus(1, DateTimeUnit.MONTH))
            ThisYear -> DateSpan(LocalDate(today.year, 1, 1), LocalDate(today.year, DECEMBER, LAST_DAY_OF_DECEMBER))
        }

    /** Saturday and Sunday; on a Sunday only that Sunday is left. */
    private fun thisWeekend(today: LocalDate): DateSpan {
        val sunday = today.plusDays(DAYS_PER_WEEK - today.dayOfWeek.isoDayNumber)
        return DateSpan(maxOf(today, sunday.plusDays(-1)), sunday)
    }
}

/** Where the picker is used: which quick choices it offers and which end of a range it opens on (R6, R7). */
enum class DateRangeKind(
    val presets: List<DateRangePreset>,
    private val opensOnEnd: Boolean,
) {
    Plan(
        presets =
            listOf(
                DateRangePreset.Today,
                DateRangePreset.ThisWeekend,
                DateRangePreset.NextWeekend,
                DateRangePreset.Next7Days,
            ),
        opensOnEnd = false,
    ),
    History(
        presets =
            listOf(
                DateRangePreset.Today,
                DateRangePreset.Last7Days,
                DateRangePreset.ThisMonth,
                DateRangePreset.LastMonth,
                DateRangePreset.ThisYear,
            ),
        opensOnEnd = true,
    ),
    ;

    /** The day whose month is shown for [span]; a history range never opens past today's month. */
    fun focusDay(
        span: DateSpan,
        today: LocalDate,
    ): LocalDate = if (opensOnEnd) minOf(span.end, maxOf(today, span.start)) else span.start
}
