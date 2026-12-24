package com.arduia.expense.feature.plan

import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.PlanGroupRepository
import com.arduia.expense.data.PlanItemRepository
import com.arduia.expense.data.PlanRepository
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanConverter
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanItem
import com.arduia.expense.domain.PlanRate
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.byCurrency
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart

/** Everything one plan page shows. */
data class PlanDetail(
    val plan: Plan,
    val linked: List<FinanceRecord>,
    val items: List<PlanItem>,
    val group: GroupSnapshot,
    val categoryPlans: Map<String, Long>,
    val rates: List<PlanRate>,
) {
    val converter: PlanConverter get() = PlanConverter(plan.currency.code, rates.byCurrency())
}

/** [Loading] until every source has answered, so a half-read plan is never shown as empty. */
sealed interface PlanDetailState {
    data object Loading : PlanDetailState

    data object Missing : PlanDetailState

    data class Loaded(
        val detail: PlanDetail,
    ) : PlanDetailState
}

class ObservePlanDetail(
    private val plans: PlanRepository,
    private val records: FinanceRecordRepository,
    private val items: PlanItemRepository,
    private val group: PlanGroupRepository,
) {
    operator fun invoke(planId: PlanId): Flow<PlanDetailState> {
        val snapshot =
            combine(
                group.observePeople(planId),
                group.observeFund(planId),
                group.observeFundPayments(planId),
            ) { p, f, x ->
                GroupSnapshot(planId, p, f, x)
            }
        val settings = combine(plans.observeTripCategoryPlans(planId), plans.observeRates(planId)) { c, r -> c to r }
        return combine(plans.observeAll(), records.observeAll(), items.observe(planId), snapshot, settings) {
            all,
            rows,
            list,
            people,
            (categories, rates),
            ->
            val plan = all.firstOrNull { it.id == planId }
            if (plan == null) {
                PlanDetailState.Missing
            } else {
                val linked = rows.filter { (it.link as? RecordLink.ToPlan)?.planId == planId }
                PlanDetailState.Loaded(PlanDetail(plan, linked, list, people, categories, rates))
            }
        }.onStart<PlanDetailState> { emit(PlanDetailState.Loading) }
    }
}
