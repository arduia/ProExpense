package com.arduia.expense.feature.plan

import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanRate
import com.arduia.expense.domain.PlanStatus
import com.arduia.expense.domain.PlanType
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.byCurrency
import com.arduia.expense.domain.sumSpent
import com.arduia.expense.domain.toSpentLine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

enum class PlanHubFilter { ACTIVE, CLOSED, ALL }

data class PlanSummary(
    val plan: Plan,
    val spentCents: Long,
    val withoutRate: Int,
    val progress: PlanProgress?,
    val latestActivityEpochMillis: Long,
)

/** Loading until the first read settles; "empty" and "filtered-empty" derive from [Loaded] only (state matrix). */
sealed interface PlanHubState {
    data object Loading : PlanHubState

    data class Loaded(
        val filter: PlanHubFilter,
        val plans: List<PlanSummary>,
        val totalCount: Int,
        val archivedCount: Int,
    ) : PlanHubState {
        val isEmpty: Boolean get() = totalCount == 0
        val isFilteredEmpty: Boolean get() = totalCount > 0 && plans.isEmpty()
    }
}

/** Spent of every plan from its linked records, groups included in full (PC2, REQ-PLN-4 S5). */
fun summarize(
    plans: List<Plan>,
    records: List<FinanceRecord>,
    rates: List<PlanRate> = emptyList(),
): List<PlanSummary> {
    val byPlan: Map<String, List<FinanceRecord>> =
        records.filter { it.link is RecordLink.ToPlan }.groupBy { (it.link as RecordLink.ToPlan).planId.value }
    return plans.map { plan ->
        val linked = byPlan[plan.id.value].orEmpty()
        val planRates = rates.filter { it.planId == plan.id }.byCurrency()
        val spent = sumSpent(plan.currency.code, linked.map { it.toSpentLine() }, planRates)
        PlanSummary(
            plan = plan,
            spentCents = spent.cents,
            withoutRate = spent.withoutRate,
            progress = computePlanProgress(spent.cents, plan.limitCents),
            latestActivityEpochMillis = linked.maxOfOrNull { it.recordedAtEpochMillis } ?: 0L,
        )
    }
}

/** PC5 — Active by end date soonest, then undated by latest expense; Closed by date closed, newest first. */
fun filterAndSort(
    summaries: List<PlanSummary>,
    filter: PlanHubFilter,
): List<PlanSummary> {
    val visible = summaries.filter { !it.plan.archived }
    val active =
        visible
            .filter { it.plan.status == PlanStatus.ACTIVE }
            .sortedWith(
                compareBy<PlanSummary> { it.plan.endDate == null }
                    .thenBy { it.plan.endDate ?: "" }
                    .thenByDescending { it.latestActivityEpochMillis },
            )
    val closed =
        visible
            .filter { it.plan.status == PlanStatus.CLOSED }
            .sortedByDescending { it.plan.closedAtEpochMillis ?: 0L }
    return when (filter) {
        PlanHubFilter.ACTIVE -> active
        PlanHubFilter.CLOSED -> closed
        PlanHubFilter.ALL -> active + closed
    }
}

fun archivedPlans(summaries: List<PlanSummary>): List<PlanSummary> =
    summaries
        .filter { it.plan.archived }
        .sortedByDescending { it.plan.closedAtEpochMillis ?: it.plan.createdAtEpochMillis }

/** Combines the three sources; a filter change re-emits [PlanHubState.Loaded] — never an empty list in between. */
fun observePlanHub(
    plans: Flow<List<Plan>>,
    records: Flow<List<FinanceRecord>>,
    filter: Flow<PlanHubFilter>,
    rates: Flow<List<PlanRate>> = flowOf(emptyList()),
): Flow<PlanHubState> =
    combine(plans, records, filter, rates) { p, r, f, x ->
        val all = summarize(p, r, x)
        PlanHubState.Loaded(
            f,
            filterAndSort(all, f),
            totalCount = all.count { !it.plan.archived },
            archivedCount = all.count { it.plan.archived },
        )
    }.map<PlanHubState.Loaded, PlanHubState> { it }.onStart { emit(PlanHubState.Loading) }

/** The line a hub card shows under its ring, or alone without a limit (REQ-PLN-4 hub cards, PC5). */
enum class PlanCardLine { LEFT, LEFT_ON_PACE, LEFT_OVER_PACE, OVER, FUND_LEFT, SPENT_DAYS, SPENT }

data class PlanCardSummary(
    val line: PlanCardLine,
    val amountCents: Long,
    val showsRing: Boolean,
    val days: Int? = null,
)

/**
 * With a limit: ring and left (trip pace when known) or over. Without: a group's fund left while it has money,
 * a dated trip's spent and days, else spent.
 */
fun planCardSummary(
    summary: PlanSummary,
    tripDays: Int? = null,
    paceOver: Boolean? = null,
    fundLeftCents: Long? = null,
): PlanCardSummary {
    val p = summary.progress
    return when {
        p != null && p.leftCents < 0 -> PlanCardSummary(PlanCardLine.OVER, -p.leftCents, showsRing = true)
        p != null -> {
            val line =
                when (paceOver) {
                    true -> PlanCardLine.LEFT_OVER_PACE
                    false -> PlanCardLine.LEFT_ON_PACE
                    null -> PlanCardLine.LEFT
                }
            PlanCardSummary(line, p.leftCents, showsRing = true)
        }
        summary.plan.type == PlanType.GROUP && fundLeftCents != null && fundLeftCents > 0 ->
            PlanCardSummary(PlanCardLine.FUND_LEFT, fundLeftCents, showsRing = false)
        summary.plan.type == PlanType.TRIP && tripDays != null ->
            PlanCardSummary(PlanCardLine.SPENT_DAYS, summary.spentCents, showsRing = false, days = tripDays)
        else -> PlanCardSummary(PlanCardLine.SPENT, summary.spentCents, showsRing = false)
    }
}
