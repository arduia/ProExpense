package com.arduia.expense.feature.importexport

import com.arduia.expense.data.ClearDataRepository
import com.arduia.expense.data.CloudRecords
import com.arduia.expense.data.ExportFormat
import com.arduia.expense.data.ImportExportRepository
import com.arduia.expense.data.ImportSummary
import com.arduia.expense.data.Result
import com.arduia.expense.domain.FinanceRecord

class ExportDataUseCase(
    private val repository: ImportExportRepository,
) {
    suspend operator fun invoke(format: ExportFormat = ExportFormat.CSV): Result<String> = repository.exportAll(format)
}

/** Per-record-type CSVs (expenses/events/loans/shared costs), packaged into one zip by the caller. */
class ExportGroupedDataUseCase(
    private val repository: ImportExportRepository,
) {
    suspend operator fun invoke(): Result<Map<String, String>> = repository.exportGrouped()
}

class PreviewImportUseCase(
    private val repository: ImportExportRepository,
) {
    suspend operator fun invoke(
        content: String,
        format: ExportFormat,
    ): Result<List<FinanceRecord>> = repository.previewImport(content, format)
}

class ImportDataUseCase(
    private val repository: ImportExportRepository,
) {
    suspend operator fun invoke(
        content: String,
        format: ExportFormat,
    ): Result<ImportSummary> = repository.importFrom(content, format)
}

class ImportPeopleDataUseCase(
    private val repository: ImportExportRepository,
) {
    suspend operator fun invoke(files: Map<String, String>): Result<ImportSummary> =
        if (files.isEmpty()) Result.Success(ImportSummary(0, 0)) else repository.importPeopleData(files)
}

object ClearDataOptionId {
    const val EXPENSES = "expenses"
    const val EVENTS = "events"
    const val LOANS = "loans"
    const val SHARED = "shared"
    const val EVERYTHING = "everything"
}

class ClearSelectedDataUseCase(
    private val repository: ClearDataRepository,
    private val cloud: CloudRecords,
) {
    suspend operator fun invoke(selectedIds: Set<String>): Result<Unit> {
        if (selectedIds.isNotEmpty() && cloud.isOn()) cloud.turnOff()
        if (ClearDataOptionId.EVERYTHING in selectedIds) {
            return repository.clearAll()
        }
        if (ClearDataOptionId.EXPENSES in selectedIds) {
            val result = repository.clearExpenses()
            if (result is Result.Error) return result
        }
        if (ClearDataOptionId.EVENTS in selectedIds) {
            val result = repository.clearEvents()
            if (result is Result.Error) return result
        }
        if (ClearDataOptionId.LOANS in selectedIds) {
            val result = repository.clearLoans()
            if (result is Result.Error) return result
        }
        if (ClearDataOptionId.SHARED in selectedIds) {
            val result = repository.clearSharedCosts()
            if (result is Result.Error) return result
        }
        return Result.Success(Unit)
    }
}
