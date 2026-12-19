package com.arduia.expense.feature.plan

data class RecapExpense(
    val title: String,
    val cents: Long,
)

data class PlanRecap(
    val count: Int,
    val biggest: RecapExpense?,
    val averagePerDayCents: Long?,
)

/** E9 / T10 — what a closed plan shows besides its result: count, biggest expense, average per day (dated plans only). */
fun computePlanRecap(
    expenses: List<RecapExpense>,
    spentCents: Long,
    dayCount: Int?,
): PlanRecap =
    PlanRecap(
        count = expenses.size,
        biggest = expenses.maxByOrNull { it.cents },
        averagePerDayCents = dayCount?.takeIf { it > 0 }?.let { spentCents / it },
    )
