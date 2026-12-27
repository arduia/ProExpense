package com.arduia.expense.feature.reports

import com.arduia.expense.date.CalendarStart
import com.arduia.expense.ui.design.DateSpan
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private fun span(
    start: String,
    end: String,
) = DateSpan(day(start), day(end))

// REQ-REP-2 R1–R4, R9 · C2, C6, C7
class ReportPeriodTest {
    @Test
    fun aWeekStartsOnTheRegionsFirstDay() {
        assertEquals(span("2026-05-10", "2026-05-16"), ReportPeriod.week(day("2026-05-13"), SUNDAY).span)
        assertEquals(span("2026-05-11", "2026-05-17"), ReportPeriod.week(day("2026-05-13"), MONDAY).span)
        assertEquals(span("2026-05-10", "2026-05-16"), ReportPeriod.week(day("2026-05-10"), SUNDAY).span)
    }

    @Test
    fun steppingKeepsWholeMonthsAcrossYearsAndLeapDays() {
        assertEquals(span("2025-12-01", "2025-12-31"), ReportPeriod.month(day("2026-01-31")).previous().span)
        assertEquals(span("2024-02-01", "2024-02-29"), ReportPeriod.month(day("2024-01-31")).next().span)
        assertEquals(span("2025-01-01", "2025-12-31"), ReportPeriod.year(2026).previous().span)
    }

    @Test
    fun aCustomRangeMovesByItsOwnLengthAndSwapsWrongOrder() {
        val range = ReportPeriod.custom(day("2026-05-12"), day("2026-04-20"))
        assertEquals(span("2026-04-20", "2026-05-12"), range.span)
        assertEquals(span("2026-03-28", "2026-04-19"), range.previous().span)
        assertEquals(range, range.previous().next())
    }

    @Test
    fun stepsNeverPassTodayOrTheFirstEntry() {
        val may = ReportPeriod.month(day("2026-05-10"))
        assertFalse(may.canGoForward(day("2026-05-31")))
        assertTrue(may.previous().canGoForward(day("2026-05-10")))
        assertTrue(may.canGoBack(day("2026-04-30")))
        assertFalse(may.canGoBack(day("2026-05-01")))
        val range = ReportPeriod.custom(day("2026-05-01"), day("2026-05-10"))
        assertFalse(range.canGoForward(day("2026-05-19")))
        assertTrue(range.canGoForward(day("2026-05-20")))
    }

    @Test
    fun aFinishedPeriodIsComparedWithTheWholeOneBefore() {
        val may = ReportPeriod.month(day("2026-05-10"))
        assertEquals(span("2026-04-01", "2026-04-30"), may.comparedWith(day("2026-06-02")))
        assertEquals(span("2026-04-01", "2026-04-30"), may.comparedWith(day("2026-05-31")))
    }

    @Test
    fun anUnfinishedPeriodIsComparedWithTheSameNumberOfDays() {
        assertEquals(span("2026-04-01", "2026-04-10"), ReportPeriod.month(day("2026-05-10")).comparedWith(day("2026-05-10")))
        assertEquals(span("2025-01-01", "2025-05-31"), ReportPeriod.year(2026).comparedWith(day("2026-05-31")))
        // March 30 has no partner in February: the whole of February is used.
        assertEquals(span("2026-02-01", "2026-02-28"), ReportPeriod.month(day("2026-03-30")).comparedWith(day("2026-03-30")))
    }

    @Test
    fun aCustomRangeIsComparedWithTheDaysBeforeIt() {
        val range = ReportPeriod.custom(day("2026-04-20"), day("2026-05-12"))
        assertEquals(23, range.span.days)
        assertEquals(span("2026-03-28", "2026-04-19"), range.comparedWith(day("2026-05-12")))
    }

    @Test
    fun rangesLongerThanSixWeeksShowMonths() {
        assertFalse(ReportPeriod.custom(day("2026-04-01"), day("2026-05-12")).showsMonths)
        assertTrue(ReportPeriod.custom(day("2026-04-01"), day("2026-05-13")).showsMonths)
        assertTrue(ReportPeriod.year(2026).showsMonths)
        assertFalse(ReportPeriod.month(day("2026-05-01")).showsMonths)
        val fifty = ReportPeriod.custom(day("2026-03-25"), day("2026-05-13"))
        assertEquals(listOf("2026-03-01", "2026-04-01", "2026-05-01").map(::day), fifty.months())
    }

    @Test
    fun chipsNameTheirPeriods() {
        val today = day("2026-05-31")
        assertEquals(span("2026-05-31", "2026-06-06"), ReportChip.ThisWeek.periodFor(today, CalendarStart(SUNDAY)).span)
        assertEquals(span("2026-05-01", "2026-05-31"), ReportChip.ThisMonth.periodFor(today, CalendarStart(SUNDAY)).span)
        assertEquals(span("2026-04-01", "2026-04-30"), ReportChip.LastMonth.periodFor(today, CalendarStart(SUNDAY)).span)
        assertEquals(span("2026-01-01", "2026-12-31"), ReportChip.ThisYear.periodFor(today, CalendarStart(SUNDAY)).span)
    }

    // REQ-MORE-4 R11, C12
    @Test
    fun moreC12_aMonthFromDay15_stepsBackAndForthByItsOwnDates() {
        val from15 = CalendarStart(SUNDAY, monthDay = 15)
        val month = ReportChip.ThisMonth.periodFor(day("2026-05-21"), from15)
        assertEquals(span("2026-05-15", "2026-06-14"), month.span)
        assertEquals(span("2026-04-15", "2026-05-14"), month.previous().span)
        assertEquals(month, month.previous().next())
        assertEquals(month.previous(), ReportChip.LastMonth.periodFor(day("2026-05-21"), from15))
        assertEquals(span("2026-04-15", "2026-04-21"), month.comparedWith(day("2026-05-21")))
    }

    // REQ-MORE-4 R4: stepping through February comes back to day 31.
    @Test
    fun moreC8_aMonthFromDay31_isNotShortenedForGoodByFebruary() {
        val january = ReportPeriod.month(day("2027-01-31"), startsOn = 31)
        assertEquals(span("2027-01-31", "2027-02-27"), january.span)
        assertEquals(span("2027-02-28", "2027-03-30"), january.next().span)
        assertEquals(span("2027-03-31", "2027-04-29"), january.next().next().span)
        assertEquals(
            january,
            january
                .next()
                .next()
                .previous()
                .previous(),
        )
    }
}
