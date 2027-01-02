package com.arduia.expense.feature.importexport

import com.arduia.expense.data.AccountBackup
import com.arduia.expense.data.BackupEntries
import com.arduia.expense.data.ImportExportRepository
import com.arduia.expense.data.Result

/** Per-record-type CSVs (expenses/events/loans/shared costs), packaged into one zip by the caller. */
class ExportGroupedDataUseCase(
    private val repository: ImportExportRepository,
    private val account: AccountBackup? = null,
) {
    /** The account, and the keys of what is shared, are only in a backup that will be locked with [password]. */
    suspend operator fun invoke(password: String = ""): Result<Map<String, String>> {
        val files = repository.exportGrouped()
        if (files !is Result.Success) return files
        if (password.isBlank()) return Result.Success(files.data - BackupEntries.ONLY_LOCKED)
        val own = account?.export()?.let { mapOf(BackupEntries.ACCOUNT to it) }.orEmpty()
        return Result.Success(files.data + own)
    }
}
