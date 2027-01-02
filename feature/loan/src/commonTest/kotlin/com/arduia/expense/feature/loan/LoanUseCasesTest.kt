package com.arduia.expense.feature.loan

import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.LoanRepository
import com.arduia.expense.data.RecordChangeSignal
import com.arduia.expense.data.RecordPageCursor
import com.arduia.expense.data.RecordPageFilter
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.domain.LoanId
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.RecordType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private fun sampleRecord(
    id: String,
    link: RecordLink,
) = FinanceRecord(
    id = RecordId(id),
    money = Money(Amount(1000), CurrencyCode("USD")),
    homeCurrencyMoney = Money(Amount(1000), CurrencyCode("USD")),
    categoryId = CategoryId("food"),
    type = RecordType.EXPENSE,
    note = null,
    recordedAtEpochMillis = 0L,
    link = link,
)

private class FakeFinanceRecordRepository(
    private val records: MutableMap<String, FinanceRecord> = mutableMapOf(),
) : FinanceRecordRepository {
    override suspend fun getAll(): Result<List<FinanceRecord>> = Result.Success(records.values.toList())

    override suspend fun getById(id: RecordId): Result<FinanceRecord?> = Result.Success(records[id.value])

    override suspend fun upsert(record: FinanceRecord): Result<Unit> {
        records[record.id.value] = record
        return Result.Success(Unit)
    }

    override suspend fun delete(id: RecordId): Result<Unit> {
        records.remove(id.value)
        return Result.Success(Unit)
    }

    override fun observeAll() = MutableStateFlow(records.values.toList()).asStateFlow()

    override suspend fun getRecordsPage(
        filter: RecordPageFilter,
        cursor: RecordPageCursor?,
        limit: Int,
    ): Result<List<FinanceRecord>> = Result.Success(records.values.toList().take(limit))

    override suspend fun existsByCategory(categoryId: CategoryId): Result<Boolean> =
        Result.Success(records.values.any { it.categoryId == categoryId })

    override fun observeChangeSignal() = MutableStateFlow(RecordChangeSignal(records.size.toLong(), 0L)).asStateFlow()
}

private fun sampleLoan(
    id: String = "d1",
    personName: String = "Alex",
    amountCents: Long = 20_00,
    direction: LoanDirection = LoanDirection.OWED_TO_ME,
    isSettled: Boolean = false,
    recordAsTransaction: Boolean = false,
) = Loan(
    id = LoanId(id),
    personName = personName,
    money = Money(Amount(amountCents), CurrencyCode("USD")),
    direction = direction,
    isSettled = isSettled,
    recordAsTransaction = recordAsTransaction,
)

private class FakeLoanRepository(
    private val records: MutableMap<String, Loan> = mutableMapOf(),
) : LoanRepository {
    var deletedId: LoanId? = null
    var lastUpsert: Loan? = null

    fun put(loan: Loan) {
        records[loan.id.value] = loan
    }

    override suspend fun getAll(): Result<List<Loan>> = Result.Success(records.values.toList())

    override suspend fun getById(id: LoanId): Result<Loan?> = Result.Success(records[id.value])

    override suspend fun upsert(loan: Loan): Result<Unit> {
        lastUpsert = loan
        records[loan.id.value] = loan
        return Result.Success(Unit)
    }

    override suspend fun delete(id: LoanId): Result<Unit> {
        deletedId = id
        records.remove(id.value)
        return Result.Success(Unit)
    }

    override suspend fun findByPersonName(personName: String): Result<List<Loan>> =
        Result.Success(records.values.filter { it.personName == personName })

    override fun observeAll() = MutableStateFlow(records.values.toList()).asStateFlow()
}

// REQ-PRD-5 R25: a loan belongs to the chosen one of two friends called Ken.
class LoanOfSameNameTest {
    private val other = PersonKey.tagged("Ken", PersonKey.ofAccount("Ken", "abcd2345"))

    @Test
    fun aNewLoanKeepsTheChosenFriendAndShowsOnlyTheName() =
        runTest {
            val repo = FakeLoanRepository()

            CreateLoanUseCase(repo, nowEpochMillis = { 1_000L })(other, "20", LoanDirection.OWED_TO_ME)

            assertEquals("Ken", repo.lastUpsert?.personName)
            assertEquals(PersonKey.of(other), repo.lastUpsert?.personKey)
            assertEquals("ken-1000", repo.lastUpsert?.id?.value)
        }

    @Test
    fun editingCanMoveTheLoanToTheOtherKen() =
        runTest {
            val repo = FakeLoanRepository()
            CreateLoanUseCase(repo, nowEpochMillis = { 1_000L })(other, "20", LoanDirection.OWED_TO_ME)

            UpdateLoanUseCase(repo)(repo.lastUpsert!!, "Ken", "20", null)

            assertEquals("ken", repo.lastUpsert?.personKey)
        }
}

