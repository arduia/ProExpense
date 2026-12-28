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

    data class ToLoan(
        val loanId: LoanId,
    ) : RecordLink

    data class ToSharedCost(
        val sharedCostId: SharedCostId,
    ) : RecordLink
}

/** Display name for this link, or `null` for [RecordLink.None] or a since-deleted target. */
fun RecordLink.tagLabel(
    planNames: Map<String, String>,
    loanNames: Map<String, String>,
    sharedCostNames: Map<String, String>,
): String? =
    when (this) {
        RecordLink.None -> null
        is RecordLink.ToPlan -> planNames[planId.value]
        is RecordLink.ToLoan -> loanNames[loanId.value]
        is RecordLink.ToSharedCost -> sharedCostNames[sharedCostId.value]
    }

/** Whether the record belongs to personal spending: lists, totals, Reports and the budget. */
fun FinanceRecord.countsAsPersonal(): Boolean = (link as? RecordLink.ToPlan)?.personal != false

/** The entries every total is made of: Home, Journal and Reports count the same ones. */
fun List<FinanceRecord>.personalSpending(): List<FinanceRecord> = filter { it.countsAsPersonal() }
