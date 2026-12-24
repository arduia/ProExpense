package com.arduia.expense.feature.reports

import com.arduia.expense.ui.design.DateSpan
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

private const val DAYS_IN_WEEK = 7
private const val DECEMBER = 12
private const val LAST_DAY_OF_YEAR = 31

/** A custom range longer than this is drawn as months (REQ-REP-2 R4). */
private const val LONGEST_RANGE_IN_DAYS = 42

enum class ReportPeriodKind { Week, Month, Year, Custom }

/** What the page looks at: whole weeks, months and years, or a range of days the user chose (R2–R4). */
data class ReportPeriod(
    val kind: ReportPeriodKind,
    val span: DateSpan,
) {
    val start: LocalDate get() = span.start
    val end: LocalDate get() = span.end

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
        val before = previous().span
        if (kind == ReportPeriodKind.Custom || !isUnfinished(today)) return before
        val sameLength = before.start.plus(soFar(today).days - 1, DateTimeUnit.DAY)
        return DateSpan(before.start, minOf(sameLength, before.end))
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
            ReportPeriodKind.Month -> month(start.plus(by, DateTimeUnit.MONTH))
            ReportPeriodKind.Year -> year(start.year + by)
        }

    companion object {
        /** [firstDayOfWeek] is ISO: 1 Monday … 7 Sunday. */
        fun week(
            day: LocalDate,
            firstDayOfWeek: Int,
        ): ReportPeriod {
            val lead = (day.dayOfWeek.isoDayNumber - firstDayOfWeek + DAYS_IN_WEEK) % DAYS_IN_WEEK
            val first = day.minus(lead, DateTimeUnit.DAY)
            return ReportPeriod(
                ReportPeriodKind.Week,
                DateSpan(first, first.plus(DAYS_IN_WEEK - 1, DateTimeUnit.DAY)),
            )
        }

        fun month(day: LocalDate): ReportPeriod {
            val first = LocalDate(day.year, day.monthNumber, 1)
            val last = first.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY)
            return ReportPeriod(ReportPeriodKind.Month, DateSpan(first, last))
        }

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

/** The quick choices at the start of the dates row (R1). */
enum class ReportChip {
    ThisWeek,
    ThisMonth,
    LastMonth,
    ThisYear,
    ;

    fun periodFor(
        today: LocalDate,
        firstDayOfWeek: Int,
    ): ReportPeriod =
        when (this) {
            ThisWeek -> ReportPeriod.week(today, firstDayOfWeek)
            ThisMonth -> ReportPeriod.month(today)
            LastMonth -> ReportPeriod.month(today).previous()
            ThisYear -> ReportPeriod.year(today.year)
        }
}
