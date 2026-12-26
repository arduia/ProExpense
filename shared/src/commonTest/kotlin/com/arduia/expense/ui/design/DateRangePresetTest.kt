package com.arduia.expense.ui.design

import com.arduia.expense.date.CalendarStart
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate

// REQ-UI-4 R6, R7: quick choices and the month the picker opens on.
class DateRangePresetTest {
    private val monday = CalendarStart(firstDayOfWeek = 1)

    private fun jun(day: Int) = LocalDate(2024, 6, day)

    private fun span(
        from: LocalDate,
        to: LocalDate,
    ) = DateSpan(from, to)

    @Test
    fun r6_weekendsFromEveryWeekday() {
        // Monday Jun 3 … Friday Jun 7, 2024
        (3..7).forEach { day ->
            assertEquals(span(jun(8), jun(9)), DateRangePreset.ThisWeekend.rangeFor(jun(day), monday), "Jun $day")
            assertEquals(span(jun(15), jun(16)), DateRangePreset.NextWeekend.rangeFor(jun(day), monday), "Jun $day")
        }
    }

    @Test
    fun r6_weekendOnSaturdayAndSunday() {
        assertEquals(span(jun(8), jun(9)), DateRangePreset.ThisWeekend.rangeFor(jun(8), monday))
        assertEquals(span(jun(9), jun(9)), DateRangePreset.ThisWeekend.rangeFor(jun(9), monday))
        assertEquals(span(jun(15), jun(16)), DateRangePreset.NextWeekend.rangeFor(jun(8), monday))
        assertEquals(span(jun(15), jun(16)), DateRangePreset.NextWeekend.rangeFor(jun(9), monday))
    }

    @Test
    fun r6_sevenDayRangesIncludeToday() {
        assertEquals(span(jun(28), LocalDate(2024, 7, 4)), DateRangePreset.Next7Days.rangeFor(jun(28), monday))
        assertEquals(span(LocalDate(2024, 5, 27), jun(2)), DateRangePreset.Last7Days.rangeFor(jun(2), monday))
        assertEquals(7, DateRangePreset.Next7Days.rangeFor(jun(28), monday).days)
        assertEquals(7, DateRangePreset.Last7Days.rangeFor(jun(2), monday).days)
    }

    @Test
    fun r6_monthsAndYearsAreWhole() {
        val march = LocalDate(2024, 3, 31)

        assertEquals(span(LocalDate(2024, 3, 1), march), DateRangePreset.ThisMonth.rangeFor(march, monday))
        assertEquals(
            span(LocalDate(2024, 2, 1), LocalDate(2024, 2, 29)),
            DateRangePreset.LastMonth.rangeFor(march, monday),
        )
        assertEquals(
            span(LocalDate(2023, 12, 1), LocalDate(2023, 12, 31)),
            DateRangePreset.LastMonth.rangeFor(LocalDate(2024, 1, 15), monday),
        )
        assertEquals(
            span(LocalDate(2024, 1, 1), LocalDate(2024, 12, 31)),
            DateRangePreset.ThisYear.rangeFor(march, monday),
        )
    }

    @Test
    fun r7_plansOpenOnTheStartAndTheJournalOnTheEnd() {
        val range = span(LocalDate(2024, 5, 27), jun(2))

        assertEquals(range.start, DateRangeKind.Plan.focusDay(range, today = jun(2)))
        assertEquals(range.end, DateRangeKind.History.focusDay(range, today = jun(2)))
    }

    @Test
    fun r7_aJournalRangeThatRunsPastTodayOpensOnToday() {
        val year = DateRangePreset.ThisYear.rangeFor(jun(2), monday)

        assertEquals(jun(2), DateRangeKind.History.focusDay(year, today = jun(2)))
        assertEquals(jun(20), DateRangeKind.History.focusDay(span(jun(20), jun(22)), today = jun(2)))
    }

    // REQ-MORE-4 R10: This month and Last month are the user's own months.
    @Test
    fun moreR10_monthsFollowTheChosenDay() {
        val payday = CalendarStart(firstDayOfWeek = 1, monthDay = 15)

        assertEquals(span(LocalDate(2024, 5, 15), jun(14)), DateRangePreset.ThisMonth.rangeFor(jun(14), payday))
        assertEquals(span(jun(15), LocalDate(2024, 7, 14)), DateRangePreset.ThisMonth.rangeFor(jun(15), payday))
        assertEquals(
            span(LocalDate(2024, 4, 15), LocalDate(2024, 5, 14)),
            DateRangePreset.LastMonth.rangeFor(jun(14), payday),
        )
        assertEquals(DateRangePreset.ThisYear.rangeFor(jun(2), monday), DateRangePreset.ThisYear.rangeFor(jun(2), payday))
    }

    @Test
    fun moreR4_lastMonthOfTheThirtyFirstEndsWhereThisOneStarts() {
        val last = CalendarStart(firstDayOfWeek = 1, monthDay = 31)
        val march = LocalDate(2024, 3, 31)

        assertEquals(span(LocalDate(2024, 2, 29), LocalDate(2024, 3, 30)), DateRangePreset.LastMonth.rangeFor(march, last))
    }
}
