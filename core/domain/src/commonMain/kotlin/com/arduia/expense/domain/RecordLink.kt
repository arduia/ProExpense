package com.arduia.expense.domain

sealed interface RecordLink {
    data object None : RecordLink

    /**
     * [personal] = false: an event-only expense — it counts toward the event's Spent but stays out of
     * Journal, Home, Reports and the monthly budget (REQ-PLN-1 E12).
     */
    data class ToPlan(
        val planId: PlanId,
        val personal: Boolean = true,
    ) : RecordLink

    data class ToDebt(
        val debtId: DebtId,
    ) : RecordLink

    data class ToSharedCost(
        val sharedCostId: SharedCostId,
    ) : RecordLink
}

/** Stable textual form of the link, used in canonical integrity payloads. */
fun RecordLink.canonical(): String =
    when (this) {
        RecordLink.None -> "none"
        is RecordLink.ToPlan -> if (personal) "PLAN:${planId.value}" else "PLAN_ONLY:${planId.value}"
        is RecordLink.ToDebt -> "DEBT:${debtId.value}"
        is RecordLink.ToSharedCost -> "SHARED_COST:${sharedCostId.value}"
    }

/** Display name for this link, or `null` for [RecordLink.None] or a since-deleted target. */
fun RecordLink.tagLabel(
    planNames: Map<String, String>,
    debtNames: Map<String, String>,
    sharedCostNames: Map<String, String>,
): String? =
    when (this) {
        RecordLink.None -> null
        is RecordLink.ToPlan -> planNames[planId.value]
        is RecordLink.ToDebt -> debtNames[debtId.value]
        is RecordLink.ToSharedCost -> sharedCostNames[sharedCostId.value]
    }

/** Whether the record belongs to personal spending: lists, totals, Reports and the budget. */
fun FinanceRecord.countsAsPersonal(): Boolean = (link as? RecordLink.ToPlan)?.personal != false

/** The entries every total is made of: Home, Journal and Reports count the same ones. */
fun List<FinanceRecord>.personalSpending(): List<FinanceRecord> = filter { it.countsAsPersonal() }
