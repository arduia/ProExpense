package com.arduia.expense.feature.plan

import com.arduia.expense.data.PlanRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanType

sealed interface TripBudgetResult {
    /** [plannedOverLimitCents] > 0 is the T5 note "Planned amounts are $N over the limit"; saving is allowed. */
    data class Saved(
        val plannedOverLimitCents: Long,
    ) : TripBudgetResult

    data class Invalid(
        val error: PlanInputError,
    ) : TripBudgetResult

    data object NotEditable : TripBudgetResult

    data class Failed(
        val message: String,
    ) : TripBudgetResult
}

data class PlannedVsSpent(
    val categoryId: String,
    val plannedCents: Long,
    val spentCents: Long,
) {
    val overCents: Long get() = (spentCents - plannedCents).coerceAtLeast(0)
}

/** T8 — planned categories first, then the spend in categories without a plan as one "Not planned" total. */
fun plannedVsSpent(
    planned: Map<String, Long>,
    spentByCategory: Map<String, Long>,
): Pair<List<PlannedVsSpent>, Long> =
    planned.map { (id, cents) -> PlannedVsSpent(id, cents, spentByCategory[id] ?: 0L) } to
        spentByCategory.filterKeys { it !in planned }.values.sum()

class TripBudgetUseCases(
    private val plans: PlanRepository,
) {
    /** T5 — sets limit, trip currency and planned amounts by category in one step. */
    suspend fun setBudget(
        id: PlanId,
        limitCents: Long,
        tripCurrency: CurrencyCode,
        planned: Map<String, Long>,
    ): TripBudgetResult {
        val plan = (plans.getById(id) as? Result.Success)?.data
        if (plan == null || plan.type != PlanType.TRIP || plan.isReadOnly) return TripBudgetResult.NotEditable
        validatePlanInput(
            plan.name,
            emptyList(),
            limitCents,
            true,
            plan.startDate,
            plan.endDate,
        )?.let { return TripBudgetResult.Invalid(it) }
        val clean = planned.filterValues { it > 0 }
        (plans.upsert(plan.copy(limitCents = limitCents, tripCurrency = tripCurrency)) as? Result.Error)?.let {
            return TripBudgetResult.Failed(it.message)
        }
        (plans.setTripCategoryPlans(id, clean) as? Result.Error)?.let { return TripBudgetResult.Failed(it.message) }
        return TripBudgetResult.Saved((clean.values.sum() - limitCents).coerceAtLeast(0))
    }

    /** T9 — the trip returns to the no-budget view; expenses stay. */
    suspend fun removeBudget(id: PlanId): TripBudgetResult {
        val plan = (plans.getById(id) as? Result.Success)?.data
        if (plan == null || plan.type != PlanType.TRIP || plan.isReadOnly) return TripBudgetResult.NotEditable
        val cleared = plans.upsert(plan.copy(limitCents = null))
        if (cleared is Result.Error) return TripBudgetResult.Failed(cleared.message)
        val plansCleared = plans.setTripCategoryPlans(id, emptyMap())
        if (plansCleared is Result.Error) return TripBudgetResult.Failed(plansCleared.message)
        return TripBudgetResult.Saved(0)
    }
}
