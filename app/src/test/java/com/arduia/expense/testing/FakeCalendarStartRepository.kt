package com.arduia.expense.testing

import com.arduia.expense.data.CalendarStartChoice
import com.arduia.expense.data.CalendarStartRepository
import com.arduia.expense.data.Result
import com.arduia.expense.data.WeekStart
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Kept in memory; [gate] holds a save open and [fails] makes it answer an error. */
internal class FakeCalendarStartRepository(
    choice: CalendarStartChoice = CalendarStartChoice(WeekStart.MONDAY),
) : CalendarStartRepository {
    val stored = MutableStateFlow(choice)
    var gate: CompletableDeferred<Unit>? = null
    var fails = false

    override fun observe() = stored

    override suspend fun setWeekStart(week: WeekStart) = save { it.copy(week = week) }

    override suspend fun setMonthDay(day: Int) = save { it.copy(monthDay = day) }

    private suspend fun save(change: (CalendarStartChoice) -> CalendarStartChoice): Result<Unit> {
        gate?.await()
        if (fails) return Result.Error("disk full")
        stored.update(change)
        return Result.Success(Unit)
    }
}
