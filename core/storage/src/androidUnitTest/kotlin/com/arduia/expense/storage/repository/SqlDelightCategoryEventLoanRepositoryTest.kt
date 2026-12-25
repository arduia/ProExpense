package com.arduia.expense.storage.repository

import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.Category
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.domain.LoanId
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.toCode
import com.arduia.expense.storage.db.ProExpenseDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

private fun loanRepo(database: ProExpenseDatabase): SqlDelightLoanRepository {
    val financeRecordRepository =
        SqlDelightFinanceRecordRepository(
            queries = database.financeRecordQueries,
            tombstoneQueries = database.financeRecordTombstoneQueries,
            dispatcher = Dispatchers.Unconfined,
        )
    return SqlDelightLoanRepository(database.debtQueries, financeRecordRepository, Dispatchers.Unconfined)
}

class SqlDelightCategoryEventLoanRepositoryTest {
    private val home = CurrencyCode("USD")

    @Test
    fun category_upsertGetDelete() =
        runTest {
            val repo = SqlDelightCategoryRepository(inMemoryDatabase().categoryQueries, Dispatchers.Unconfined)
            repo.upsert(Category(CategoryId("custom-1"), "Pets", isCustom = true))

            val all = repo.getAll()
            assertTrue(all is Result.Success)
            assertEquals(1, all.data.size)
            assertEquals("Pets", all.data.single().name)
            assertTrue(all.data.single().isCustom)

            repo.delete(CategoryId("custom-1"))
            val afterDelete = repo.getAll()
            assertTrue(afterDelete is Result.Success)
            assertTrue(afterDelete.data.isEmpty())
        }

    @Test
    fun category_upsert_defaultsTypeToExpense() =
        runTest {
            val repo = SqlDelightCategoryRepository(inMemoryDatabase().categoryQueries, Dispatchers.Unconfined)
            repo.upsert(Category(CategoryId("food"), "Food"))

            val all = repo.getAll()
            assertTrue(all is Result.Success)
            assertEquals(RecordType.EXPENSE, all.data.single().type)
        }

    @Test
    fun category_upsert_roundTripsIncomeType() =
        runTest {
            val repo = SqlDelightCategoryRepository(inMemoryDatabase().categoryQueries, Dispatchers.Unconfined)
            repo.upsert(Category(CategoryId("salary"), "Salary", type = RecordType.INCOME))

            val all = repo.getAll()
            assertTrue(all is Result.Success)
            assertEquals(RecordType.INCOME, all.data.single().type)
        }

    @Test
    fun category_upsert_roundTripsColorId() =
        runTest {
            val repo = SqlDelightCategoryRepository(inMemoryDatabase().categoryQueries, Dispatchers.Unconfined)
            repo.upsert(Category(CategoryId("custom-1"), "Gym", isCustom = true, colorId = "shopping"))

            val all = repo.getAll()
            assertTrue(all is Result.Success)
            assertEquals("shopping", all.data.single().colorId)
        }

    @Test
    fun category_reorder_persistsSortOrder() =
        runTest {
            val repo = SqlDelightCategoryRepository(inMemoryDatabase().categoryQueries, Dispatchers.Unconfined)
            repo.upsert(Category(CategoryId("cat-1"), "First"))
            repo.upsert(Category(CategoryId("cat-2"), "Second"))
            repo.upsert(Category(CategoryId("cat-3"), "Third"))

            repo.reorder(listOf(CategoryId("cat-3"), CategoryId("cat-1"), CategoryId("cat-2")))

            val all = repo.getAll()
            assertTrue(all is Result.Success)
            assertEquals(listOf("cat-3", "cat-1", "cat-2"), all.data.map { it.id.value })
        }

    @Test
    fun category_observeAll_emitsOrdered() =
        runTest {
            val repo = SqlDelightCategoryRepository(inMemoryDatabase().categoryQueries, Dispatchers.Unconfined)
            repo.upsert(Category(CategoryId("cat-1"), "First", sortOrder = 2))
            repo.upsert(Category(CategoryId("cat-2"), "Second", sortOrder = 0))
            repo.upsert(Category(CategoryId("cat-3"), "Third", sortOrder = 1))

            val all = repo.observeAll().first()
            assertEquals(listOf("cat-2", "cat-3", "cat-1"), all.map { it.id.value })
        }

