package com.arduia.expense.feature.importexport.ui.preview

import com.arduia.expense.data.BackupContents
import com.arduia.expense.data.ImportSummary
import com.arduia.expense.feature.importexport.ImportUiState

data class MoreExportFileUi(
    val fileName: String,
    val subtitle: String,
)

val previewMoreExportFiles =
    listOf(
        MoreExportFileUi("expenses.csv", "All logged expenses + @ tags"),
        MoreExportFileUi("events.csv", "Event budgets & status"),
        MoreExportFileUi("debts.csv", "Lent / owed records"),
        MoreExportFileUi("shared_costs.csv", "Saved bill splits"),
    )

val previewMoreImportEmpty = ImportUiState()

val previewMoreImportReading = ImportUiState(fileName = "proexpense-2026-12-28.zip", isReading = true)

val previewMoreImportPicked = ImportUiState(fileName = "backup-2026-05.csv", contents = BackupContents(expenses = 42))

val previewMoreImportFull =
    ImportUiState(
        fileName = "proexpense-2026-12-28.zip",
        contents =
            BackupContents(
                expenses = 412,
                repeatingBills = 5,
                plans = 4,
                loans = 6,
                sharedCosts = 11,
                friends = 9,
                categories = 3,
                hasSettings = true,
            ),
        isUnlocked = true,
    )

val previewMoreImportDone = previewMoreImportFull.copy(summary = ImportSummary(importedCount = 438, skippedCount = 12))

val previewMoreImportError = ImportUiState(fileName = "notes.txt", isUnreadable = true)

val previewMoreImportLocked = ImportUiState(fileName = "pro-expense-export-20260702.zip", needsPassword = true)
