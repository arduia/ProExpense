package com.arduia.expense.date

import com.arduia.expense.ui.design.DateSpan
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// REQ-MORE-4 R4, R7, R8 — one rule for every week and month in the app.
class CalendarStartTest {
    private fun day(text: String) = LocalDate.parse(text)

    private fun span(
        start: String,
        end: String,
    ) = DateSpan(day(start), day(end))

    private fun month(
        monthDay: Int,
        on: String,
    ) = CalendarStart(firstDayOfWeek = 1, monthDay = monthDay).month(day(on))

    @Test
    fun weekHoldsTheDayAndStartsOnTheChosenOne() {
        assertEquals(span("2026-05-18", "2026-05-24"), CalendarStart(1).week(day("2026-05-21")))
        assertEquals(span("2026-05-17", "2026-05-23"), CalendarStart(7).week(day("2026-05-21")))
        assertEquals(span("2026-05-16", "2026-05-22"), CalendarStart(6).week(day("2026-05-21")))
    }

    @Test
    fun theFirstAndLastDayOfAWeekStayInIt() {
        assertEquals(span("2026-05-17", "2026-05-23"), CalendarStart(7).week(day("2026-05-17")))
        assertEquals(span("2026-05-17", "2026-05-23"), CalendarStart(7).week(day("2026-05-23")))
    }

    @Test
    fun dayOneIsTheCalendarMonth() {
        assertEquals(span("2026-05-01", "2026-05-31"), month(1, "2026-05-21"))
        assertTrue(CalendarStart(1).isCalendarMonth)
        assertFalse(CalendarStart(1, 15).isCalendarMonth)
    }

    @Test
    fun theChosenDayBeginsTheMonthAndTheDayBeforeEndsIt() {
        assertEquals(span("2026-05-15", "2026-06-14"), month(15, "2026-05-15"))
        assertEquals(span("2026-04-15", "2026-05-14"), month(15, "2026-05-14"))
    }

    @Test
    fun aMonthWithoutTheDayStartsOnItsLastDay() {
        assertEquals(span("2027-02-28", "2027-03-30"), month(31, "2027-03-01"))
        assertEquals(span("2028-02-29", "2028-03-30"), month(31, "2028-02-29"))
        assertEquals(span("2026-04-30", "2026-05-30"), month(31, "2026-05-21"))
        assertEquals(span("2027-01-30", "2027-02-27"), month(30, "2027-02-27"))
    }

    @Test
    fun aMonthCanCrossTheYear() {
        assertEquals(span("2026-12-15", "2027-01-14"), month(15, "2027-01-03"))
    }

    @Test
    fun everyDayBelongsToExactlyOneMonth_forEveryStartDay() {
        for (monthDay in 1..31) {
            val rule = CalendarStart(1, monthDay)
            var day = day("2027-01-01")
            var last = rule.month(day)
            while (day <= day("2028-12-31")) {
                val month = rule.month(day)
                assertTrue(day in month.start..month.end, "day $monthDay, $day")
                if (month != last) {
                    assertEquals(last.end.plus(1, DateTimeUnit.DAY), month.start, "gap or overlap, day $monthDay")
                    last = month
                }
                day = day.plus(1, DateTimeUnit.DAY)
            }
        }
    }

    @Test
    fun monthsAreFoundByTheCalendarMonthTheyStartIn() {
        assertEquals(span("2027-02-28", "2027-03-30"), CalendarStart(1, 31).monthStartingIn(2027, 2))
        assertEquals(span("2026-12-15", "2027-01-14"), CalendarStart(1, 15).monthStartingIn(2026, 12))
    }

    @Test
    fun anUnknownDayIsRefused() {
        assertFailsWith<IllegalArgumentException> { CalendarStart(0) }
        assertFailsWith<IllegalArgumentException> { CalendarStart(1, 32) }
    }
}
