package com.arduia.expense.feature.importexport

import com.arduia.expense.data.ImportExportRepository
import com.arduia.expense.data.Result

/** Per-record-type CSVs (expenses/events/loans/shared costs), packaged into one zip by the caller. */
class ExportGroupedDataUseCase(
    private val repository: ImportExportRepository,
) {
    suspend operator fun invoke(): Result<Map<String, String>> = repository.exportGrouped()
}
