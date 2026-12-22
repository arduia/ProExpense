package com.arduia.expense.feature.history

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * Week-strip arithmetic for the Journal (US-HIS-8 Scenarios 4–5). Weeks run Monday to Sunday.
 */
object JournalWeek {
    fun weekStart(date: LocalDate): LocalDate = date.minus(date.dayOfWeek.isoDayNumber - 1, DateTimeUnit.DAY)

    fun days(weekStart: LocalDate): List<LocalDate> {
        val offsets = 0 until DAYS_IN_WEEK
        return offsets.map { weekStart.plus(it, DateTimeUnit.DAY) }
    }

    fun shiftWeeks(
        weekStart: LocalDate,
        weeks: Int,
    ): LocalDate = weekStart.plus(weeks * DAYS_IN_WEEK, DateTimeUnit.DAY)

    fun canGoForward(
        weekStart: LocalDate,
        today: LocalDate,
    ): Boolean = weekStart < weekStart(today)

    fun isCurrentWeek(
        weekStart: LocalDate,
        today: LocalDate,
    ): Boolean = weekStart == weekStart(today)

    /** One week toward [direction] (-1 back, +1 forward); forward never passes the week holding [today]. */
    fun stepWeek(
        weekStart: LocalDate,
        direction: Int,
        today: LocalDate,
    ): LocalDate = if (direction > 0 && !canGoForward(weekStart, today)) weekStart else shiftWeeks(weekStart, direction)

    /** [date] as the UTC midnight [com.arduia.expense.ui.design.DateFormatter] labels are read from. */
    fun utcMidnightMillis(date: LocalDate): Long = date.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

    private const val DAYS_IN_WEEK = 7
}
