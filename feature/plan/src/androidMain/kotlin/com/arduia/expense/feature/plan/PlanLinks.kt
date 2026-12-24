package com.arduia.expense.feature.plan

import android.content.res.Resources
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanItem
import com.arduia.expense.domain.PlanStatus
import com.arduia.expense.domain.PlanType
import com.arduia.expense.domain.byCurrency
import com.arduia.expense.domain.toSpentLine
import com.arduia.expense.feature.plan.ui.PlanKind
import com.arduia.expense.feature.plan.ui.links.PartOfFundUi
import com.arduia.expense.feature.plan.ui.links.PartOfUi
import com.arduia.expense.shared.CurrencyCatalog
import com.arduia.expense.ui.design.AmountInput

/** A plan a friend is in, for their page in People (REQ-PLN-5 R18, R19). */
data class FriendPlanSummary(
    val planId: String,
    val name: String,
    val kind: PlanKind,
    val caption: String,
    val archived: Boolean,
)

internal val PlanType.kind: PlanKind
    get() = PlanKind.of(isTrip = this == PlanType.TRIP, isGroup = this == PlanType.GROUP)

private fun Plan.money(cents: Long): String = AmountInput.formatMoney(cents, CurrencyCatalog.symbolFor(currency.code))

/** Active plans first, newest first; archived ones are kept so they can still block a delete. */
internal fun friendPlans(
    personKey: String,
    plans: List<Plan>,
    snapshots: Map<com.arduia.expense.domain.PlanId, GroupSnapshot>,
    resources: Resources,
): List<FriendPlanSummary> =
    plans
        .filter { plan -> snapshots[plan.id]?.people.orEmpty().any { it.personKey == personKey } }
        .sortedWith(compareBy<Plan> { it.status == PlanStatus.CLOSED }.thenByDescending { it.createdAtEpochMillis })
        .map { plan ->
            val putIn = snapshots[plan.id]?.putInBy(personKey) ?: 0L
            FriendPlanSummary(
                planId = plan.id.value,
                name = plan.name,
                kind = plan.type.kind,
                caption =
                    if (putIn > 0) {
                        resources.getString(R.string.plan_friend_put_in, plan.money(putIn))
                    } else {
                        resources.getString(R.string.group_friend_caption)
                    },
                archived = plan.archived,
            )
        }

/** The "Part of" card of one linked expense. */
internal fun partOf(
    detail: PlanDetail,
    recordId: String,
    resources: Resources,
): PartOfUi? {
    val plan = detail.plan
    val record = detail.linked.firstOrNull { it.id.value == recordId } ?: return null
    val converter = detail.converter
    val spent = detail.linked.sumOf { converter.toPlanCents(it.toSpentLine()) ?: 0L }
    val progress = computePlanProgress(spent, plan.limitCents)
    val item: PlanItem? = detail.items.firstOrNull { it.linkedRecordId == recordId }
    val left =
        when {
            progress == null -> resources.getString(R.string.plan_part_of_spent, plan.money(spent))
            progress.exceeded -> resources.getString(R.string.plan_part_of_over, plan.money(-progress.leftCents))
            plan.type == PlanType.GROUP ->
                resources.getString(R.string.plan_part_of_group_left, plan.money(progress.leftCents))
            else -> resources.getString(R.string.plan_left_amount, plan.money(progress.leftCents))
        }
    return PartOfUi(
        planId = plan.id.value,
        planName = plan.name,
        kind = plan.type.kind,
        caption = item?.let { resources.getString(R.string.plan_part_of_item, it.title, left) } ?: left,
        fraction = progress?.ratio?.toFloat(),
        over = progress?.exceeded == true,
        fund =
            if (plan.type == PlanType.GROUP) {
                val paid = record.id.value in detail.group.paidRecordIds(detail.linked)
                val money = groupMoney(plan, detail.group, detail.linked, detail.rates.byCurrency())
                PartOfFundUi(
                    paid = paid,
                    caption =
                        if (money.fundLeftCents < 0) {
                            resources.getString(R.string.plan_fund_short_by, plan.money(-money.fundLeftCents))
                        } else {
                            resources.getString(R.string.plan_fund_left, plan.money(money.fundLeftCents))
                        },
                    enabled = paid || converter.toPlanCents(record.toSpentLine()) != null,
                )
            } else {
                null
            },
        paysForItem = item != null,
    )
}
