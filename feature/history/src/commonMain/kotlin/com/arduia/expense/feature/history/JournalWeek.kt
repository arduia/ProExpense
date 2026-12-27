package com.arduia.expense.feature.history

import com.arduia.expense.date.CalendarStart
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus

/**
 * Week-strip arithmetic for the Journal (US-HIS-8 Scenarios 4–5). A week starts on the ISO day the user chose
 * (REQ-MORE-4 R7).
 */
object JournalWeek {
    fun weekStart(
        date: LocalDate,
        firstDayOfWeek: Int,
    ): LocalDate = CalendarStart(firstDayOfWeek).week(date).start

    fun days(weekStart: LocalDate): List<LocalDate> {
        val offsets = 0 until DAYS_IN_WEEK
        return offsets.map { weekStart.plus(it, DateTimeUnit.DAY) }
    }

    fun shiftWeeks(
        day: LocalDate,
        weeks: Int,
    ): LocalDate = day.plus(weeks * DAYS_IN_WEEK, DateTimeUnit.DAY)

    fun canGoForward(
        weekStart: LocalDate,
        today: LocalDate,
    ): Boolean = days(weekStart).last() < today

    fun isCurrentWeek(
        weekStart: LocalDate,
        today: LocalDate,
    ): Boolean = today in days(weekStart)

    /** The same weekday one week toward [direction] (-1 back, +1 forward), never after [today]. */
    fun stepWeek(
        day: LocalDate,
        direction: Int,
        today: LocalDate,
        firstDayOfWeek: Int,
    ): LocalDate {
        val isLastWeek = direction > 0 && !canGoForward(weekStart(day, firstDayOfWeek), today)
        return if (isLastWeek) day else minOf(shiftWeeks(day, direction), today)
    }

    /** [date] as the UTC midnight [com.arduia.expense.ui.design.DateFormatter] labels are read from. */
    fun utcMidnightMillis(date: LocalDate): Long = date.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

    /** Seven days are in view, so three on each side of the centre. */
    const val DAYS_BESIDE_CENTRE = 3
    const val DAYS_IN_WEEK = 7
}