class CreateLoanUseCaseTest {
    @Test
    fun invoke_createsLoanWithParsedAmountAndDirection() =
        runTest {
            val repo = FakeLoanRepository()
            val useCase = CreateLoanUseCase(repo, nowEpochMillis = { 1_000L })

            val result = useCase("Alex", "12.50", LoanDirection.OWED_TO_ME)

            assertTrue(result)
            assertEquals(
                1250L,
                repo.lastUpsert
                    ?.money
                    ?.amount
                    ?.valueInCents,
            )
            assertEquals(LoanDirection.OWED_TO_ME, repo.lastUpsert?.direction)
            assertEquals("alex-1000", repo.lastUpsert?.id?.value)
        }

    @Test
    fun invoke_returnsFalseForUnparsableAmount() =
        runTest {
            val repo = FakeLoanRepository()
            val useCase = CreateLoanUseCase(repo, nowEpochMillis = { 1_000L })

            val result = useCase("Alex", "not-a-number", LoanDirection.OWED_TO_ME)

            assertFalse(result)
            assertEquals(null, repo.lastUpsert)
        }

    @Test
    fun invoke_returnsFalseForZeroAmount() =
        runTest {
            val repo = FakeLoanRepository()
            val useCase = CreateLoanUseCase(repo, nowEpochMillis = { 1_000L })

            val result = useCase("Alex", "0", LoanDirection.OWED_TO_ME)

            assertFalse(result)
            assertEquals(null, repo.lastUpsert)
        }

    @Test
    fun invoke_persistsTheOptionalNoteAndBlanksToNull() =
        runTest {
            val repo = FakeLoanRepository()
            val useCase = CreateLoanUseCase(repo, nowEpochMillis = { 1_000L })

            useCase("Alex", "12.50", LoanDirection.OWED_TO_ME, note = "Dinner split")
            assertEquals("Dinner split", repo.lastUpsert?.note)

            useCase("Alex", "12.50", LoanDirection.OWED_TO_ME, note = "   ")
            assertEquals(null, repo.lastUpsert?.note)
        }

    @Test
    fun invoke_defaultsRecordAsTransactionToFalse() =
        runTest {
            val repo = FakeLoanRepository()
            val useCase = CreateLoanUseCase(repo, nowEpochMillis = { 1_000L })

            useCase("Alex", "12.50", LoanDirection.OWED_TO_ME)

            assertFalse(repo.lastUpsert?.recordAsTransaction ?: true)
        }

    @Test
    fun invoke_passesRecordAsTransactionThrough() =
        runTest {
            val repo = FakeLoanRepository()
            val useCase = CreateLoanUseCase(repo, nowEpochMillis = { 1_000L })

            useCase("Alex", "12.50", LoanDirection.OWED_TO_ME, recordAsTransaction = true)

            assertTrue(repo.lastUpsert?.recordAsTransaction ?: false)
        }

    @Test
    fun invoke_stampsRecordedAtFromNowEpochMillis() =
        runTest {
            val repo = FakeLoanRepository()
            val useCase = CreateLoanUseCase(repo, nowEpochMillis = { 5_000L })

            useCase("Alex", "12.50", LoanDirection.OWED_TO_ME)

            assertEquals(5_000L, repo.lastUpsert?.recordedAtEpochMillis)
        }
}

class UpdateLoanUseCaseTest {
    @Test
    fun invoke_updatesPersonAmountAndDuePreservingIdAndDirection() =
        runTest {
            val repo = FakeLoanRepository()
            val useCase = UpdateLoanUseCase(repo)
            val existing = sampleLoan("d1", personName = "Alex", amountCents = 20_00, direction = LoanDirection.I_OWE)

            val result = useCase(existing, "Alexandra", "35.00", 5_000L)

            assertTrue(result)
            val updated = repo.lastUpsert
            assertEquals(LoanId("d1"), updated?.id)
            assertEquals("Alexandra", updated?.personName)
            assertEquals(3500L, updated?.money?.amount?.valueInCents)
            assertEquals(LoanDirection.I_OWE, updated?.direction)
            assertEquals(5_000L, updated?.dueEpochMillis)
        }

    @Test
    fun invoke_defaultsRecordAsTransactionToTheExistingValue() =
        runTest {
            val repo = FakeLoanRepository()
            val useCase = UpdateLoanUseCase(repo)
            val existing = sampleLoan("d1", recordAsTransaction = true)

            useCase(existing, "Alex", "35.00", null)

            assertTrue(repo.lastUpsert?.recordAsTransaction ?: false)
        }

    @Test
    fun invoke_canToggleRecordAsTransactionOff() =
        runTest {
            val repo = FakeLoanRepository()
            val useCase = UpdateLoanUseCase(repo)
            val existing = sampleLoan("d1", recordAsTransaction = true)

            useCase(existing, "Alex", "35.00", null, recordAsTransaction = false)

            assertFalse(repo.lastUpsert?.recordAsTransaction ?: true)
        }

