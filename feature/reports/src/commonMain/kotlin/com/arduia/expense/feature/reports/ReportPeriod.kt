package com.arduia.expense.feature.reports

import com.arduia.expense.date.CalendarStart
import com.arduia.expense.ui.design.DateSpan
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

private const val MONDAY = 1
private const val DECEMBER = 12
private const val LAST_DAY_OF_YEAR = 31

/** A custom range longer than this is drawn as months (REQ-REP-2 R4). */
private const val LONGEST_RANGE_IN_DAYS = 42

enum class ReportPeriodKind { Week, Month, Year, Custom }

/** What the page looks at: whole weeks, months and years, or a range of days the user chose (R2–R4). */
data class ReportPeriod(
    val kind: ReportPeriodKind,
    val span: DateSpan,
    /** The day a [ReportPeriodKind.Month] starts on, so stepping from Feb 28 still finds Mar 31 (REQ-MORE-4 R4). */
    val monthStartsOn: Int = CalendarStart.FIRST_DAY,
) {
    val start: LocalDate get() = span.start
    val end: LocalDate get() = span.end

    /** Goes by its dates and not by one month's name (REQ-MORE-4 R14). */
    val isMonthByDates: Boolean get() = kind == ReportPeriodKind.Month && monthStartsOn != CalendarStart.FIRST_DAY

    /** The calendar shows one tile per month instead of one per day. */
    val showsMonths: Boolean
        get() = kind == ReportPeriodKind.Year || kind == ReportPeriodKind.Custom && span.days > LONGEST_RANGE_IN_DAYS

    fun previous(): ReportPeriod = step(-1)

    fun next(): ReportPeriod = step(1)

    /** The period before still reaches the first entry. */
    fun canGoBack(firstDay: LocalDate): Boolean = previous().end >= firstDay

    /** A whole week, month or year may still be running; a chosen range never passes today. */
    fun canGoForward(today: LocalDate): Boolean {
        val next = next()
        return (if (kind == ReportPeriodKind.Custom) next.end else next.start) <= today
    }

    fun isUnfinished(today: LocalDate): Boolean = today in span.start..span.end && today != span.end

    /** The days that have happened: an average divides by these (R10). */
    fun soFar(today: LocalDate): DateSpan = DateSpan(start, today.coerceIn(start, end))

    /** What this period is measured against (R9): the one before, or as many of its days as have passed here. */
    fun comparedWith(today: LocalDate): DateSpan {
        val passed = soFar(today).days
        val before = previous().span
        return when {
            kind == ReportPeriodKind.Custom ->
                DateSpan(start.minus(passed, DateTimeUnit.DAY), start.minus(1, DateTimeUnit.DAY))
            isUnfinished(today) ->
                DateSpan(before.start, minOf(before.start.plus(passed - 1, DateTimeUnit.DAY), before.end))
            else -> before
        }
    }

    /** The first day of every month the period touches. */
    fun months(): List<LocalDate> =
        generateSequence(LocalDate(start.year, start.monthNumber, 1)) { it.plus(1, DateTimeUnit.MONTH) }
            .takeWhile { it <= end }
            .toList()

    fun days(): List<LocalDate> = List(span.days) { start.plus(it, DateTimeUnit.DAY) }

    private fun step(by: Int): ReportPeriod =
        when (kind) {
            ReportPeriodKind.Week, ReportPeriodKind.Custom ->
                copy(
                    span =
                        DateSpan(
                            start.plus(by * span.days, DateTimeUnit.DAY),
                            end.plus(by * span.days, DateTimeUnit.DAY),
                        ),
                )
            ReportPeriodKind.Month -> {
                val inside = if (by < 0) start.minus(1, DateTimeUnit.DAY) else end.plus(1, DateTimeUnit.DAY)
                month(inside, monthStartsOn)
            }
            ReportPeriodKind.Year -> year(start.year + by)
        }

    companion object {
        /** [firstDayOfWeek] is ISO: 1 Monday … 7 Sunday. */
        fun week(
            day: LocalDate,
            firstDayOfWeek: Int,
        ): ReportPeriod = ReportPeriod(ReportPeriodKind.Week, CalendarStart(firstDayOfWeek).week(day))

        fun month(
            day: LocalDate,
            startsOn: Int = CalendarStart.FIRST_DAY,
        ): ReportPeriod {
            val span = CalendarStart(MONDAY, startsOn).month(day)
            return ReportPeriod(ReportPeriodKind.Month, span, monthStartsOn = startsOn)
        }

        /** The month whose first day falls in calendar month [month]: a tile of Choose dates (REQ-MORE-4 R14). */
        fun monthStartingIn(
            year: Int,
            month: Int,
            startsOn: Int,
        ): ReportPeriod =
            ReportPeriod(
                ReportPeriodKind.Month,
                CalendarStart(MONDAY, startsOn).monthStartingIn(year, month),
                monthStartsOn = startsOn,
            )

        fun year(year: Int): ReportPeriod =
            ReportPeriod(
                ReportPeriodKind.Year,
                DateSpan(LocalDate(year, 1, 1), LocalDate(year, DECEMBER, LAST_DAY_OF_YEAR)),
            )

        /** Swaps the two days when they come the wrong way round (R2). */
        fun custom(
            one: LocalDate,
            other: LocalDate,
        ): ReportPeriod = ReportPeriod(ReportPeriodKind.Custom, DateSpan(minOf(one, other), maxOf(one, other)))
    }
}

/** The week or month of the same days under another choice of first days; a year and a range stay (REQ-MORE-4 C15). */
internal fun ReportPeriod.under(
    calendarStart: CalendarStart,
    today: LocalDate,
): ReportPeriod {
    val day = maxOf(start, minOf(end, today))
    return when (kind) {
        ReportPeriodKind.Week -> ReportPeriod.week(day, calendarStart.firstDayOfWeek)
        ReportPeriodKind.Month -> ReportPeriod.month(day, calendarStart.monthDay)
        ReportPeriodKind.Year, ReportPeriodKind.Custom -> this
    }
}

/** The quick choices at the start of the dates row (R1). */
enum class ReportChip {
    ThisWeek,
    ThisMonth,
    LastMonth,
    ThisYear,
    ;

    fun periodFor(
        today: LocalDate,
        calendarStart: CalendarStart,
    ): ReportPeriod =
        when (this) {
            ThisWeek -> ReportPeriod.week(today, calendarStart.firstDayOfWeek)
            ThisMonth -> ReportPeriod.month(today, calendarStart.monthDay)
            LastMonth -> ReportPeriod.month(today, calendarStart.monthDay).previous()
            ThisYear -> ReportPeriod.year(today.year)
        }
}