    @Test
    fun loan_findByPersonName_returnsMatchingRows() =
        runTest {
            val repo = loanRepo(inMemoryDatabase())
            repo.upsert(loan("d1", "Alice"))
            repo.upsert(loan("d2", "Bob"))

            val alice = repo.findByPersonName("Alice")
            assertTrue(alice is Result.Success)
            assertEquals(listOf("d1"), alice.data.map { it.id.value })
        }

    @Test
    fun loan_observeAll_emitsUpsertedRowsOrderedByPerson() =
        runTest {
            val repo = loanRepo(inMemoryDatabase())
            repo.upsert(loan("d1", "Bob"))
            repo.upsert(loan("d2", "Alice"))

            val all = repo.observeAll().first()
            assertEquals(2, all.size)
            assertEquals(listOf("Alice", "Bob"), all.map { it.personName })
        }

    @Test
    fun loan_observeAll_skipsRowWithUnmappableDirection_insteadOfThrowing() =
        runTest {
            val database = inMemoryDatabase()
            val repo = loanRepo(database)
            repo.upsert(loan("d1", "Alice"))
            database.debtQueries.insertDebt(
                id = "d-bad",
                person_name = "Corrupt",
                amount_cents = 100,
                currency_code = "USD",
                direction = 99L,
                due_epoch_millis = null,
                is_settled = 0L,
                note = null,
                recorded_at = 0,
                record_as_transaction = 0L,
            )

            val all = repo.observeAll().first()
            assertEquals(listOf("d1"), all.map { it.id.value })
        }

    @Test
    fun loan_upsert_withRecordAsTransactionTrue_writesLinkedFinanceRecord() =
        runTest {
            val database = inMemoryDatabase()
            val repo = loanRepo(database)

            repo.upsert(loan("d1", "Alice", direction = LoanDirection.OWED_TO_ME, recordAsTransaction = true))

            val record = database.financeRecordQueries.selectRecordById("d1").executeAsOneOrNull()
            assertNotNull(record)
            assertEquals(1_000L, record.amount_cents)
            assertEquals(RecordType.EXPENSE.toCode(), record.type)
        }

    @Test
    fun loan_upsert_iOweDirection_writesLinkedRecordAsIncome() =
        runTest {
            val database = inMemoryDatabase()
            val repo = loanRepo(database)

            repo.upsert(loan("d1", "Alice", direction = LoanDirection.I_OWE, recordAsTransaction = true))

            val record = database.financeRecordQueries.selectRecordById("d1").executeAsOneOrNull()
            assertEquals(RecordType.INCOME.toCode(), record?.type)
        }

    @Test
    fun loan_upsert_withRecordAsTransactionFalse_writesNoLinkedFinanceRecord() =
        runTest {
            val database = inMemoryDatabase()
            val repo = loanRepo(database)

            repo.upsert(loan("d1", "Alice", recordAsTransaction = false))

            assertTrue(database.financeRecordQueries.selectRecordById("d1").executeAsOneOrNull() == null)
        }

    @Test
    fun loan_upsert_togglingRecordAsTransactionOff_removesAPreviouslyLinkedRecord() =
        runTest {
            val database = inMemoryDatabase()
            val repo = loanRepo(database)
            repo.upsert(loan("d1", "Alice", recordAsTransaction = true))
            assertTrue(database.financeRecordQueries.selectRecordById("d1").executeAsOneOrNull() != null)

            repo.upsert(loan("d1", "Alice", recordAsTransaction = false))

            assertTrue(database.financeRecordQueries.selectRecordById("d1").executeAsOneOrNull() == null)
        }

    @Test
    fun loan_delete_alsoDeletesTheLinkedFinanceRecord() =
        runTest {
            val database = inMemoryDatabase()
            val repo = loanRepo(database)
            repo.upsert(loan("d1", "Alice", recordAsTransaction = true))

            repo.delete(LoanId("d1"))

            assertTrue(database.financeRecordQueries.selectRecordById("d1").executeAsOneOrNull() == null)
        }

    private fun loan(
        id: String,
        person: String,
        direction: LoanDirection = LoanDirection.I_OWE,
        recordAsTransaction: Boolean = false,
    ) = Loan(
        id = LoanId(id),
        personName = person,
        money = Money(Amount(1_000), home),
        direction = direction,
        dueEpochMillis = null,
        isSettled = false,
        recordAsTransaction = recordAsTransaction,
    )
}
