package com.arduia.expense.feature.history

import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.RecordChangeSignal
import com.arduia.expense.data.RecordPageCursor
import com.arduia.expense.data.RecordPageFilter
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private fun sampleRecord(
    id: String = "r1",
    note: String? = "lunch",
) = FinanceRecord(
    id = RecordId(id),
    money = Money(Amount(1000), CurrencyCode("USD")),
    homeCurrencyMoney = Money(Amount(1000), CurrencyCode("USD")),
    categoryId = CategoryId("food"),
    type = RecordType.EXPENSE,
    note = note,
    recordedAtEpochMillis = 1_000L,
)

private class FakeFinanceRecordRepository(
    private val records: MutableMap<String, FinanceRecord> = mutableMapOf(),
) : FinanceRecordRepository {
    var deletedId: RecordId? = null
    var lastUpsert: FinanceRecord? = null
    var fails = false

    fun put(record: FinanceRecord) {
        records[record.id.value] = record
    }

    override suspend fun getAll(): Result<List<FinanceRecord>> = Result.Success(records.values.toList())

    override suspend fun getById(id: RecordId): Result<FinanceRecord?> = Result.Success(records[id.value])

    override suspend fun upsert(record: FinanceRecord): Result<Unit> {
        if (fails) return Result.Error("locked")
        lastUpsert = record
        records[record.id.value] = record
        return Result.Success(Unit)
    }

    override suspend fun delete(id: RecordId): Result<Unit> {
        if (fails) return Result.Error("locked")
        deletedId = id
        records.remove(id.value)
        return Result.Success(Unit)
    }

    override fun observeAll() = MutableStateFlow<List<FinanceRecord>>(emptyList()).asStateFlow()

    override suspend fun verifyIntegrity(id: RecordId): Result<Boolean> = Result.Success(true)

    override suspend fun getRecordsPage(
        filter: RecordPageFilter,
        cursor: RecordPageCursor?,
        limit: Int,
    ): Result<List<FinanceRecord>> = Result.Success(records.values.toList().take(limit))

    override suspend fun existsByCategory(categoryId: CategoryId): Result<Boolean> =
        Result.Success(records.values.any { it.categoryId == categoryId })

    override fun observeChangeSignal() = MutableStateFlow(RecordChangeSignal(records.size.toLong(), 0L)).asStateFlow()
}

class DeleteRecordUseCaseTest {
    @Test
    fun invoke_deletesRecordById() =
        runTest {
            val repo = FakeFinanceRecordRepository().apply { put(sampleRecord("r1")) }
            val useCase = DeleteRecordUseCase(repo)

            useCase("r1")

            assertEquals(RecordId("r1"), repo.deletedId)
        }

    // REQ-HIS-3 C15
    @Test
    fun invoke_reportsWhetherTheRecordWasDeleted() =
        runTest {
            val repo = FakeFinanceRecordRepository().apply { put(sampleRecord("r1")) }
            val useCase = DeleteRecordUseCase(repo)

            repo.fails = true
            assertTrue(useCase("r1") is Result.Error)
            repo.fails = false
            assertTrue(useCase("r1") is Result.Success)
        }
}

class UpdateRecordNoteUseCaseTest {
    @Test
    fun invoke_updatesNoteLeavingOtherFieldsUntouched() =
        runTest {
            val repo = FakeFinanceRecordRepository().apply { put(sampleRecord("r1", note = "old")) }
            val useCase = UpdateRecordNoteUseCase(repo)

            useCase("r1", "new note")

            assertEquals("new note", repo.lastUpsert?.note)
            assertEquals(CategoryId("food"), repo.lastUpsert?.categoryId)
        }

    @Test
    fun invoke_blankNoteIsStoredAsNull() =
        runTest {
            val repo = FakeFinanceRecordRepository().apply { put(sampleRecord("r1", note = "old")) }
            val useCase = UpdateRecordNoteUseCase(repo)

            useCase("r1", "   ")

            assertNull(repo.lastUpsert?.note)
        }

    @Test
    fun invoke_reportsWhetherTheNoteWasSaved() =
        runTest {
            val repo = FakeFinanceRecordRepository().apply { put(sampleRecord("r1", note = "old")) }
            val useCase = UpdateRecordNoteUseCase(repo)

            repo.fails = true
            assertTrue(useCase("r1", "new") is Result.Error)
            repo.fails = false
            assertTrue(useCase("r1", "new") is Result.Success)
        }

    @Test
    fun invoke_ofAMissingRecordSavesNothingAndSaysSo() =
        runTest {
            val repo = FakeFinanceRecordRepository()
            val useCase = UpdateRecordNoteUseCase(repo)

            assertTrue(useCase("missing", "note") is Result.Error)
            assertEquals(null, repo.lastUpsert)
        }
}
