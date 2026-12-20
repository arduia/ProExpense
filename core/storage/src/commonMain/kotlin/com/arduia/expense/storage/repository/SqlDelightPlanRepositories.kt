package com.arduia.expense.storage.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.arduia.expense.data.PlanGroupRepository
import com.arduia.expense.data.PlanItemRepository
import com.arduia.expense.data.PlanRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FundEntry
import com.arduia.expense.domain.ItemPriority
import com.arduia.expense.domain.PairSettlement
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanItem
import com.arduia.expense.domain.PlanPerson
import com.arduia.expense.domain.PlanStatus
import com.arduia.expense.domain.PlanType
import com.arduia.expense.shared.currentEpochMillis
import com.arduia.expense.storage.catchingResult
import com.arduia.expense.storage.db.PlanQueries
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import com.arduia.expense.storage.db.Plan as PlanRow

internal fun PlanType.code(): Long =
    when (this) {
        PlanType.EVENT -> 0L
        PlanType.TRIP -> 1L
        PlanType.GROUP -> 2L
    }

private fun Long.planType(): PlanType =
    when (this) {
        0L -> PlanType.EVENT
        1L -> PlanType.TRIP
        2L -> PlanType.GROUP
        else -> error("Unknown plan_type: $this")
    }

private fun PlanRow.toDomain() =
    Plan(
        id = PlanId(id),
        name = name,
        type = plan_type.planType(),
        currency = CurrencyCode(currency_code),
        limitCents = limit_cents,
        startDate = start_date,
        endDate = end_date,
        tripCurrency = trip_currency_code?.let { CurrencyCode(it) },
        status = if (status == 1L) PlanStatus.CLOSED else PlanStatus.ACTIVE,
        archived = is_archived == 1L,
        createdAtEpochMillis = created_at,
        closedAtEpochMillis = closed_at,
    )

class SqlDelightPlanRepository(
    private val queries: PlanQueries,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : PlanRepository {
    override fun observeAll(): Flow<List<Plan>> =
        queries
            .selectAllPlans()
            .asFlow()
            .mapToList(dispatcher)
            .map { rows -> rows.map { it.toDomain() } }

    override suspend fun getAll(): Result<List<Plan>> =
        withContext(dispatcher) { catchingResult { queries.selectAllPlans().executeAsList().map { it.toDomain() } } }

    override suspend fun getById(id: PlanId): Result<Plan?> =
        withContext(dispatcher) { catchingResult { queries.selectPlanById(id.value).executeAsOneOrNull()?.toDomain() } }

    override suspend fun upsert(plan: Plan): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                val existing = queries.selectPlanById(plan.id.value).executeAsOneOrNull()
                val wasClosed = existing?.status == 1L
                val closedAt =
                    when {
                        plan.status != PlanStatus.CLOSED -> null
                        wasClosed -> existing?.closed_at
                        else -> currentEpochMillis()
                    }
                if (existing == null) {
                    queries.insertPlan(
                        id = plan.id.value,
                        name = plan.name.trim(),
                        name_key = plan.name.trim().lowercase(),
                        plan_type = plan.type.code(),
                        start_date = plan.startDate,
                        end_date = plan.endDate,
                        currency_code = plan.currency.code,
                        limit_cents = plan.limitCents,
                        trip_currency_code = plan.tripCurrency?.code,
                        status = if (plan.status == PlanStatus.CLOSED) 1L else 0L,
                        is_archived = if (plan.archived) 1L else 0L,
                        created_at = currentEpochMillis(),
                        closed_at = closedAt,
                    )
                } else {
                    queries.updatePlan(
                        name = plan.name.trim(),
                        name_key = plan.name.trim().lowercase(),
                        plan_type = plan.type.code(),
                        start_date = plan.startDate,
                        end_date = plan.endDate,
                        currency_code = plan.currency.code,
                        limit_cents = plan.limitCents,
                        trip_currency_code = plan.tripCurrency?.code,
                        status = if (plan.status == PlanStatus.CLOSED) 1L else 0L,
                        is_archived = if (plan.archived) 1L else 0L,
                        closed_at = closedAt,
                        id = plan.id.value,
                    )
                }
                Unit
            }
        }

    override suspend fun delete(id: PlanId): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                queries.transaction {
                    queries.unlinkRecordsOfPlan(id.value)
                    queries.deleteItemsOfPlan(id.value)
                    queries.deletePeopleOfPlan(id.value)
                    queries.deleteFundOfPlan(id.value)
                    queries.deletePairSettlementsOfPlan(id.value)
                    queries.deleteTripCategoryPlansOfPlan(id.value)
                    queries.deletePlan(id.value)
                }
            }
        }

    override suspend fun getTripCategoryPlans(id: PlanId): Result<Map<String, Long>> =
        withContext(dispatcher) {
            catchingResult { queries.selectTripCategoryPlans(id.value).executeAsList().associate { it.category_id to it.planned_cents } }
        }

    override suspend fun setTripCategoryPlans(
        id: PlanId,
        plannedCents: Map<String, Long>,
    ): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                queries.transaction {
                    queries.deleteTripCategoryPlansOfPlan(id.value)
                    plannedCents.forEach { (cat, cents) -> queries.upsertTripCategoryPlan(id.value, cat, cents) }
                }
            }
        }
}

