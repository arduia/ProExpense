package com.arduia.expense.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale

/**
 * REQ-HOME-2 R13, R14, R16 (C12–C17, C19): the Home week card's selection is one date; these rules
 * move it by day and by week, keep it inside today and the oldest record's week, and date a
 * long-press entry.
 */
class HomeWeekNavigationTest {
    // Wed May 25 2022, Monday-first weeks (week of May 23–29).
    private val now = at(25, hour = 14, minute = 37)

    private fun at(
        day: Int,
        month: Int = Calendar.MAY,
        hour: Int = 0,
        minute: Int = 0,
    ) = Calendar.getInstance(Locale.UK).apply {
        firstDayOfWeek = Calendar.MONDAY
        set(2022, month, day, hour, minute, 0)
        set(Calendar.MILLISECOND, 0)
    }

    private fun day(
        dayOfMonth: Int,
        month: Int = Calendar.MAY,
    ) = at(dayOfMonth, month).timeInMillis

    private val oldestMay2 = day(2) + 9 * HOUR

    @Test
    fun stepDay_towardStart_selectsYesterday_C12() {
        assertEquals(day(24), HomeWeekNavigation.stepDay(null, -1, now, oldestMay2))
    }

    @Test
    fun stepDay_towardEndFromToday_staysOnToday_C13() {
        assertNull(HomeWeekNavigation.stepDay(null, 1, now, oldestMay2))
    }

    @Test
    fun stepDay_backToToday_returnsNullForToday() {
        assertNull(HomeWeekNavigation.stepDay(day(24), 1, now, oldestMay2))
    }

    @Test
    fun stepDay_beforeMonday_showsPreviousWeekSunday_C14() {
        val sunday = HomeWeekNavigation.stepDay(day(23), -1, now, oldestMay2)

        assertEquals(day(22), sunday)
        assertEquals(-1, HomeWeekNavigation.weekOffsetOf(sunday, now))
    }

    @Test
    fun stepDay_atOldestWeekStart_doesNothing_C17() {
        assertEquals(day(2), HomeWeekNavigation.stepDay(day(2), -1, now, oldestMay2))
    }

    @Test
    fun shiftWeek_previous_keepsWeekdayPosition_R14() {
        assertEquals(day(18), HomeWeekNavigation.shiftWeek(null, -1, now, oldestMay2))
    }

    @Test
    fun shiftWeek_nextIntoCurrentWeek_clampsToToday_R14() {
        // Fri May 20 → Fri May 27 is after today (Wed May 25), so today is selected.
        assertNull(HomeWeekNavigation.shiftWeek(day(20), 1, now, oldestMay2))
    }

    @Test
    fun shiftWeek_nextIntoCurrentWeekBeforeToday_keepsWeekday() {
        assertEquals(day(23), HomeWeekNavigation.shiftWeek(day(16), 1, now, oldestMay2))
    }

    @Test
    fun shiftWeek_pastOldestWeek_doesNothing_C17() {
        assertEquals(day(4), HomeWeekNavigation.shiftWeek(day(4), -1, now, oldestMay2))
    }

    @Test
    fun shiftWeek_onCurrentWeekForward_doesNothing_C15() {
        assertNull(HomeWeekNavigation.shiftWeek(null, 1, now, oldestMay2))
    }

    @Test
    fun canGoNext_onlyOnPastWeeks_C15() {
        assertFalse(HomeWeekNavigation.canGoNext(null, now))
        assertTrue(HomeWeekNavigation.canGoNext(day(18), now))
    }

    @Test
    fun canGoPrevious_falseAtOldestWeek_C17() {
        assertTrue(HomeWeekNavigation.canGoPrevious(null, now, oldestMay2))
        assertFalse(HomeWeekNavigation.canGoPrevious(day(5), now, oldestMay2))
    }

    @Test
    fun canGoPrevious_falseWithNoRecords_R14() {
        assertFalse(HomeWeekNavigation.canGoPrevious(null, now, null))
    }

    @Test
    fun stepDay_withNoRecords_staysInCurrentWeek_R14() {
        assertEquals(day(23), HomeWeekNavigation.stepDay(day(23), -1, now, null))
    }

    @Test
    fun weekOffsetOf_today_isZero() {
        assertEquals(0, HomeWeekNavigation.weekOffsetOf(null, now))
        assertEquals(0, HomeWeekNavigation.weekOffsetOf(day(23), now))
        assertEquals(-3, HomeWeekNavigation.weekOffsetOf(day(2), now))
    }

    @Test
    fun weekOffsetOf_acrossMonthAndYear() {
        val newYear = at(4, Calendar.JANUARY, hour = 10).apply { set(Calendar.YEAR, 2023) }
        val lastWeekOf2022 = at(28, Calendar.DECEMBER)

        assertEquals(-1, HomeWeekNavigation.weekOffsetOf(lastWeekOf2022.timeInMillis, newYear))
    }

    @Test
    fun dateAtCurrentTime_pastDay_keepsTimeOfDay_C19() {
        val dated = HomeWeekNavigation.dateAtCurrentTime(day(24), now)

        assertEquals(at(24, hour = 14, minute = 37).timeInMillis, dated)
    }

    @Test
    fun dateAtCurrentTime_today_isNow_R16() {
        assertEquals(now.timeInMillis, HomeWeekNavigation.dateAtCurrentTime(null, now))
    }

    @Test
    fun dayOfWeekIndex_selectsTheCellOfTheSelectedDay() {
        assertEquals(2, HomeWeekNavigation.dayIndexOf(null, now))
        assertEquals(6, HomeWeekNavigation.dayIndexOf(day(22), now))
    }

    @Test
    fun dayAt_mapsACellToItsDate() {
        assertEquals(day(18), HomeWeekNavigation.dayAt(-1, 2, now))
        assertNull(HomeWeekNavigation.dayAt(0, 2, now))
    }

    @Test
    fun calendarDate_isTheLocalDate_R17() {
        assertEquals(Triple(2022, 5, 24), HomeWeekNavigation.calendarDate(day(24) + 5 * HOUR, now))
    }

    private companion object {
        const val HOUR = 60L * 60L * 1000L
    }
}
