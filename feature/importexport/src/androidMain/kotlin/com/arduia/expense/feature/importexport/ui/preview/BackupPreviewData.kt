package com.arduia.expense.feature.importexport.ui.preview

import com.arduia.expense.data.BackupComparison
import com.arduia.expense.data.BackupContents
import com.arduia.expense.data.CloudBackupFile
import com.arduia.expense.data.CloudPlace
import com.arduia.expense.data.DataAmounts
import com.arduia.expense.data.LastBackup
import com.arduia.expense.data.LastBackupPlace
import com.arduia.expense.data.RestoreSummary
import com.arduia.expense.feature.importexport.BackupFile
import com.arduia.expense.feature.importexport.BackupPageState
import com.arduia.expense.feature.importexport.BackupPlace
import com.arduia.expense.feature.importexport.BackupSource
import com.arduia.expense.feature.importexport.BackupTab
import com.arduia.expense.feature.importexport.CloudImportState
import com.arduia.expense.feature.importexport.RestoreState
import com.arduia.expense.feature.importexport.RestoreStep
import com.arduia.expense.feature.importexport.SavedBackup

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

val previewBackupPage =
    BackupPageState(
        isOpen = true,
        tab = BackupTab.BACK_UP,
        amounts = previewAmounts,
        version = "now",
        last = LastBackup(NEWER_BACKUP, records = 447, place = LastBackupPlace.DRIVE, version = "before"),
        cloud = CloudPlace.SignedIn("maya@example.com"),
    )

/** Nothing is recorded on this phone. */
val previewRestoreTab =
    BackupPageState(
        isOpen = true,
        tab = BackupTab.RESTORE,
        amounts = DataAmounts(),
        version = "now",
        cloud = CloudPlace.SignedIn("maya@example.com"),
    )

val previewSavedInDrive =
    SavedBackup(
        file = BackupFile("", "proexpense-2026-12-29.zip", checksum = "", hasPassword = false, version = "now"),
        place = BackupPlace.CLOUD,
        records = 450,
        email = "maya@example.com",
    )

val previewNew =
    BackupContents(
        expenses = 380,
        repeatingBills = 5,
        plans = 3,
        loans = 4,
        sharedCosts = 9,
        friends = 7,
        categories = 2,
        hasSettings = true,
    )

private val previewHere = BackupContents(32, plans = 1, loans = 2, sharedCosts = 2, friends = 2, categories = 1)

val previewFetched = BackupSource.Fetched("proexpense-2026-12-29.zip", NEWER_BACKUP, ByteArray(0))

val previewReview =
    RestoreState(
        step = RestoreStep.REVIEW,
        source = previewFetched,
        isUnlocked = true,
        comparison = BackupComparison(new = previewNew, alreadyHere = previewHere, unreadable = BackupContents()),
    )

val previewSummary = RestoreSummary(added = previewNew, alreadyHere = previewHere, withSettings = false)