class SqlDelightPlanItemRepository(
    private val queries: PlanQueries,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : PlanItemRepository {
    override fun observe(planId: PlanId): Flow<List<PlanItem>> =
        queries
            .selectItemsOfPlan(planId.value)
            .asFlow()
            .mapToList(dispatcher)
            .map { rows -> rows.map { it.toItem() } }

    override fun observeAll(): Flow<List<PlanItem>> =
        queries
            .selectAllPlanItems()
            .asFlow()
            .mapToList(dispatcher)
            .map { rows -> rows.map { it.toItem() } }

    override suspend fun upsert(item: PlanItem): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                queries.insertPlanItem(
                    id = item.id,
                    plan_id = item.planId.value,
                    title = item.title,
                    priority = if (item.priority == ItemPriority.NICE_TO_HAVE) 1L else 0L,
                    expected_cents = item.expectedCents,
                    bought = if (item.bought) 1L else 0L,
                    linked_record_id = item.linkedRecordId,
                    position = item.position.toLong(),
                )
                Unit
            }
        }

    override suspend fun delete(itemId: String): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                queries.deletePlanItem(itemId)
                Unit
            }
        }

    override suspend fun clearRecordLink(recordId: String): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                queries.clearItemLinkForRecord(recordId)
                Unit
            }
        }
}

class SqlDelightPlanGroupRepository(
    private val queries: PlanQueries,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : PlanGroupRepository {
    override fun observePeople(planId: PlanId): Flow<List<PlanPerson>> =
        queries.selectPeopleOfPlan(planId.value).asFlow().mapToList(dispatcher).map { rows ->
            rows.map { PlanPerson(PlanId(it.plan_id), it.person_key, it.holds_fund == 1L) }
        }

    override suspend fun setPeople(
        planId: PlanId,
        people: List<PlanPerson>,
    ): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                queries.transaction {
                    queries.deletePeopleOfPlan(planId.value)
                    people.forEach { queries.insertPlanPerson(planId.value, it.personKey, if (it.holdsFund) 1L else 0L) }
                }
            }
        }

    override fun observeFund(planId: PlanId): Flow<List<FundEntry>> =
        queries.selectFundOfPlan(planId.value).asFlow().mapToList(dispatcher).map { rows ->
            rows.map { FundEntry(it.id, PlanId(it.plan_id), it.person_key, it.cents, it.settlement_id, it.created_at) }
        }

    override suspend fun addFundEntry(entry: FundEntry): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                queries.insertFundEntry(
                    entry.id,
                    entry.planId.value,
                    entry.personKey,
                    entry.cents,
                    entry.settlementId,
                    entry.createdAtEpochMillis,
                )
                Unit
            }
        }

    override suspend fun deleteFundEntry(id: String): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                queries.deleteFundEntry(id)
                Unit
            }
        }

    override fun observePairSettlements(planId: PlanId): Flow<List<PairSettlement>> =
        queries.selectPairSettlementsOfPlan(planId.value).asFlow().mapToList(dispatcher).map { rows ->
            rows.map { PairSettlement(it.id, PlanId(it.plan_id), it.from_person_key, it.to_person_key, it.cents, it.created_at) }
        }

    override suspend fun addPairSettlement(settlement: PairSettlement): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                queries.insertPairSettlement(
                    settlement.id,
                    settlement.planId.value,
                    settlement.fromPersonKey,
                    settlement.toPersonKey,
                    settlement.cents,
                    settlement.createdAtEpochMillis,
                )
                Unit
            }
        }

    override suspend fun deletePairSettlement(id: String): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                queries.deletePairSettlement(id)
                Unit
            }
        }
}

private fun com.arduia.expense.storage.db.Plan_item.toItem(): PlanItem =
    PlanItem(
        id = id,
        planId = PlanId(plan_id),
        title = title,
        priority = if (priority == 1L) ItemPriority.NICE_TO_HAVE else ItemPriority.MUST_HAVE,
        expectedCents = expected_cents,
        bought = bought == 1L,
        linkedRecordId = linked_record_id,
        position = position.toInt(),
    )
