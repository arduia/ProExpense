package com.arduia.expense.feature.plan

import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanStatus
import com.arduia.expense.domain.PlanType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/** One expense linked to a plan. [planCents] is null when it has no rate to the plan's currency. */
data class PlanSpending(
    val date: LocalDate,
    val atEpochMillis: Long,
    val currency: CurrencyCode,
    val planCents: Long?,
)

/** REQ-HOME-4 R2, R3: the plans Home shows a label for. */
object RunningPlans {
    const val MAX_ON_HOME = 2
    private const val RECENT_DAYS = 7

    /** Soonest end first; plans without dates last, the one used most recently first. */
    fun of(
        summaries: List<PlanSummary>,
        spendingOf: (Plan) -> List<PlanSpending>,
        today: LocalDate,
    ): List<PlanSummary> =
        summaries
            .filter { isRunning(it.plan, spendingOf(it.plan), today) }
            .sortedWith(
                compareBy<PlanSummary> { it.plan.endDate == null }
                    .thenBy { it.plan.endDate.orEmpty() }
                    .thenByDescending { it.latestActivityEpochMillis },
            )

    fun isRunning(
        plan: Plan,
        spending: List<PlanSpending>,
        today: LocalDate,
    ): Boolean {
        if (plan.status != PlanStatus.ACTIVE || plan.archived) return false
        val dates = plan.dates()
        return if (dates != null) {
            today in dates
        } else {
            spending.any { it.date.daysUntil(today) in 0 until RECENT_DAYS }
        }
    }
}

/** What the main card says about a running plan (REQ-HOME-4 R5, R6). Every amount is in the plan's currency. */
data class PlanHomeFigures(
    val todayCents: Long,
    val spentCents: Long,
    val limitCents: Long?,
    val averagePerDayCents: Long?,
    val canSpendPerDayCents: Long?,
    val dayNumber: Int?,
    val dayCount: Int?,
    val endDate: LocalDate?,
) {
    val leftCents: Long? get() = limitCents?.let { it - spentCents }

    companion object {
        fun of(
            plan: Plan,
            spending: List<PlanSpending>,
            today: LocalDate,
        ): PlanHomeFigures {
            val expenses = spending.mapNotNull { s -> s.planCents?.let { TripExpense(s.date, it) } }
            val dates = plan.dates()
            val trip = computeTripOverview(expenses, dates?.start, dates?.endInclusive, plan.limitCents, today)
            return PlanHomeFigures(
                todayCents = expenses.filter { it.date == today }.sumOf { it.cents },
                spentCents = trip.spentCents,
                limitCents = plan.limitCents,
                averagePerDayCents = trip.averagePerDayCents,
                canSpendPerDayCents = trip.canSpendPerDayCents,
                dayNumber = trip.daysElapsed,
                dayCount = trip.dayCount,
                endDate = dates?.endInclusive,
            )
        }
    }
}

/** REQ-HOME-4 R7: a trip continues in the currency last used on it; every other plan uses its own. */
fun nextExpenseCurrency(
    plan: Plan,
    spending: List<PlanSpending>,
): CurrencyCode =
    if (plan.type == PlanType.TRIP) {
        spending.maxByOrNull { it.atEpochMillis }?.currency ?: plan.currency
    } else {
        plan.currency
    }

private fun Plan.dates(): ClosedRange<LocalDate>? {
    val start = startDate ?: return null
    return endDate?.let { LocalDate.parse(start)..LocalDate.parse(it) }
}
