package com.arduia.expense.storage.repository

import com.arduia.expense.domain.FundEntry
import com.arduia.expense.domain.ItemPriority
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanItem
import com.arduia.expense.domain.PlanPerson
import com.arduia.expense.domain.PlanRate
import com.arduia.expense.domain.PlanStatus
import com.arduia.expense.storage.db.ProExpenseDatabase

/** Every row of a plan, written inside a transaction. What a row points at may arrive later. */
internal fun ProExpenseDatabase.writePlan(
    plan: Plan,
    createdAt: Long,
    closedAt: Long?,
) {
    val name = plan.name.trim()
    planQueries.upsertPlan(
        id = plan.id.value,
        name = name,
        name_key = name.lowercase(),
        plan_type = plan.type.code(),
        start_date = plan.startDate,
        end_date = plan.endDate,
        currency_code = plan.currency.code,
        limit_cents = plan.limitCents,
        trip_currency_code = plan.tripCurrency?.code,
        status = if (plan.status == PlanStatus.CLOSED) 1L else 0L,
        is_archived = if (plan.archived) 1L else 0L,
        description = plan.description,
        created_at = createdAt,
        closed_at = closedAt,
    )
}

internal fun ProExpenseDatabase.writePlanItem(item: PlanItem) {
    val categoryId = item.categoryId
    val recordId = item.linkedRecordId
    planQueries.expectPlan(item.planId.value)
    categoryId?.let(categoryQueries::expectCategory)
    if (recordId != null) {
        val category = categoryId ?: ANY_CATEGORY
        categoryQueries.expectCategory(category)
        recordQueries.expectRecord(recordId, category)
    }
    planQueries.upsertPlanItem(
        id = item.id,
        plan_id = item.planId.value,
        title = item.title,
        priority = if (item.priority == ItemPriority.NICE_TO_HAVE) 1L else 0L,
        expected_cents = item.expectedCents,
        bought = if (item.bought) 1L else 0L,
        record_id = recordId,
        category_id = categoryId,
        position = item.position.toLong(),
    )
}

internal fun ProExpenseDatabase.writePlanPeople(
    planId: PlanId,
    people: List<PlanPerson>,
) {
    val rows = People(this)
    planQueries.expectPlan(planId.value)
    val before = planQueries.selectPlanPersonIds(planId.value).executeAsList()
    val kept =
        people.map {
            val personId = rows.idInPlan(it.personKey)
            val id = RowIds.planPerson(planId.value, personId)
            planQueries.upsertPlanPerson(id, planId.value, personId, if (it.holdsFund) 1L else 0L)
            id
        }
    (before - kept.toSet()).forEach(planQueries::deletePlanPerson)
}

internal fun ProExpenseDatabase.writeFundEntry(entry: FundEntry) {
    val people = People(this)
    planQueries.expectPlan(entry.planId.value)
    entry.settlementId?.let {
        people.me()
        recordQueries.expectSettlement(it)
    }
    planQueries.upsertFundEntry(
        id = entry.id,
        plan_id = entry.planId.value,
        person_id = people.idInPlan(entry.personKey),
        settlement_id = entry.settlementId,
        cents = entry.cents,
        created_at = entry.createdAtEpochMillis,
    )
}

internal fun ProExpenseDatabase.writePlanBudgets(
    planId: PlanId,
    plannedCents: Map<String, Long>,
) {
    planQueries.expectPlan(planId.value)
    val before = planQueries.selectBudgetsOfPlan(planId.value).executeAsList().map { it.id }
    val kept =
        plannedCents.map { (categoryId, cents) ->
            val id = RowIds.planBudget(planId.value, categoryId)
            categoryQueries.expectCategory(categoryId)
            planQueries.upsertPlanBudget(id, planId.value, categoryId, cents)
            id
        }
    (before - kept.toSet()).forEach(planQueries::deletePlanBudget)
}

internal fun ProExpenseDatabase.writePlanRate(rate: PlanRate) {
    val planId = rate.planId.value
    planQueries.expectPlan(planId)
    planQueries.upsertPlanRate(RowIds.planRate(planId, rate.currency.code), planId, rate.currency.code, rate.rateMicros)
}

// A placeholder expense needs a category; the real expense brings its own.
internal const val ANY_CATEGORY = "food"

/** What a plan still says about entries that are gone. */
internal fun ProExpenseDatabase.repairPlans() {
    planQueries.deleteFundSettlements()
    planQueries.clearFundSettlements()
    planQueries.releaseDeadItemLinks()
}
