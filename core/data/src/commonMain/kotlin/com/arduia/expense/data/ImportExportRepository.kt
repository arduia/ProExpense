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

    /**
     * Per-record-type CSV export, keyed by filename ("expenses.csv", "events.csv", "debts.csv",
     * "shared_costs.csv", "repeat_rules.csv", "settlements.csv", "person_aliases.csv") — packaged into a single zip
     * by the platform layer
     * (US-IE-1). Only
     * expenses.csv round-trips through [importFrom]/[previewImport]; the other files are
     * reference-only exports of data this repository doesn't otherwise expose as FinanceRecords.
     */
    suspend fun exportGrouped(): Result<Map<String, String>>

    /**
     * Restores the people data of a grouped export (loans, splits with payer/settled/event,
     * settlements, same-person answers) from its per-type CSVs, keyed by filename (REQ-PRD-1 R23).
     * Files that are absent are skipped, so an older backup imports what it has.
     */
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
