package com.arduia.expense.feature.importexport

import com.arduia.expense.data.BackupContents
import com.arduia.expense.data.ExportFormat
import com.arduia.expense.data.ImportExportRepository
import com.arduia.expense.data.ImportSummary
import com.arduia.expense.data.Result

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

class PreviewBackupUseCase(
    private val repository: ImportExportRepository,
) {
    suspend operator fun invoke(files: Map<String, String>): Result<BackupContents> = repository.previewBackup(files)
}

class ImportBackupUseCase(
    private val repository: ImportExportRepository,
) {
    suspend operator fun invoke(
        files: Map<String, String>,
        withSettings: Boolean,
    ): Result<ImportSummary> = repository.importBackup(files, withSettings)
}
