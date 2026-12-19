package com.arduia.expense.data

import com.arduia.expense.domain.FundEntry
import com.arduia.expense.domain.PairSettlement
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanItem
import com.arduia.expense.domain.PlanPerson
import kotlinx.coroutines.flow.Flow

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
}

interface PlanItemRepository {
    fun observe(planId: PlanId): Flow<List<PlanItem>>

    fun observeAll(): Flow<List<PlanItem>>

    suspend fun upsert(item: PlanItem): Result<Unit>

    suspend fun delete(itemId: String): Result<Unit>

    /** E10 — a deleted record clears the item's link and keeps its tick. */
    suspend fun clearRecordLink(recordId: String): Result<Unit>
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

    fun observePairSettlements(planId: PlanId): Flow<List<PairSettlement>>

    suspend fun addPairSettlement(settlement: PairSettlement): Result<Unit>

    suspend fun deletePairSettlement(id: String): Result<Unit>
}
