package com.arduia.expense.data

import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordLink

/**
 * Deleting an entry from a list (REQ-HIS-2 R10), the same on Home and in the Journal: gone at once with
 * an Undo, except when Undo could not repair what the delete ends — a repeat, or a plan's link to it.
 */
class DeleteWithUndo(
    private val records: FinanceRecordRepository,
    private val repeatRules: RepeatRuleRepository,
) {
    sealed interface Outcome {
        data class Deleted(
            val record: FinanceRecord,
        ) : Outcome

        data class NeedsConfirmation(
            val repeats: Boolean,
        ) : Outcome

        data object Failed : Outcome
    }

    suspend fun request(id: RecordId): Outcome {
        val found = records.getById(id)
        val rule = repeatRules.getForRecord(id)
        val record = (found as? Result.Success)?.data
        // An unreadable repeat asks rather than risk ending it silently.
        val repeats = rule !is Result.Success || rule.data != null
        return when {
            record == null -> Outcome.Failed
            repeats || record.link is RecordLink.ToPlan -> Outcome.NeedsConfirmation(repeats)
            records.delete(id) is Result.Success -> Outcome.Deleted(record)
            else -> Outcome.Failed
        }
    }

    suspend fun undo(record: FinanceRecord): Result<Unit> = records.restore(record)
}
