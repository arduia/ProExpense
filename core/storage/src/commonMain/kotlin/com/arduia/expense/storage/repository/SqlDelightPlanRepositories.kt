package com.arduia.expense.storage.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.arduia.expense.data.PlanGroupRepository
import com.arduia.expense.data.PlanItemRepository
import com.arduia.expense.data.PlanRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.FundEntry
import com.arduia.expense.domain.FundPayment
import com.arduia.expense.domain.ItemPriority
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanItem
import com.arduia.expense.domain.PlanPerson
import com.arduia.expense.domain.PlanRate
import com.arduia.expense.domain.PlanStatus
import com.arduia.expense.domain.PlanType
import com.arduia.expense.domain.RecordIntegrityVerifier
import com.arduia.expense.shared.currentEpochMillis
import com.arduia.expense.storage.catchingResult
import com.arduia.expense.storage.db.FinanceRecordQueries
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
        description = description,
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
                        description = plan.description,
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
                        description = plan.description,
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
                    queries.deleteFundPaymentsOfPlan(id.value)
                    queries.deleteTripCategoryPlansOfPlan(id.value)
                    queries.deleteRatesOfPlan(id.value)
                    queries.deletePlan(id.value)
                }
            }
        }

    override suspend fun getTripCategoryPlans(id: PlanId): Result<Map<String, Long>> =
        withContext(dispatcher) {
            catchingResult {
                queries.selectTripCategoryPlans(id.value).executeAsList().associate {
                    it.category_id to
                        it.planned_cents
                }
            }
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

    override fun observeTripCategoryPlans(id: PlanId): Flow<Map<String, Long>> =
        queries.selectTripCategoryPlans(id.value).asFlow().mapToList(dispatcher).map { rows ->
            rows.associate { it.category_id to it.planned_cents }
        }

    override fun observeRates(id: PlanId): Flow<List<PlanRate>> =
        queries
            .selectRatesOfPlan(id.value)
            .asFlow()
            .mapToList(dispatcher)
            .map { rows -> rows.map { it.toRate() } }

    override fun observeAllRates(): Flow<List<PlanRate>> =
        queries
            .selectAllPlanRates()
            .asFlow()
            .mapToList(dispatcher)
            .map { rows -> rows.map { it.toRate() } }

    override suspend fun getRates(id: PlanId): Result<List<PlanRate>> =
        withContext(
            dispatcher,
        ) { catchingResult { queries.selectRatesOfPlan(id.value).executeAsList().map { it.toRate() } } }

    override suspend fun setRate(rate: PlanRate): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                queries.upsertPlanRate(rate.planId.value, rate.currency.code, rate.rateMicros)
                Unit
            }
        }

    override suspend fun repair(): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                queries.transaction {
                    queries.deleteFundSettlements()
                    queries.clearFundSettlements()
                    queries.releaseDeadItemLinks()
                }
            }
        }

    private fun com.arduia.expense.storage.db.Plan_rate.toRate(): PlanRate {
        val currency = CurrencyCode(currency_code)
        return PlanRate(PlanId(plan_id), currency, rate_micros)
    }
}

class SqlDelightPlanItemRepository(
    private val queries: PlanQueries,
    private val recordQueries: FinanceRecordQueries,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val integrityVerifier: RecordIntegrityVerifier = RecordIntegrityVerifier(),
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
                    category_id = item.categoryId,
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

    override suspend fun confirmBought(
        itemId: String,
        record: FinanceRecord?,
    ): Result<Boolean> =
        withContext(dispatcher) {
            catchingResult {
                queries.transactionWithResult {
                    val item =
                        checkNotNull(queries.selectPlanItemById(itemId).executeAsOneOrNull()) { "No item with id $itemId" }
                    if (item.bought == 1L) {
                        false
                    } else {
                        record?.let { recordQueries.writeRecord(it, integrityVerifier) }
                        queries.confirmItemBought(recordId = record?.id?.value, id = itemId)
                        true
                    }
                }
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
                    people.forEach {
                        queries.insertPlanPerson(
                            planId.value,
                            it.personKey,
                            if (it.holdsFund) 1L else 0L,
                        )
                    }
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

    override fun observeFundPayments(planId: PlanId): Flow<List<FundPayment>> =
        queries.selectFundPaymentsOfPlan(planId.value).asFlow().mapToList(dispatcher).map { rows ->
            rows.map { FundPayment(it.record_id, PlanId(it.plan_id), it.created_at) }
        }

    override suspend fun addFundPayment(payment: FundPayment): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                queries.insertFundPayment(payment.recordId, payment.planId.value, payment.createdAtEpochMillis)
                Unit
            }
        }

    override suspend fun deleteFundPayment(recordId: String): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                queries.deleteFundPayment(recordId)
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
        categoryId = category_id,
    )
