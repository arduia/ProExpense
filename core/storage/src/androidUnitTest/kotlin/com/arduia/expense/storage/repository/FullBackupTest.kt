package com.arduia.expense.storage.repository

import com.arduia.expense.data.BackupContents
import com.arduia.expense.data.BackupEntries
import com.arduia.expense.data.ExportFormat
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.ProfilePicture
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

// REQ-MORE-5 R17, R18 — a backup holds everything and brings everything back.
class FullBackupTest {
    private suspend fun FullPhone.export() = value(storage.importExportRepository.exportGrouped())

    private suspend fun FullPhone.import(
        files: Map<String, String>,
        withSettings: Boolean = true,
    ) = value(storage.importExportRepository.importBackup(files, withSettings))

    /** A friend gets the ID of the new phone; everything that names a friend uses the name. */
    private fun Map<String, String>.comparable() =
        mapValues { (name, csv) ->
            val rows = splitCsvRecords(csv)
            val withoutFriendId = if (name.startsWith("friend")) rows.map { it.substringAfter(',') } else rows
            withoutFriendId.map(::withNamesForParticipants).toSet()
        }

    /** The ID of a participant follows the ID of the person, which is new on every phone. */
    private fun withNamesForParticipants(row: String) =
        PARTICIPANT.findAll(row).fold(row) { text, found -> text.replace(found.groupValues[1], found.groupValues[2]) }

    private companion object {
        val PARTICIPANT = Regex("\"\"id\"\":\"\"(.+?)\"\",\"\"name\"\":\"\"(.+?)\"\"")
    }

    // C16
    @Test
    fun aFullBackupBringsEveryKindBackToAnEmptyPhone() =
        runTest {
            val old = FullPhone().apply { fill() }
            val files = old.export()
            val new = FullPhone().apply { storage.seedDefaultCategories() }

            val summary = new.import(files)

            assertEquals(0, summary.skippedCount)
            val back = new.export()
            files.comparable().forEach { (name, rows) -> assertEquals(rows, back.comparable()[name], name) }
            assertEquals(files.keys, back.keys)
        }

    @Test
    fun everyFileOfABackupIsReadByTheImport() =
        runTest {
            val files = FullPhone().apply { fill() }.export()
            assertEquals(emptySet(), files.keys - BackupEntries.GROUPED)
        }

    @Test
    fun thePreviewCountsEveryKind() =
        runTest {
            val phone = FullPhone().apply { fill() }
            val contents = value(phone.storage.importExportRepository.previewBackup(phone.export()))
            // lunch, on-trip, and the expenses of the loan and of the split
            val expected =
                BackupContents(
                    expenses = 4,
                    repeatingBills = 1,
                    plans = 1,
                    loans = 2,
                    sharedCosts = 2,
                    friends = 3,
                    categories = 1,
                    hasSettings = true,
                )
            assertEquals(expected, contents)
            assertEquals(14, contents.entries)
        }

    @Test
    fun theResultCountsWhatThePreviewPromised() =
        runTest {
            val files = FullPhone().apply { fill() }.export()
            val new = FullPhone()
            val promised = value(new.storage.importExportRepository.previewBackup(files)).entries
            assertEquals(promised, new.import(files).importedCount)
        }

    // C17
    @Test
    fun aBackupWithLoansOnlyIsImported() =
        runTest {
            val loans = FullPhone().apply { fill() }.export().filterKeys { it == "debts.csv" }
            val new = FullPhone()
            val contents = value(new.storage.importExportRepository.previewBackup(loans))
            assertEquals(2, contents.entries)
            assertEquals(2, new.import(loans).importedCount)
            assertEquals(2, value(new.storage.loanRepository.getAll()).size)
        }

    // C18
    @Test
    fun aBackupOfAnEarlierVersionHasNoSettings() =
        runTest {
            val older = FullPhone().apply { fill() }.export() - BackupEntries.SETTINGS_AND_PROFILE
            val new = FullPhone()
            assertEquals(false, value(new.storage.importExportRepository.previewBackup(older)).hasSettings)
            new.import(older)
            assertEquals(
                "USD",
                new.storage.appMetaStore
                    .read()
                    .homeCurrencyCode,
            )
        }

    // C19
    @Test
    fun settingsAndProfileStayWhenTheUserLeavesThemOut() =
        runTest {
            val files = FullPhone().apply { fill() }.export()
            val new = FullPhone()
            value(new.storage.profileRepository.saveProfile("Kai", ProfilePicture.Avatar(2)))
            val before = new.storage.appMetaStore.update { it.copy(monthlyBudgetCents = 5, homeCurrencyCode = "JPY") }

            new.import(files, withSettings = false)

            assertEquals(before, new.storage.appMetaStore.read())
            assertEquals("Kai", value(new.storage.profileRepository.getDisplayName()))
            assertEquals(
                ProfilePicture.Avatar(2),
                new.storage.profileRepository
                    .observePicture()
                    .first(),
            )
        }

    @Test
    fun settingsAndProfileComeBack() =
        runTest {
            val files = FullPhone().apply { fill() }.export()
            val new = FullPhone()
            new.import(files)

            val settings = new.storage.appMetaStore.read()
            assertEquals("THB", settings.homeCurrencyCode)
            assertEquals(150_000L, settings.monthlyBudgetCents)
            assertEquals("monday" to 25L, settings.weekStartsOn to settings.monthStartsOn)
            assertEquals(700L, settings.taxBasisPoints)
            assertEquals("pets", settings.defaultCategoryId)
            assertEquals("Maya", value(new.storage.profileRepository.getDisplayName()))
            val picture =
                assertIs<ProfilePicture.Photo>(
                    new.storage.profileRepository
                        .observePicture()
                        .first(),
                )
            assertContentEquals(byteArrayOf(1, 2, 3), picture.jpeg)
        }

    @Test
    fun aPlanWhoseNameIsTakenGetsANumberInsteadOfBeingLost() =
        runTest {
            val files = FullPhone().apply { fill() }.export()
            val new = FullPhone()
            value(new.storage.planRepository.upsert(new.plan(PlanId("other"), "bali")))

            assertEquals(0, new.import(files).skippedCount)

            val plans = value(new.storage.planRepository.getAll()).associate { it.id.value to it.name }
            assertEquals(mapOf("other" to "bali", "bali" to "Bali (2)"), plans)
        }

    @Test
    fun aJsonFileOfExpensesIsCountedAndImported() =
        runTest {
            val old = FullPhone().apply { fill() }
            val json = value(old.storage.importExportRepository.exportAll(ExportFormat.JSON))
            val files = mapOf(BackupEntries.EXPENSES_JSON to json)
            val new = FullPhone()
            assertEquals(4, value(new.storage.importExportRepository.previewBackup(files)).expenses)
            assertEquals(4, new.import(files).importedCount)
            assertTrue(value(new.storage.financeRecordRepository.getAll()).size == 4)
        }
}
