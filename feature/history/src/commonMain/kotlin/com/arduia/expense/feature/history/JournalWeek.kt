package com.arduia.expense.feature.history

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

/**
 * Week-strip arithmetic for the Journal (US-HIS-8 Scenarios 4–5). Weeks run Monday to Sunday.
 * Day selections are expressed as UTC-midnight instants — the same contract the date-range
 * picker and the Journal filter already use.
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
    ): LocalDate =
        if (direction > 0 && !canGoForward(weekStart, today)) weekStart else shiftWeeks(weekStart, direction)

    fun utcMidnightMillis(date: LocalDate): Long = date.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

    fun dateOfUtcMillis(epochMillis: Long): LocalDate {
        val instant = Instant.fromEpochMilliseconds(epochMillis)
        return instant.toLocalDateTime(TimeZone.UTC).date
    }

    /** The single day a range covers, or null when no range is set or it spans several days. */
    fun selectedDay(
        startEpochMillis: Long?,
        endEpochMillis: Long?,
    ): LocalDate? =
        if (startEpochMillis != null && startEpochMillis == endEpochMillis) {
            dateOfUtcMillis(startEpochMillis)
        } else {
            null
        }

    /** The range to apply when [day] is tapped: selects it, or clears when it is already selected. */
    fun toggle(
        day: LocalDate,
        selected: LocalDate?,
    ): Pair<Long, Long>? =
        if (day == selected) {
            null
        } else {
            val millis = utcMidnightMillis(day)
            millis to millis
        }

    private const val DAYS_IN_WEEK = 7
}
