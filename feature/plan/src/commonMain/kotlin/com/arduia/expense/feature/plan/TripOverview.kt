package com.arduia.expense.feature.plan

import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

data class TripExpense(
    val date: LocalDate,
    val cents: Long,
)

data class TripOverview(
    val dayCount: Int?,
    val daysElapsed: Int?,
    val spentCents: Long,
    val spentOnTripDaysCents: Long,
    val beforeCents: Long,
    val afterCents: Long,
    val averagePerDayCents: Long?,
    val dailyBudgetCents: Long?,
    val canSpendPerDayCents: Long?,
    val daysRemainingIncludingToday: Int?,
    val overPaceCents: Long?,
    val startsInDays: Int?,
    val days: List<TripDay>,
    val daysOverBudget: Int,
)

/** T3–T7 — one pure view of a trip: day grouping, daily budget, can-spend, pace and the before/after groups. */
fun computeTripOverview(
    expenses: List<TripExpense>,
    start: LocalDate?,
    end: LocalDate?,
    limitCents: Long?,
    today: LocalDate,
): TripOverview {
    val total = expenses.sumOf { it.cents }
    if (start == null || end == null) return undatedOverview(total)
    val dayCount = tripDayCount(start, end)
    val before = expenses.filter { tripPeriodOf(it.date, start, end) == TripPeriod.BEFORE }.sumOf { it.cents }
    val after = expenses.filter { tripPeriodOf(it.date, start, end) == TripPeriod.AFTER }.sumOf { it.cents }
    val onTrip = total - before - after
    val elapsed = daysElapsed(today, start, end, dayCount)
    val daily = limitCents?.let { dailyBudgetCents(it, dayCount) }
    val byDate =
        expenses
            .filter { tripPeriodOf(it.date, start, end) == TripPeriod.DURING }
            .groupBy { it.date }
            .mapValues { (_, list) -> list.sumOf { it.cents } to list.size }
    val days = tripDays(start, end, byDate, daily)
    val left = limitCents?.let { it - total }
    val pace = if (daily != null) tripPace(onTrip, elapsed, daily) else null
    val remaining = if (today in start..end) today.daysUntil(end) + 1 else null
    return TripOverview(
        dayCount = dayCount,
        daysElapsed = elapsed,
        spentCents = total,
        spentOnTripDaysCents = onTrip,
        beforeCents = before,
        afterCents = after,
        averagePerDayCents = if (elapsed > 0) onTrip / elapsed else null,
        dailyBudgetCents = daily,
        canSpendPerDayCents = left?.let { canSpendPerDayCents(it, today, start, end) },
        daysRemainingIncludingToday = remaining,
        overPaceCents = pace?.let { it.overPaceCents / elapsed.coerceAtLeast(1) },
        startsInDays = if (today < start) today.daysUntil(start) else null,
        days = days,
        daysOverBudget = days.count { it.overBudget },
    )
}

private fun undatedOverview(total: Long): TripOverview {
    val none =
        TripOverview(
            dayCount = null,
            daysElapsed = null,
            spentCents = total,
            spentOnTripDaysCents = total,
            beforeCents = 0,
            afterCents = 0,
            averagePerDayCents = null,
            dailyBudgetCents = null,
            canSpendPerDayCents = null,
            daysRemainingIncludingToday = null,
            overPaceCents = null,
            startsInDays = null,
            days = emptyList(),
            daysOverBudget = 0,
        )
    return none
}

private fun daysElapsed(
    today: LocalDate,
    start: LocalDate,
    end: LocalDate,
    dayCount: Int,
): Int =
    when {
        today < start -> 0
        today > end -> dayCount
        else -> start.daysUntil(today) + 1
    }
