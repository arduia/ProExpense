package com.arduia.expense.date

import com.arduia.expense.ui.design.DateSpan
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * The one rule for where a week and a month start (REQ-MORE-4 R4, R8). [firstDayOfWeek] counts like
 * ISO, 1 for Monday to 7 for Sunday. A month without [monthDay] starts on its last day instead.
 */
data class CalendarStart(
    val firstDayOfWeek: Int,
    val monthDay: Int = FIRST_DAY,
) {
    init {
        require(firstDayOfWeek in 1..DAYS_IN_WEEK) { "No such week day: $firstDayOfWeek" }
        require(monthDay in FIRST_DAY..LAST_DAY) { "No such day of a month: $monthDay" }
    }

    /** True when months are named "May" and not by their dates. */
    val isCalendarMonth: Boolean get() = monthDay == FIRST_DAY

    fun week(day: LocalDate): DateSpan {
        val past = (day.dayOfWeek.ordinal + 1 - firstDayOfWeek + DAYS_IN_WEEK) % DAYS_IN_WEEK
        val start = day.minus(past, DateTimeUnit.DAY)
        return DateSpan(start, start.plus(DAYS_IN_WEEK - 1, DateTimeUnit.DAY))
    }

    /** The month [day] belongs to. */
    fun month(day: LocalDate): DateSpan {
        val sameMonth = LocalDate(day.year, day.monthNumber, FIRST_DAY)
        val first = if (startIn(sameMonth) <= day) sameMonth else sameMonth.minus(1, DateTimeUnit.MONTH)
        return monthStartingIn(first.year, first.monthNumber)
    }

    /** The month whose first day falls in calendar month [month] of [year]. */
    fun monthStartingIn(
        year: Int,
        month: Int,
    ): DateSpan {
        val calendarMonth = LocalDate(year, month, FIRST_DAY)
        val next = calendarMonth.plus(1, DateTimeUnit.MONTH)
        return DateSpan(startIn(calendarMonth), startIn(next).minus(1, DateTimeUnit.DAY))
    }

    private fun startIn(calendarMonth: LocalDate): LocalDate {
        val lastDay = calendarMonth.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY)
        return minOf(lastDay, calendarMonth.plus(monthDay - 1, DateTimeUnit.DAY))
    }

    companion object {
        const val FIRST_DAY = 1
        const val LAST_DAY = 31

        /** Every month has this day; a later one can fall back to the last day. */
        const val LAST_DAY_IN_EVERY_MONTH = 28
        private const val DAYS_IN_WEEK = 7
    }
}
