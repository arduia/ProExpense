package com.arduia.expense.storage.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.arduia.expense.data.CalendarStartChoice
import com.arduia.expense.data.CalendarStartRepository
import com.arduia.expense.data.Result
import com.arduia.expense.data.WeekStart
import com.arduia.expense.date.CalendarStart
import com.arduia.expense.storage.catchingResult
import com.arduia.expense.storage.db.AppMetaQueries
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class AppMetaCalendarStartRepository(
    private val store: AppMetaStore,
    private val queries: AppMetaQueries,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : CalendarStartRepository {
    override fun observe(): Flow<CalendarStartChoice> =
        queries
            .selectMeta()
            .asFlow()
            .mapToOneOrNull(dispatcher)
            .map { row ->
                if (row == null) CalendarStartChoice() else choiceOf(row.week_starts_on, row.month_starts_on)
            }.catch { emit(CalendarStartChoice()) }
            .distinctUntilChanged()

    override suspend fun setWeekStart(week: WeekStart): Result<Unit> =
        catchingResult {
            store.update { it.copy(weekStartsOn = week.name.lowercase()) }
            Unit
        }

    override suspend fun setMonthDay(day: Int): Result<Unit> =
        catchingResult {
            require(day in DAYS) { "No such day of a month: $day" }
            store.update { it.copy(monthStartsOn = day.toLong()) }
            Unit
        }

    private fun choiceOf(
        week: String,
        monthDay: Long,
    ) = CalendarStartChoice(
        week = WeekStart.entries.firstOrNull { it.name.equals(week, ignoreCase = true) } ?: WeekStart.REGION,
        monthDay = monthDay.toInt().takeIf { it in DAYS } ?: CalendarStart.FIRST_DAY,
    )

    private companion object {
        val DAYS = CalendarStart.FIRST_DAY..CalendarStart.LAST_DAY
    }
}
