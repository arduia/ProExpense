package com.arduia.expense.feature.history.ui

import com.arduia.expense.feature.history.JournalDates
import com.arduia.expense.feature.history.JournalWeek
import com.arduia.expense.ui.design.DateZone
import com.arduia.expense.ui.design.PlatformDateFormatter
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** The Journal's dates as text; the year shows only when it is not [today]'s. */
internal object JournalLabels {
    fun date(
        day: LocalDate,
        today: LocalDate,
    ): String = short(day, withYear = day.year != today.year)

    /** "May 18 – 24", "Apr 27 – May 3", "Dec 29 – Jan 4, 2026": the year once, so the label stays short. */
    fun week(
        weekStart: LocalDate,
        today: LocalDate,
    ): String {
        val end = JournalWeek.days(weekStart).last()
        return when {
            weekStart.monthNumber != end.monthNumber ->
                "${short(weekStart, withYear = false)} – " +
                    short(end, withYear = weekStart.year != today.year || end.year != today.year)
            end.year == today.year -> "${short(weekStart, withYear = false)} – ${end.dayOfMonth}"
            else -> "${short(weekStart, withYear = false)} – ${end.dayOfMonth}, ${end.year}"
        }
    }

    fun span(
        start: LocalDate,
        end: LocalDate,
        today: LocalDate,
    ): String {
        val withYear = start.year != today.year || end.year != today.year
        return "${short(start, withYear)} – ${short(end, withYear)}"
    }

    fun month(
        month: LocalDate,
        today: LocalDate,
    ): String {
        val pattern = if (month.year == today.year) "LLLL" else "LLLL yyyy"
        return SimpleDateFormat(pattern, Locale.US).format(Date(midday(month)))
    }

    /** "Today · May 21", "Tue · May 19". */
    fun dayTitle(
        day: LocalDate,
        today: LocalDate,
    ): String {
        val label = PlatformDateFormatter.dayLabel(midday(day), midday(today))
        return when {
            day == today || day == today.minus(1, DateTimeUnit.DAY) -> "$label · ${date(day, today)}"
            day.year != today.year -> "$label, ${day.year}"
            else -> label
        }
    }

    private fun short(
        day: LocalDate,
        withYear: Boolean,
    ) = PlatformDateFormatter.shortDateLabel(JournalWeek.utcMidnightMillis(day), DateZone.Utc, withYear)

    private fun midday(day: LocalDate): Long = JournalDates.startMillis(day, TimeZone.currentSystemDefault()) + HALF_DAY_MILLIS

    private const val HALF_DAY_MILLIS = 12 * 60 * 60 * 1000L
}
