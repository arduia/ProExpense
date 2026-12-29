package com.arduia.expense.data

import com.arduia.expense.domain.FinanceRecord

enum class ExportFormat {
    CSV,
    JSON,
}

data class ImportSummary(
    val importedCount: Int,
    val skippedCount: Int,
)

interface ImportExportRepository {
    suspend fun exportAll(format: ExportFormat): Result<String>

    /** Everything the app keeps, as one CSV per kind, by file name ([BackupEntries]); one ZIP on the platform. */
    suspend fun exportGrouped(): Result<Map<String, String>>

    /** Counts what [files] of a backup hold, by file name. */
    suspend fun previewBackup(files: Map<String, String>): Result<BackupContents>

    /** Brings back every kind of data in [files]; settings and profile only [withSettings] (REQ-MORE-5 R17, R18). */
    suspend fun importBackup(
        files: Map<String, String>,
        withSettings: Boolean,
    ): Result<ImportSummary>

    /** Everything in [files] except expenses, settings and profile. Files that are absent are skipped. */
    suspend fun importPeopleData(files: Map<String, String>): Result<ImportSummary>

    suspend fun importFrom(
        content: String,
        format: ExportFormat,
    ): Result<ImportSummary>

    suspend fun previewImport(
        content: String,
        format: ExportFormat,
    ): Result<List<FinanceRecord>>
}
