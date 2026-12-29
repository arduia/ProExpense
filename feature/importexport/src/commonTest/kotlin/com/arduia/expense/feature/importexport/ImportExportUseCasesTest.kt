package com.arduia.expense.feature.importexport

import com.arduia.expense.data.ExportFormat
import com.arduia.expense.data.ImportExportRepository
import com.arduia.expense.data.Result
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

internal class FakeImportExportRepository(
    var exportResult: Result<String> = Result.Success("exported"),
    var exportGroupedResult: Result<Map<String, String>> = Result.Success(mapOf("expenses.csv" to "exported")),
) : ImportExportRepository {
    var lastExportFormat: ExportFormat? = null

    override suspend fun exportAll(format: ExportFormat): Result<String> {
        lastExportFormat = format
        return exportResult
    }

    override suspend fun exportGrouped(): Result<Map<String, String>> = exportGroupedResult

    override suspend fun previewBackup(files: Map<String, String>) = error("not used")

    override suspend fun importBackup(
        files: Map<String, String>,
        withSettings: Boolean,
    ) = error("not used")

    override suspend fun importPeopleData(files: Map<String, String>) = error("not used")

    override suspend fun importFrom(
        content: String,
        format: ExportFormat,
    ) = error("not used")

    override suspend fun previewImport(
        content: String,
        format: ExportFormat,
    ) = error("not used")
}

class ExportDataUseCaseTest {
    @Test
    fun invoke_delegatesToRepositoryWithFormat() =
        runTest {
            val repo = FakeImportExportRepository()
            val useCase = ExportDataUseCase(repo)

            val result = useCase(ExportFormat.JSON)

            assertIs<Result.Success<String>>(result)
            assertEquals(ExportFormat.JSON, repo.lastExportFormat)
        }
}

class ExportGroupedDataUseCaseTest {
    @Test
    fun invoke_delegatesToRepository() =
        runTest {
            val repo =
                FakeImportExportRepository(
                    exportGroupedResult = Result.Success(mapOf("expenses.csv" to "a", "events.csv" to "b")),
                )
            val useCase = ExportGroupedDataUseCase(repo)

            val result = useCase()

            assertIs<Result.Success<Map<String, String>>>(result)
            assertEquals(mapOf("expenses.csv" to "a", "events.csv" to "b"), result.data)
        }
}
