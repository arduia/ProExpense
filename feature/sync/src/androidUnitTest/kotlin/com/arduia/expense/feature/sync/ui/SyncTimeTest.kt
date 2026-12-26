package com.arduia.expense.feature.sync.ui

import java.util.Calendar
import java.util.TimeZone
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** REQ-SYNC-2 R11: "today" and "yesterday" are calendar days, not hours. */
class SyncTimeTest {
    private val zone = TimeZone.getDefault()

    @BeforeTest
    fun newYork() = TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))

    @AfterTest
    fun restore() = TimeZone.setDefault(zone)

    private fun at(
        month: Int,
        day: Int,
        hour: Int,
        year: Int = 2026,
    ) = Calendar.getInstance().apply { set(year, month, day, hour, 30, 0) }.timeInMillis

    private fun isToday(
        then: Long,
        now: Long,
    ) = daysAgo(then, now) == 0

    @Test
    fun aroundMidnight_theDayChanges_notTheHours() {
        assertEquals(true, isToday(at(Calendar.JUNE, 5, 0), at(Calendar.JUNE, 5, 23)))
        assertEquals(1, daysAgo(at(Calendar.JUNE, 4, 23), at(Calendar.JUNE, 5, 0)))
        assertEquals(1, daysAgo(at(Calendar.JUNE, 4, 0), at(Calendar.JUNE, 5, 23)))
        assertEquals(2, daysAgo(at(Calendar.JUNE, 3, 23), at(Calendar.JUNE, 5, 0)))
    }

    @Test
    fun newYear_andSummerTime_areStillYesterday() {
        assertEquals(1, daysAgo(at(Calendar.DECEMBER, 31, 23, year = 2025), at(Calendar.JANUARY, 1, 0)))
        // The day the clocks go forward has 23 hours.
        assertEquals(1, daysAgo(at(Calendar.MARCH, 7, 23), at(Calendar.MARCH, 8, 23)))
        assertEquals(2, daysAgo(at(Calendar.JUNE, 5, 9, year = 2025), at(Calendar.JUNE, 5, 9)))
    }
}
