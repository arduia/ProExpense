package com.arduia.expense.feature.importexport.ui.preview

import com.arduia.expense.data.BackupContents
import com.arduia.expense.data.CloudBackupFile
import com.arduia.expense.data.CloudPlace
import com.arduia.expense.data.ImportSummary
import com.arduia.expense.feature.importexport.CloudImportState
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

/** Dec 29 and Nov 14, 2026. */
private const val NEWER_BACKUP = 1_798_540_920_000L
private const val OLDER_BACKUP = 1_794_679_500_000L

val previewCloudBackups =
    CloudImportState(
        place = CloudPlace.SignedIn("maya@example.com"),
        files =
            listOf(
                CloudBackupFile("2", "proexpense-2026-12-29.zip", NEWER_BACKUP, records = 450, hasPassword = true),
                CloudBackupFile("1", "proexpense-2026-11-14.zip", OLDER_BACKUP, records = 398),
            ),
    )
