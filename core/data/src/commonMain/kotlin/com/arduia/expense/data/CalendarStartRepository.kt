package com.arduia.expense.data

import com.arduia.expense.date.CalendarStart
import kotlinx.coroutines.flow.Flow

/** [isoDay] is null when the week follows the phone's region. */
enum class WeekStart(
    val isoDay: Int?,
) {
    REGION(null),
    MONDAY(1),
    SUNDAY(7),
    SATURDAY(6),
}

/** What the user chose; the region is kept as a choice, so a moved phone is followed (REQ-MORE-4 R2). */
data class CalendarStartChoice(
    val week: WeekStart = WeekStart.REGION,
    val monthDay: Int = CalendarStart.FIRST_DAY,
) {
    fun resolve(regionFirstDayOfWeek: Int): CalendarStart = CalendarStart(week.isoDay ?: regionFirstDayOfWeek, monthDay)
}

/** Where the week and the month start (REQ-MORE-4 R6). */
interface CalendarStartRepository {
    /** The stored choice and every change to it; the defaults when it cannot be read. */
    fun observe(): Flow<CalendarStartChoice>

    suspend fun setWeekStart(week: WeekStart): Result<Unit>

    suspend fun setMonthDay(day: Int): Result<Unit>
}
