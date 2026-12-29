package com.arduia.expense.feature.importexport

import com.arduia.expense.data.BackupContents
import com.arduia.expense.data.BackupEntries
import com.arduia.expense.data.ExportFormat
import com.arduia.expense.data.ImportExportRepository
import com.arduia.expense.data.ImportSummary
import com.arduia.expense.data.Result
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import java.io.File
import java.io.IOException
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private class FakeBackups(
    var contents: Result<BackupContents> = Result.Success(BackupContents(expenses = 2, loans = 1, hasSettings = true)),
) : ImportExportRepository {
    val previewed = mutableListOf<Map<String, String>>()
    val imported = mutableListOf<Pair<Map<String, String>, Boolean>>()
    var hold: CompletableDeferred<Unit>? = null
    var importResult: Result<ImportSummary> = Result.Success(ImportSummary(3, 0))

    override suspend fun exportAll(format: ExportFormat) = error("not used")

    override suspend fun exportGrouped() = error("not used")

    override suspend fun importPeopleData(files: Map<String, String>) = error("not used")

    override suspend fun importFrom(
        content: String,
        format: ExportFormat,
    ) = error("not used")

    override suspend fun previewImport(
        content: String,
        format: ExportFormat,
    ) = error("not used")

    override suspend fun previewBackup(files: Map<String, String>): Result<BackupContents> {
        previewed += files
        hold?.await()
        return contents
    }

    override suspend fun importBackup(
        files: Map<String, String>,
        withSettings: Boolean,
    ): Result<ImportSummary> {
        imported += files to withSettings
        hold?.await()
        return importResult
    }
}

/** REQ-MORE-5 R17, R18: what the import screen shows between choosing a file and the result. */
class ImportControllerTest {
    private val folder = File(System.getProperty("java.io.tmpdir"), "import-test-${System.nanoTime()}")
    private val files = mapOf(BackupEntries.EXPENSES to "id\n\"r1\"", BackupEntries.SETTINGS to "id,value\n")
    private val backups = FakeBackups()

    @AfterTest
    fun cleanup() {
        folder.deleteRecursively()
    }

    private fun TestScope.controller() =
        UnconfinedTestDispatcher(testScheduler).let { dispatcher ->
            ImportController(this, PreviewBackupUseCase(backups), ImportBackupUseCase(backups), dispatcher)
        }

    private fun zip(
        password: String? = null,
        content: Map<String, String> = files,
    ) = ExportFileWriter.writeZipTo(folder, content, "backup.zip", password)

    private fun TestScope.recorded(
        controller: ImportController,
        block: () -> Unit,
    ): List<ImportUiState> {
        val seen = mutableListOf<ImportUiState>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) { controller.state.toList(seen) }
        block()
        advanceUntilIdle()
        job.cancel()
        return seen
    }

    // State table: Import — "an error before the reading ended" is never shown.
    @Test
    fun choosingAFile_showsReading_thenWhatIsInIt() =
        runTest {
            val controller = controller()
            backups.hold = CompletableDeferred()
            val seen =
                recorded(controller) {
                    controller.choose("backup.zip") { zip().inputStream() }
                    advanceUntilIdle()
                    assertTrue(controller.state.value.isReading)
                    backups.hold?.complete(Unit)
                }

            assertTrue(seen.none { it.isUnreadable || it.needsPassword })
            assertTrue(seen.none { it.isReading && it.canImport })
            assertEquals(4, seen.last().contents?.let { it.entries + 1 })
            assertEquals(files, backups.previewed.single())
        }

    @Test
    fun choosingAnotherFile_neverShowsTheFirstOnesContents() =
        runTest {
            val controller = controller()
            controller.choose("backup.zip") { zip().inputStream() }
            advanceUntilIdle()

            val seen = recorded(controller) { controller.choose("notes.zip") { "text".byteInputStream() } }.drop(1)

            assertTrue(seen.none { it.contents != null })
            assertTrue(seen.dropLast(1).none { it.isUnreadable })
            assertTrue(seen.last().isUnreadable)
        }

    @Test
    fun aFileThatCannotBeOpened_isUnreadable() =
        runTest {
            val controller = controller()
            controller.choose("backup.zip") { throw IOException("gone") }
            advanceUntilIdle()
            assertTrue(controller.state.value.isUnreadable)
            assertFalse(controller.state.value.canImport)
        }

    // C16
    @Test
    fun aPassword_isAskedFor_andForgottenWhenItOpenedTheFile() =
        runTest {
            val controller = controller()
            controller.choose("backup.zip") { zip("s3cret").inputStream() }
            advanceUntilIdle()
            assertTrue(controller.state.value.needsPassword)
            assertFalse(controller.state.value.isPasswordWrong)

            controller.setPassword("nope")
            controller.unlock()
            advanceUntilIdle()
            assertTrue(controller.state.value.isPasswordWrong)

            controller.setPassword("s3cret")
            controller.unlock()
            advanceUntilIdle()
            val opened = controller.state.value
            assertTrue(opened.isUnlocked && opened.canImport)
            assertEquals("", opened.password)
        }

    // C19
    @Test
    fun theSwitch_decidesWhetherSettingsComeBack() =
        runTest {
            val controller = controller()
            controller.choose("backup.zip") { zip().inputStream() }
            advanceUntilIdle()
            assertTrue(controller.state.value.withSettings)

            controller.setWithSettings(false)
            controller.import()
            advanceUntilIdle()

            assertEquals(listOf(files to false), backups.imported)
        }

    // C18
    @Test
    fun aFileFromAnEarlierVersion_bringsNoSettings() =
        runTest {
            backups.contents = Result.Success(BackupContents(expenses = 2))
            val controller = controller()
            controller.choose("expenses.csv") { "id\n\"r1\"".byteInputStream() }
            advanceUntilIdle()
            controller.import()
            advanceUntilIdle()

            assertEquals(mapOf(BackupEntries.EXPENSES to "id\n\"r1\"") to false, backups.imported.single())
        }

    @Test
    fun aJsonFile_isReadAsExpenses() =
        runTest {
            val controller = controller()
            controller.choose("expenses.json") { "[]".byteInputStream() }
            advanceUntilIdle()
            assertEquals(mapOf(BackupEntries.EXPENSES_JSON to "[]"), backups.previewed.single())
        }

    @Test
    fun importing_showsTheResultOnce() =
        runTest {
            val controller = controller()
            controller.choose("backup.zip") { zip().inputStream() }
            advanceUntilIdle()

            val seen =
                recorded(controller) {
                    controller.import()
                    controller.import()
                }

            assertEquals(1, backups.imported.size)
            assertTrue(seen.none { it.isImporting && it.summary != null })
            assertEquals(ImportSummary(3, 0), seen.last().summary)
            assertFalse(seen.last().canImport)
        }

    // Nothing in it that this app knows: said, not shown as an empty list.
    @Test
    fun aBackupWithoutEntries_isUnreadable() =
        runTest {
            backups.contents = Result.Success(BackupContents())
            val controller = controller()
            controller.choose("expenses.csv") { "id".byteInputStream() }
            advanceUntilIdle()
            assertTrue(controller.state.value.isUnreadable)
        }

    @Test
    fun aBackupFromANewerApp_isRefused() =
        runTest {
            val controller = controller()
            val newer = files + (ImportZipReader.FORMAT_ENTRY to "{\"version\":99}")
            controller.choose("backup.zip") { zip(content = newer).inputStream() }
            advanceUntilIdle()
            assertTrue(controller.state.value.isNewerVersion)
            assertFalse(controller.state.value.isUnreadable)
        }
}
