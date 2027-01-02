package com.arduia.expense.feature.importexport

import com.arduia.expense.data.BackupComparison
import com.arduia.expense.data.BackupContents
import com.arduia.expense.data.BackupEntries
import com.arduia.expense.data.ImportExportRepository
import com.arduia.expense.data.RestoreSummary
import com.arduia.expense.data.Result
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal val NEW = BackupContents(expenses = 380, loans = 30, hasSettings = true)
internal val HERE = BackupContents(expenses = 40)

internal class FakeImportExportRepository(
    var exportGroupedResult: Result<Map<String, String>> = Result.Success(mapOf("expenses.csv" to "exported")),
) : ImportExportRepository {
    var comparison: Result<BackupComparison> = Result.Success(BackupComparison(NEW, HERE, BackupContents()))
    var restored: Result<RestoreSummary> = Result.Success(RestoreSummary(NEW, HERE, withSettings = false))
    val restores = mutableListOf<Pair<Map<String, String>, Boolean>>()
    var hold: CompletableDeferred<Unit>? = null

    override suspend fun exportGrouped(): Result<Map<String, String>> = exportGroupedResult

    override suspend fun compare(files: Map<String, String>): Result<BackupComparison> {
        hold?.await()
        return comparison
    }

    override suspend fun restore(
        files: Map<String, String>,
        withSettings: Boolean,
    ): Result<RestoreSummary> {
        restores += files to withSettings
        hold?.await()
        return restored
    }
}

class ExportGroupedDataUseCaseTest {
    // C19, C20, C38: the secret key leaves the phone only behind a password
    @Test
    fun theAccountIsOnlyInABackupWithAPassword() =
        runTest {
            val export = ExportGroupedDataUseCase(FakeImportExportRepository(Result.Success(emptyMap())), FakeAccountBackup("secret"))
            assertEquals(Result.Success(emptyMap<String, String>()), export())
            assertEquals(Result.Success(emptyMap<String, String>()), export(" "))
            assertEquals(Result.Success(mapOf(BackupEntries.ACCOUNT to "secret")), export("1234"))
        }

    // REQ-PRD-6 C29: so do the addresses and keys of what is shared
    @Test
    fun theKeysOfWhatIsSharedAreOnlyInABackupWithAPassword() =
        runTest {
            val files = BackupEntries.ONLY_LOCKED.associateWith { "id" } + (BackupEntries.RECEIVED_COSTS to "id")
            val export = ExportGroupedDataUseCase(FakeImportExportRepository(Result.Success(files)))
            assertEquals(Result.Success(mapOf(BackupEntries.RECEIVED_COSTS to "id")), export())
            assertEquals(Result.Success(files), export("1234"))
        }

    @Test
    fun invoke_delegatesToRepository() =
        runTest {
            val files = Result.Success(mapOf("expenses.csv" to "a", "events.csv" to "b"))
            assertEquals(files, ExportGroupedDataUseCase(FakeImportExportRepository(files))())
        }
}
