package com.arduia.expense.feature.history

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

// US-HIS-8 Scenarios 4–5 and the week-strip functional requirements.
class JournalWeekTest {
    private val wednesday = LocalDate(2026, 5, 27)

    @Test
    fun weekStart_midWeek_isThatMonday() {
        assertEquals(LocalDate(2026, 5, 25), JournalWeek.weekStart(wednesday))
    }

    @Test
    fun weekStart_sunday_isThePreviousMonday() {
        assertEquals(LocalDate(2026, 5, 25), JournalWeek.weekStart(LocalDate(2026, 5, 31)))
    }

    @Test
    fun days_runMondayToSundayAcrossAMonthEnd() {
        val days = JournalWeek.days(LocalDate(2026, 5, 25))
        assertEquals(7, days.size)
        assertEquals(LocalDate(2026, 5, 31), days.last())
        assertEquals(LocalDate(2026, 6, 1), JournalWeek.shiftWeeks(LocalDate(2026, 5, 25), 1))
    }

    @Test
    fun toggle_unselectedDay_setsASingleDayRange() {
        val range = JournalWeek.toggle(wednesday, selected = null)!!
        assertEquals(range.first, range.second)
        assertEquals(wednesday, JournalWeek.selectedDay(range.first, range.second))
    }

    @Test
    fun toggle_selectedDay_clearsTheRange() {
        assertNull(JournalWeek.toggle(wednesday, selected = wednesday))
    }

    @Test
    fun selectedDay_multiDayRange_isNull() {
        val start = JournalWeek.utcMidnightMillis(LocalDate(2026, 5, 1))
        val end = JournalWeek.utcMidnightMillis(LocalDate(2026, 5, 15))
        assertNull(JournalWeek.selectedDay(start, end))
        assertNull(JournalWeek.selectedDay(null, null))
    }

    @Test
    fun canGoForward_isFalseOnTheCurrentWeekOnly() {
        val thisWeek = JournalWeek.weekStart(wednesday)
        assertFalse(JournalWeek.canGoForward(thisWeek, today = wednesday))
        assertTrue(JournalWeek.canGoForward(JournalWeek.shiftWeeks(thisWeek, -1), today = wednesday))
    }

    // REQ-UI-3 R2 / C4: the This-week pill shows only away from the current week.
    @Test
    fun isCurrentWeek_trueOnlyForTheWeekHoldingToday() {
        val thisWeek = JournalWeek.weekStart(wednesday)
        assertTrue(JournalWeek.isCurrentWeek(thisWeek, today = wednesday))
        assertFalse(JournalWeek.isCurrentWeek(JournalWeek.shiftWeeks(thisWeek, -1), today = wednesday))
    }

    // REQ-UI-3 R1 / C1–C3: a swipe moves one week and never passes the current week.
    @Test
    fun stepWeek_backwardMovesOneWeek_forwardStopsAtTheCurrentWeek() {
        val thisWeek = JournalWeek.weekStart(wednesday)
        val lastWeek = JournalWeek.shiftWeeks(thisWeek, -1)
        assertEquals(lastWeek, JournalWeek.stepWeek(thisWeek, direction = -1, today = wednesday))
        assertEquals(thisWeek, JournalWeek.stepWeek(lastWeek, direction = 1, today = wednesday))
        assertEquals(thisWeek, JournalWeek.stepWeek(thisWeek, direction = 1, today = wednesday))
    }
}
