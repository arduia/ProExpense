package com.arduia.expense.ui.design

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus

/** Calendar months as page numbers and as a fixed grid of six weeks, so the sheet keeps its height. */
object MonthLayout {
    const val DAYS_PER_WEEK = 7
    const val WEEKS = 6
    private const val MONTHS_PER_YEAR = 12
    private const val FIRST_YEAR = 1900
    private const val LAST_YEAR = 2199

    const val PAGE_COUNT = (LAST_YEAR - FIRST_YEAR + 1) * MONTHS_PER_YEAR

    fun pageOf(day: LocalDate): Int {
        val page = (day.year - FIRST_YEAR) * MONTHS_PER_YEAR + day.monthNumber - 1
        return page.coerceIn(0, PAGE_COUNT - 1)
    }

    fun firstDayOf(page: Int): LocalDate = LocalDate(FIRST_YEAR + page / MONTHS_PER_YEAR, page % MONTHS_PER_YEAR + 1, 1)

    /** Six rows of seven; null where the month has no day. [firstDayOfWeek] is ISO: 1 Monday … 7 Sunday. */
    fun weeksOf(
        page: Int,
        firstDayOfWeek: Int,
    ): List<List<LocalDate?>> {
        val first = firstDayOf(page)
        val length = first.daysUntil(first.plus(1, DateTimeUnit.MONTH))
        val lead = (first.dayOfWeek.isoDayNumber - firstDayOfWeek + DAYS_PER_WEEK) % DAYS_PER_WEEK
        return List(WEEKS) { week ->
            List(DAYS_PER_WEEK) { column ->
                val offset = week * DAYS_PER_WEEK + column - lead
                if (offset in 0 until length) first.plus(offset, DateTimeUnit.DAY) else null
            }
        }
    }

    /** ISO weekday numbers in display order. */
    fun weekdayOrder(firstDayOfWeek: Int): List<Int> {
        val days = List(DAYS_PER_WEEK) { firstDayOfWeek - 1 + it }
        return days.map { it % DAYS_PER_WEEK + 1 }
    }
}
