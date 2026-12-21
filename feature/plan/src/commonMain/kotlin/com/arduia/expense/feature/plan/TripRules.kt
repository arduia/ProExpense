package com.arduia.expense.feature.plan

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus

/** T3 — trip days run from start to end, both included. */
fun tripDayCount(
    start: LocalDate,
    end: LocalDate,
): Int = start.daysUntil(end) + 1

enum class TripPeriod { BEFORE, DURING, AFTER }

fun tripPeriodOf(
    date: LocalDate,
    start: LocalDate,
    end: LocalDate,
): TripPeriod =
    when {
        date < start -> TripPeriod.BEFORE
        date > end -> TripPeriod.AFTER
        else -> TripPeriod.DURING
    }

/** T6 — daily budget = limit ÷ trip days (fixed, rounded down to a cent). */
fun dailyBudgetCents(
    limitCents: Long,
    days: Int,
): Long = limitCents / days

/** T6 — max(Left, 0) ÷ trip days remaining including today; null before the trip or after it. */
fun canSpendPerDayCents(
    leftCents: Long,
    today: LocalDate,
    start: LocalDate,
    end: LocalDate,
): Long? {
    if (today < start || today > end) return null
    val remaining = today.daysUntil(end) + 1
    return maxOf(leftCents, 0L) / remaining
}

/** T6 — pace = spent on trip days ÷ days elapsed, compared with the daily budget. */
data class TripPace(
    val averagePerDayCents: Long,
    val overPaceCents: Long,
)

fun tripPace(
    spentOnTripDaysCents: Long,
    daysElapsed: Int,
    dailyBudgetCents: Long,
): TripPace? {
    if (daysElapsed <= 0) return null
    val avg = spentOnTripDaysCents / daysElapsed
    val allowed = dailyBudgetCents * daysElapsed
    return TripPace(avg, maxOf(spentOnTripDaysCents - allowed, 0L))
}

data class TripDay(
    val date: LocalDate,
    val totalCents: Long,
    val count: Int,
    val overBudget: Boolean,
)

/** T4, T7 — one entry per trip day (empty days included) with the over-daily-budget mark. */
fun tripDays(
    start: LocalDate,
    end: LocalDate,
    spendByDate: Map<LocalDate, Pair<Long, Int>>,
    dailyBudgetCents: Long?,
): List<TripDay> =
    (0 until tripDayCount(start, end)).map { i ->
        val d = start.plus(DatePeriod(days = i))
        val (total, n) = spendByDate[d] ?: (0L to 0)
        TripDay(d, total, n, dailyBudgetCents != null && total > dailyBudgetCents)
    }