    @Test
    fun invoke_returnsFalseForZeroAmount() =
        runTest {
            val repo = FakeLoanRepository()
            val useCase = UpdateLoanUseCase(repo)
            val existing = sampleLoan("d1")

            val result = useCase(existing, "Alex", "0", null)

            assertFalse(result)
            assertEquals(null, repo.lastUpsert)
        }
}

class DeleteLoanUseCaseTest {
    @Test
    fun invoke_deletesLoanById() =
        runTest {
            val repo = FakeLoanRepository().apply { put(sampleLoan("d1")) }
            val useCase = DeleteLoanUseCase(repo, FakeFinanceRecordRepository())

            useCase("d1")

            assertEquals(LoanId("d1"), repo.deletedId)
        }

    @Test
    fun invoke_clearsTheLinkOnAnyExpenseTaggedToTheDeletedLoan() =
        runTest {
            val repo = FakeLoanRepository().apply { put(sampleLoan("d1")) }
            val financeRecordRepo =
                FakeFinanceRecordRepository(
                    mutableMapOf(
                        "r1" to sampleRecord("r1", RecordLink.ToLoan(LoanId("d1"))),
                        "r2" to sampleRecord("r2", RecordLink.ToLoan(LoanId("other"))),
                    ),
                )
            val useCase = DeleteLoanUseCase(repo, financeRecordRepo)

            useCase("d1")

            assertEquals(RecordLink.None, (financeRecordRepo.getAll() as Result.Success).data.first { it.id.value == "r1" }.link)
            assertEquals(
                RecordLink.ToLoan(LoanId("other")),
                (financeRecordRepo.getAll() as Result.Success).data.first { it.id.value == "r2" }.link,
            )
        }
}

class SettleLoanUseCaseTest {
    @Test
    fun invoke_marksLoanAsSettled() =
        runTest {
            val repo = FakeLoanRepository()
            val useCase = SettleLoanUseCase(repo)
            val loan = sampleLoan("d1", isSettled = false)

            useCase(loan)

            assertEquals(true, repo.lastUpsert?.isSettled)
            assertEquals(LoanId("d1"), repo.lastUpsert?.id)
        }
}

class AggregateLoansUseCaseTest {
    private val useCase = AggregateLoansUseCase()

    @Test
    fun invoke_filtersByDirectionAndSplitsActiveSettled() {
        val loans =
            listOf(
                sampleLoan("d1", amountCents = 10_00, direction = LoanDirection.OWED_TO_ME, isSettled = false),
                sampleLoan("d2", amountCents = 20_00, direction = LoanDirection.OWED_TO_ME, isSettled = true),
                sampleLoan("d3", amountCents = 30_00, direction = LoanDirection.I_OWE, isSettled = false),
            )

        val aggregate = useCase(loans, LoanDirection.OWED_TO_ME)

        assertEquals(1000L, aggregate.netCents)
        assertEquals(listOf(LoanId("d1")), aggregate.active.map { it.id })
        assertEquals(listOf(LoanId("d2")), aggregate.settled.map { it.id })
    }

    @Test
    fun invoke_sumsOnlyActiveLoansForNetCents() {
        val loans =
            listOf(
                sampleLoan("d1", amountCents = 10_00, isSettled = false),
                sampleLoan("d2", amountCents = 99_00, isSettled = true),
            )

        val aggregate = useCase(loans, LoanDirection.OWED_TO_ME)

        assertEquals(1000L, aggregate.netCents)
    }
}

class CheckLoanConflictUseCaseTest {
    @Test
    fun invoke_returnsTrueWhenPersonHasActiveRecordOnOppositeSide() =
        runTest {
            val repo =
                FakeLoanRepository().apply {
                    put(sampleLoan("d1", personName = "Alex", direction = LoanDirection.I_OWE, isSettled = false))
                }
            val useCase = CheckLoanConflictUseCase(repo)

            val result = useCase("Alex", LoanDirection.OWED_TO_ME)

            assertTrue(result)
        }

    @Test
    fun invoke_returnsFalseWhenOppositeSideRecordIsSettled() =
        runTest {
            val repo =
                FakeLoanRepository().apply {
                    put(sampleLoan("d1", personName = "Alex", direction = LoanDirection.I_OWE, isSettled = true))
                }
            val useCase = CheckLoanConflictUseCase(repo)

            val result = useCase("Alex", LoanDirection.OWED_TO_ME)

            assertFalse(result)
        }

    @Test
    fun invoke_returnsFalseWhenNoMatchingPerson() =
        runTest {
            val repo = FakeLoanRepository()
            val useCase = CheckLoanConflictUseCase(repo)

            val result = useCase("Alex", LoanDirection.OWED_TO_ME)

            assertFalse(result)
        }
}
