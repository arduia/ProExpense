package com.arduia.expense.feature.history

import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.RecordId

/** Deletes a journal record (design plan §JournalViewModel). */
class DeleteRecordUseCase(
    private val financeRecordRepository: FinanceRecordRepository,
) {
    suspend operator fun invoke(recordId: String): Result<Unit> = financeRecordRepository.delete(RecordId(recordId))
}

/** Updates the note on an existing journal record, leaving everything else untouched. */
class UpdateRecordNoteUseCase(
    private val financeRecordRepository: FinanceRecordRepository,
) {
    suspend operator fun invoke(
        recordId: String,
        note: String,
    ): Result<Unit> =
        when (val found = financeRecordRepository.getById(RecordId(recordId))) {
            is Result.Error -> found
            is Result.Success ->
                found.data
                    ?.let { financeRecordRepository.upsert(it.copy(note = note.ifBlank { null })) }
                    ?: Result.Error("No such record")
        }
}
