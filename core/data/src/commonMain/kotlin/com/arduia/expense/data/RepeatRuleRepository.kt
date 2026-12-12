package com.arduia.expense.data

import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RepeatRule
import com.arduia.expense.domain.RepeatRuleId
import kotlinx.coroutines.flow.Flow

/** Repeating bills behind the Home Due card and the Journal detail Repeats row (REQ-PRD-1 R4, R5). */
interface RepeatRuleRepository {
    /** Live list of active rules; the Due card is derived from it. */
    fun observeActive(): Flow<List<RepeatRule>>

    suspend fun getAll(): Result<List<RepeatRule>>

    suspend fun getById(id: RepeatRuleId): Result<RepeatRule?>

    /** The active rule set on [recordId], if any. */
    suspend fun getForRecord(recordId: RecordId): Result<RepeatRule?>

    suspend fun upsert(rule: RepeatRule): Result<Unit>

    suspend fun setNextDue(
        id: RepeatRuleId,
        nextDueEpochDay: Long,
    ): Result<Unit>

    suspend fun stop(id: RepeatRuleId): Result<Unit>

    /** Stops every rule set on [recordId] (deleting an entry stops its repeat, D9). */
    suspend fun stopForRecord(recordId: RecordId): Result<Unit>
}
