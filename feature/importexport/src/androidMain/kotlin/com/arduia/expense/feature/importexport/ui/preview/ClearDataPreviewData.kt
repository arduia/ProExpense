package com.arduia.expense.feature.importexport.ui.preview

import com.arduia.expense.data.CloudPlace
import com.arduia.expense.data.DataAmounts
import com.arduia.expense.data.DataKind
import com.arduia.expense.feature.importexport.BackupFile
import com.arduia.expense.feature.importexport.BackupState
import com.arduia.expense.feature.importexport.ClearDataState
import com.arduia.expense.feature.importexport.ClearStep
import com.arduia.expense.feature.importexport.CloudChoice
import com.arduia.expense.feature.importexport.SavedPlaces

/** Jan 3, 2025 and Dec 28, 2026, at noon. */
private const val FIRST_EXPENSE = 1_735_905_600_000L
private const val LAST_EXPENSE = 1_798_459_200_000L

val previewAmounts =
    DataAmounts(
        kinds =
            mapOf(
                DataKind.EXPENSES to 412,
                DataKind.REPEATING_BILLS to 5,
                DataKind.PLANS to 4,
                DataKind.LOANS to 6,
                DataKind.SHARED_COSTS to 11,
            ),
        trips = 1,
        groups = 1,
        paybacks = 3,
        firstExpenseAt = FIRST_EXPENSE,
        lastExpenseAt = LAST_EXPENSE,
        friends = 9,
        categories = 3,
    )

val previewDrive = CloudPlace.SignedIn("maya@example.com", waiting = 3)

val previewBackup = BackupState(cloud = previewDrive, version = "now")

val previewCloudChoice = CloudChoice(isOn = true, otherPhones = listOf("Pixel 7"))

/** Google Drive is cleared too, so a backup is a file of its own there. */
val previewZip = previewBackup.copy(isClearingCloud = true)

val previewFile =
    BackupFile("", "proexpense-2026-12-28.zip", checksum = "", hasPassword = true, version = "now")

val previewBothPlaces =
    SavedPlaces(email = "maya@example.com", fileName = "proexpense-2026-12-28.zip", hasFilePassword = true)

val previewCloudFile = previewBothPlaces.copy(isCloudFile = true, hasCloudFilePassword = true)

private val previewChoice = setOf(DataKind.EXPENSES, DataKind.LOANS)

fun previewClear(
    step: ClearStep,
    isStartOver: Boolean = false,
) = ClearDataState(
    isOpen = true,
    step = step,
    amounts = previewAmounts,
    chosen = if (isStartOver) emptySet() else previewChoice,
    isStartOver = isStartOver,
    removed = previewAmounts,
    places = previewBothPlaces,
)
