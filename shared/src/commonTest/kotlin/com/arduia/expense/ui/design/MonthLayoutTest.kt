package com.arduia.expense.ui.design

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// REQ-UI-4 R7: one month as six fixed weeks, starting on the region's first weekday.
class MonthLayoutTest {
    private val monday = 1
    private val saturday = 6
    private val sunday = 7

    private fun weeks(
        year: Int,
        month: Int,
        firstDay: Int,
    ) = MonthLayout.weeksOf(MonthLayout.pageOf(LocalDate(year, month, 1)), firstDay)

    @Test
    fun everyMonthHoldsAllItsDaysInOrderOnTheRightWeekday() {
        for (firstDay in listOf(monday, saturday, sunday)) {
            val order = MonthLayout.weekdayOrder(firstDay)
            for (page in MonthLayout.pageOf(LocalDate(1999, 1, 1))..MonthLayout.pageOf(LocalDate(2030, 12, 1))) {
                val grid = MonthLayout.weeksOf(page, firstDay)
                val days = grid.flatten().filterNotNull()
                assertEquals(6, grid.size)
                assertTrue(grid.all { it.size == 7 })
                assertEquals((1..days.size).toList(), days.map { it.dayOfMonth })
                assertEquals(page, MonthLayout.pageOf(days.last()))
                grid.forEach { week ->
                    week.forEachIndexed { column, day ->
                        if (day != null) assertEquals(order[column], day.dayOfWeek.ordinal + 1)
                    }
                }
            }
        }
    }

    @Test
    fun leapDays() {
        assertEquals(29, weeks(2024, 2, sunday).flatten().count { it != null })
        assertEquals(28, weeks(2023, 2, sunday).flatten().count { it != null })
        assertEquals(29, weeks(2000, 2, sunday).flatten().count { it != null })
        assertEquals(28, weeks(2100, 2, sunday).flatten().count { it != null })
    }

    @Test
    fun weekStartMovesTheFirstColumn() {
        // Jun 1, 2024 is a Saturday.
        assertEquals(6, weeks(2024, 6, sunday).first().indexOfFirst { it != null })
        assertEquals(5, weeks(2024, 6, monday).first().indexOfFirst { it != null })
        assertEquals(0, weeks(2024, 6, saturday).first().indexOfFirst { it != null })
    }

    @Test
    fun pagesFollowTheYearEndAndStayInRange() {
        val december = MonthLayout.pageOf(LocalDate(2024, 12, 31))

        assertEquals(december + 1, MonthLayout.pageOf(LocalDate(2025, 1, 1)))
        assertEquals(LocalDate(2025, 1, 1), MonthLayout.firstDayOf(december + 1))
        assertEquals(0, MonthLayout.pageOf(LocalDate(1800, 1, 1)))
        assertEquals(MonthLayout.PAGE_COUNT - 1, MonthLayout.pageOf(LocalDate(2500, 1, 1)))
    }
}
