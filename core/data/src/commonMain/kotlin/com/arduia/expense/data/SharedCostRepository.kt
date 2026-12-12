package com.arduia.expense.data

import com.arduia.expense.domain.EventId
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.Participant
import com.arduia.expense.domain.ParticipantId
import com.arduia.expense.domain.SharedCost
import com.arduia.expense.domain.SharedCostId
import com.arduia.expense.domain.SplitStrategy
import kotlinx.coroutines.flow.Flow

data class SharedCostInput(
    val title: String,
    val total: Money,
    val participants: List<Participant>,
    val splitStrategy: SplitStrategy = SplitStrategy.EqualSplit,
    val recordedAtEpochMillis: Long,
    val recordAsTransaction: Boolean = false,
    val payerId: ParticipantId? = null,
    val settledParticipantIds: Set<ParticipantId> = emptySet(),
    val eventId: EventId? = null,
)

data class SettlementLine(
    val participant: Participant,
    val owedAmount: Money,
)

data class SettlementSummary(
    val sharedCostId: SharedCostId,
    val lines: List<SettlementLine>,
)

interface SharedCostRepository {
    suspend fun create(input: SharedCostInput): Result<SharedCost>

    /** Every split, archived ones included (export needs them all). */
    suspend fun getAll(): Result<List<SharedCost>>

    suspend fun getById(id: SharedCostId): Result<SharedCost?>

    suspend fun update(sharedCost: SharedCost): Result<Unit>

    suspend fun delete(id: SharedCostId): Result<Unit>

    suspend fun archive(id: SharedCostId): Result<Unit>

    suspend fun unarchive(id: SharedCostId): Result<Unit>

    suspend fun getSettlement(sharedCostId: SharedCostId): Result<SettlementSummary>

    /** Active (not archived) splits only, newest first. */
    fun observeAll(): Flow<List<SharedCost>>

    /** Every split with its archived flag, newest first — one stream so archive/restore is one emission. */
    fun observeAllIncludingArchived(): Flow<List<SharedCost>>
}
