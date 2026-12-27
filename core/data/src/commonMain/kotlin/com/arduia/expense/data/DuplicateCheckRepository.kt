package com.arduia.expense.data

import com.arduia.expense.domain.FinanceRecord
import kotlinx.coroutines.flow.Flow

data class DuplicateEntry(
    val record: FinanceRecord,
    /** Null when the phone has not told its name yet. */
    val phoneName: String?,
    val isThisPhone: Boolean,
)

/** Two entries that may be one expense, typed on two phones (REQ-SYNC-3 R17). [earlier] is the same on every phone. */
data class DuplicatePair(
    val earlier: DuplicateEntry,
    val later: DuplicateEntry,
) {
    val id: String get() = "${earlier.record.id.value} ${later.record.id.value}"
}

/** What "Keep one" changed, so that it can be taken back. */
data class RemovedDuplicate(
    val pair: DuplicatePair,
    val wasPaidFromFund: Boolean,
    val planItemIds: List<String>,
    val repeatRuleIds: List<String>,
    val hasMovedRepeat: Boolean,
    val hasMovedPlan: Boolean,
)

/** Nothing is removed without an answer, and an answer holds on every phone. */
interface DuplicateCheckRepository {
    /** The newest first. */
    fun observePairs(): Flow<List<DuplicatePair>>

    suspend fun keepBoth(pair: DuplicatePair): Result<Unit>

    /**
     * Removes the later entry; its repeat, plan and plan item go to the earlier one. An error when one of them
     * is not there any more, so both can never be gone.
     */
    suspend fun keepOne(pair: DuplicatePair): Result<RemovedDuplicate>

    suspend fun undo(removed: RemovedDuplicate): Result<Unit>
}
