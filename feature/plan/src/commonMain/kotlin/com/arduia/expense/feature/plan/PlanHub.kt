package com.arduia.expense.feature.plan

import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanStatus
import com.arduia.expense.domain.PlanType
import com.arduia.expense.domain.RecordLink
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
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

/** Spent of every plan from the observed records (Events, Trips) and the given Group "my share" totals (PC2). */
fun summarize(
    plans: List<Plan>,
    records: List<FinanceRecord>,
    groupShareCents: Map<PlanId, Long> = emptyMap(),
): List<PlanSummary> {
    val byPlan: Map<String, List<FinanceRecord>> =
        records.filter { it.link is RecordLink.ToPlan }.groupBy { (it.link as RecordLink.ToPlan).planId.value }
    return plans.map { plan ->
        val linked = byPlan[plan.id.value].orEmpty()
        val spent: SpentTotal =
            if (plan.type == PlanType.GROUP) {
                SpentTotal(groupShareCents[plan.id] ?: 0L, 0)
            } else {
                sumSpent(
                    plan.currency.code,
                    linked.map {
                        SpentLine(
                            it.money.amount.valueInCents,
                            it.money.currency.code,
                            it.homeCurrencyMoney.amount.valueInCents,
                            it.homeCurrencyMoney.currency.code,
                        )
                    },
                )
            }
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
    groupShareCents: Flow<Map<PlanId, Long>>,
): Flow<PlanHubState> =
    combine(plans, records, filter, groupShareCents) { p, r, f, g ->
        val all = summarize(p, r, g)
        PlanHubState.Loaded(
            f,
            filterAndSort(all, f),
            totalCount = all.count { !it.plan.archived },
            archivedCount = all.count { it.plan.archived },
        )
    }.map<PlanHubState.Loaded, PlanHubState> { it }.onStart { emit(PlanHubState.Loading) }
