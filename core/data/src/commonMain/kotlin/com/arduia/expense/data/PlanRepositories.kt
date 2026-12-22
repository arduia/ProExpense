package com.arduia.expense.data

import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.FundEntry
import com.arduia.expense.domain.FundPayment
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanItem
import com.arduia.expense.domain.PlanPerson
import com.arduia.expense.domain.PlanRate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

interface PlanRepository {
    fun observeAll(): Flow<List<Plan>>

    suspend fun getAll(): Result<List<Plan>>

    suspend fun getById(id: PlanId): Result<Plan?>

    /** Inserts or updates; the unique case-insensitive name is enforced by the caller's validation and the table. */
    suspend fun upsert(plan: Plan): Result<Unit>

    /** Removes the plan and its rows; linked expenses stay in Journal and Reports, unlinked (PC10). */
    suspend fun delete(id: PlanId): Result<Unit>

    suspend fun getTripCategoryPlans(id: PlanId): Result<Map<String, Long>>

    suspend fun setTripCategoryPlans(
        id: PlanId,
        plannedCents: Map<String, Long>,
    ): Result<Unit>

    fun observeTripCategoryPlans(id: PlanId): Flow<Map<String, Long>> = flowOf(emptyMap())

    fun observeRates(id: PlanId): Flow<List<PlanRate>> = flowOf(emptyList())

    fun observeAllRates(): Flow<List<PlanRate>> = flowOf(emptyList())

    suspend fun getRates(id: PlanId): Result<List<PlanRate>> = Result.Success(emptyList())

    suspend fun setRate(rate: PlanRate): Result<Unit> = Result.Error("Rates are not stored here")

    /** REQ-PLN-5 R15, R16 — releases dead item links and removes fund money once recorded as repayments. */
    suspend fun repair(): Result<Unit> = Result.Success(Unit)
}

interface PlanItemRepository {
    fun observe(planId: PlanId): Flow<List<PlanItem>>

    fun observeAll(): Flow<List<PlanItem>>

    suspend fun upsert(item: PlanItem): Result<Unit>

    suspend fun delete(itemId: String): Result<Unit>

    /**
     * Ticks an item for good and, with a [record], saves and links that expense: both or neither.
     * False means the item was already bought and nothing was written (REQ-PLN-1 E15–E17).
     */
    suspend fun confirmBought(
        itemId: String,
        record: FinanceRecord?,
    ): Result<Boolean>
}

interface PlanGroupRepository {
    fun observePeople(planId: PlanId): Flow<List<PlanPerson>>

    suspend fun setPeople(
        planId: PlanId,
        people: List<PlanPerson>,
    ): Result<Unit>

    fun observeFund(planId: PlanId): Flow<List<FundEntry>>

    suspend fun addFundEntry(entry: FundEntry): Result<Unit>

    suspend fun deleteFundEntry(id: String): Result<Unit>

    fun observeFundPayments(planId: PlanId): Flow<List<FundPayment>>

    suspend fun addFundPayment(payment: FundPayment): Result<Unit>

    suspend fun deleteFundPayment(recordId: String): Result<Unit>
}
