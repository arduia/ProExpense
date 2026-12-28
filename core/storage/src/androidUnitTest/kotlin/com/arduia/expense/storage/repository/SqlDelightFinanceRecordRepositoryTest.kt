package com.arduia.expense.storage.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.arduia.expense.data.RecordPageCursor
import com.arduia.expense.data.RecordPageFilter
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.LoanId
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordKindFilter
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.SharedCostId
import com.arduia.expense.domain.WalletId
import com.arduia.expense.storage.db.ProExpenseDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SqlDelightFinanceRecordRepositoryTest {
    private fun repository(database: ProExpenseDatabase = inMemoryDatabase()) =
        SqlDelightFinanceRecordRepository(database, Dispatchers.Unconfined)

    private fun record(
        id: String,
        link: RecordLink = RecordLink.None,
        amountCents: Long = 5_000,
        recordedAtEpochMillis: Long = 1_000,
        categoryId: String = "food",
        note: String? = "note-$id",
    ) = FinanceRecord(
        id = RecordId(id),
        money = Money(Amount(amountCents), CurrencyCode("USD")),
        homeCurrencyMoney = Money(Amount(amountCents), CurrencyCode("USD")),
        categoryId = CategoryId(categoryId),
        type = RecordType.EXPENSE,
        note = note,
        recordedAtEpochMillis = recordedAtEpochMillis,
        link = link,
    )

    @Test
    fun upsert_thenGetById_returnsStoredRecord() =
        runTest {
            val repo = repository()
            val record = record("rec-1", RecordLink.ToPlan(PlanId("plan-1")))

            assertTrue(repo.upsert(record) is Result.Success)

            val fetched = repo.getById(RecordId("rec-1"))
            assertTrue(fetched is Result.Success)
            assertEquals(record, fetched.data)
        }

    @Test
    fun upsert_thenGetById_roundTripsNullWalletIdByDefault() =
        runTest {
            val repo = repository()
            repo.upsert(record("rec-1"))

            val fetched = repo.getById(RecordId("rec-1"))
            assertTrue(fetched is Result.Success)
            assertNull(fetched.data!!.walletId)
        }

    @Test
    fun upsert_thenGetById_roundTripsWalletIdWhenSet() =
        runTest {
            val repo = repository()
            val record = record("rec-1").copy(walletId = WalletId(7))

            assertTrue(repo.upsert(record) is Result.Success)

            val fetched = repo.getById(RecordId("rec-1"))
            assertTrue(fetched is Result.Success)
            assertEquals(WalletId(7), fetched.data!!.walletId)
        }

    @Test
    fun upsert_replacesExistingRecordWithSameId() =
        runTest {
            val repo = repository()
            repo.upsert(record("rec-1"))
            repo.upsert(record("rec-1").copy(note = "updated"))

            val all = repo.getAll()
            assertTrue(all is Result.Success)
            assertEquals(1, all.data.size)
            assertEquals("updated", all.data.single().note)
        }

    @Test
    fun delete_removesRecord() =
        runTest {
            val repo = repository()
            repo.upsert(record("rec-1"))

            assertTrue(repo.delete(RecordId("rec-1")) is Result.Success)

            val fetched = repo.getById(RecordId("rec-1"))
            assertTrue(fetched is Result.Success)
            assertNull(fetched.data)
        }

    @Test
    fun observeAll_reflectsCurrentRows() =
        runTest {
            val repo = repository()
            repo.upsert(record("rec-1"))
            repo.upsert(record("rec-2"))

            val observed = repo.observeAll().first()
            assertEquals(setOf("rec-1", "rec-2"), observed.map { it.id.value }.toSet())
        }

    @Test
    fun observeAll_skipsRowThatCannotBeRead_insteadOfThrowing() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            val database = inMemoryDatabase(driver)
            val repo = repository(database)
            repo.upsert(record("rec-1"))
            // A row a mapper can't decode (e.g. brought in by a newer version) must not take down the whole
            // flow for every other, perfectly valid row.
            driver.execute(
                null,
                "INSERT INTO record(id, category_id, currency_code, type, recorded_at) VALUES ('rec-bad', 'food', 'USD', 99, 1000)",
                0,
            )

            val observed = repo.observeAll().first()
            assertEquals(listOf("rec-1"), observed.map { it.id.value })
        }

    @Test
    fun upsert_foreignCurrencyRecord_roundTripsHomeCurrencyAndAmount() =
        runTest {
            val database = inMemoryDatabase()
            val repo = repository(database)
            val foreign =
                FinanceRecord(
                    id = RecordId("rec-eur"),
                    money = Money(Amount(4_500), CurrencyCode("EUR")),
                    homeCurrencyMoney = Money(Amount(4_860), CurrencyCode("USD")),
                    categoryId = CategoryId("food"),
                    type = RecordType.EXPENSE,
                    note = null,
                    recordedAtEpochMillis = 1_000,
                )

            repo.upsert(foreign)

            val row = database.recordQueries.selectRecordById("rec-eur").executeAsOne()
            assertEquals("EUR", row.currency_code)
            assertEquals(4_500, row.amount_cents)
            assertEquals("USD", row.home_currency_code)
            assertEquals(4_860, row.home_amount_cents)

            val reloaded = (repo.getById(RecordId("rec-eur")) as Result.Success).data!!
            assertEquals(CurrencyCode("EUR"), reloaded.money.currency)
            assertEquals(CurrencyCode("USD"), reloaded.homeCurrencyMoney.currency)
            assertEquals(4_860, reloaded.homeCurrencyMoney.amount.valueInCents)
        }

    @Test
    fun getRecordsPage_ordersByRecordedAtThenIdDescending() =
        runTest {
            val repo = repository()
            repo.upsert(record("rec-a", recordedAtEpochMillis = 1_000))
            repo.upsert(record("rec-c", recordedAtEpochMillis = 3_000))
            repo.upsert(record("rec-b1", recordedAtEpochMillis = 2_000))
            repo.upsert(record("rec-b2", recordedAtEpochMillis = 2_000))

            val page = repo.getRecordsPage(limit = 10)

            assertTrue(page is Result.Success)
            // Same recorded_at (2_000) breaks the tie by id descending — "rec-b2" before "rec-b1".
            assertEquals(listOf("rec-c", "rec-b2", "rec-b1", "rec-a"), page.data.map { it.id.value })
        }

    @Test
    fun getRecordsPage_respectsLimit() =
        runTest {
            val repo = repository()
            repeat(5) { i -> repo.upsert(record("rec-$i", recordedAtEpochMillis = i.toLong())) }

            val page = repo.getRecordsPage(limit = 2)

            assertTrue(page is Result.Success)
            assertEquals(2, page.data.size)
            assertEquals(listOf("rec-4", "rec-3"), page.data.map { it.id.value })
        }

    @Test
    fun getRecordsPage_cursorAdvancesToNextPageWithoutOverlap() =
        runTest {
            val repo = repository()
            repeat(5) { i -> repo.upsert(record("rec-$i", recordedAtEpochMillis = i.toLong())) }

            val firstPage = (repo.getRecordsPage(limit = 2) as Result.Success).data
            val last = firstPage.last()
            val cursor = RecordPageCursor(last.recordedAtEpochMillis, last.id)
            val secondPage = repo.getRecordsPage(cursor = cursor, limit = 2)

            assertTrue(secondPage is Result.Success)
            assertEquals(listOf("rec-2", "rec-1"), secondPage.data.map { it.id.value })
            assertTrue(firstPage.map { it.id.value }.none { it in secondPage.data.map { r -> r.id.value } })
        }

    @Test
    fun getRecordsPage_cursorAtEndReturnsEmptyList() =
        runTest {
            val repo = repository()
            repo.upsert(record("rec-1", recordedAtEpochMillis = 1_000))
            val last = (repo.getRecordsPage(limit = 10) as Result.Success).data.last()

            val page = repo.getRecordsPage(cursor = RecordPageCursor(last.recordedAtEpochMillis, last.id), limit = 10)

            assertTrue(page is Result.Success)
            assertEquals(emptyList<FinanceRecord>(), page.data)
        }

    @Test
    fun getRecordsPage_filtersByCategory() =
        runTest {
            val repo = repository()
            repo.upsert(record("rec-food", categoryId = "food", recordedAtEpochMillis = 1_000))
            repo.upsert(record("rec-transport", categoryId = "transport", recordedAtEpochMillis = 2_000))

            val page = repo.getRecordsPage(filter = RecordPageFilter(categoryIds = setOf(CategoryId("food"))), limit = 10)

            assertTrue(page is Result.Success)
            assertEquals(listOf("rec-food"), page.data.map { it.id.value })
        }

    @Test
    fun getRecordsPage_kindSplit_returnsOnlySharedCostLinkedRecords() =
        runTest {
            val repo = repository()
            repo.upsert(record("rec-food", categoryId = "shopping", recordedAtEpochMillis = 1_000))
            repo.upsert(
                record(
                    "rec-split",
                    link = RecordLink.ToSharedCost(SharedCostId("split-1")),
                    categoryId = "shopping",
                    recordedAtEpochMillis = 2_000,
                ),
            )

            val page = repo.getRecordsPage(filter = RecordPageFilter(kind = RecordKindFilter.SPLIT), limit = 10)

            assertTrue(page is Result.Success)
            assertEquals(listOf("rec-split"), page.data.map { it.id.value })
        }

    @Test
    fun getRecordsPage_kindLoan_excludesRegularExpenseManuallyTaggedToALoan() =
        runTest {
            val repo = repository()
            // The loan's own bookkeeping record: tag_id equals the record's own id.
            repo.upsert(
                record(
                    "loan-1",
                    link = RecordLink.ToLoan(LoanId("loan-1")),
                    categoryId = "shopping",
                    recordedAtEpochMillis = 1_000,
                ),
            )
            // An unrelated expense the user manually tagged to that loan via the @ picker — same
            // tag_type/tag_id shape, but NOT the loan's own record (RecordKind.kind() rule).
            repo.upsert(
                record(
                    "rec-tagged",
                    link = RecordLink.ToLoan(LoanId("loan-1")),
                    categoryId = "food",
                    recordedAtEpochMillis = 2_000,
                ),
            )

            val page = repo.getRecordsPage(filter = RecordPageFilter(kind = RecordKindFilter.LOAN), limit = 10)

            assertTrue(page is Result.Success)
            assertEquals(listOf("loan-1"), page.data.map { it.id.value })
        }

    @Test
    fun getRecordsPage_categoryFilter_excludesSplitAndLoanSentinelCategoryRecords() =
        runTest {
            val repo = repository()
            repo.upsert(record("rec-shopping", categoryId = "shopping", recordedAtEpochMillis = 1_000))
            repo.upsert(
                record(
                    "rec-split",
                    link = RecordLink.ToSharedCost(SharedCostId("split-1")),
                    categoryId = "shopping",
                    recordedAtEpochMillis = 2_000,
                ),
            )

            val page = repo.getRecordsPage(filter = RecordPageFilter(categoryIds = setOf(CategoryId("shopping"))), limit = 10)

            assertTrue(page is Result.Success)
            assertEquals(listOf("rec-shopping"), page.data.map { it.id.value })
        }

    @Test
    fun getRecordsPage_filtersByDateRange() =
        runTest {
            val repo = repository()
            repo.upsert(record("rec-early", recordedAtEpochMillis = 1_000))
            repo.upsert(record("rec-mid", recordedAtEpochMillis = 2_000))
            repo.upsert(record("rec-late", recordedAtEpochMillis = 3_000))

            val page =
                repo.getRecordsPage(
                    filter = RecordPageFilter(fromEpochMillis = 1_500, toEpochMillis = 2_500),
                    limit = 10,
                )

            assertTrue(page is Result.Success)
            assertEquals(listOf("rec-mid"), page.data.map { it.id.value })
        }

    @Test
    fun getRecordsPage_filtersByQueryAgainstNote() =
        runTest {
            val repo = repository()
            repo.upsert(record("rec-1", note = "Coffee with friends", recordedAtEpochMillis = 1_000))
            repo.upsert(record("rec-2", note = "Groceries", recordedAtEpochMillis = 2_000))

            val page = repo.getRecordsPage(filter = RecordPageFilter(query = "coffee"), limit = 10)

            assertTrue(page is Result.Success)
            assertEquals(listOf("rec-1"), page.data.map { it.id.value })
        }

    @Test
    fun existsByCategory_trueOnlyWhenARecordIsAssigned() =
        runTest {
            val repo = repository()
            repo.upsert(record("rec-1", categoryId = "food"))

            assertEquals(true, (repo.existsByCategory(CategoryId("food")) as Result.Success).data)
            assertEquals(false, (repo.existsByCategory(CategoryId("uncategorized")) as Result.Success).data)
        }

    @Test
    fun observeChangeSignal_reflectsCountAndLatestUpdate() =
        runTest {
            val repo = repository()
            repo.upsert(record("rec-1"))

            val signal = repo.observeChangeSignal().first()

            assertEquals(1L, signal.count)
            assertTrue(signal.lastUpdatedAtEpochMillis > 0)
        }

    // REQ-PLN-1 E12: Journal pages leave event-only expenses out; the record itself is kept.
    @Test
    fun getRecordsPage_leavesEventOnlyExpensesOut() =
        runTest {
            val repo = repository()
            repo.upsert(record("mine", recordedAtEpochMillis = 2_000))
            repo.upsert(record("trip", RecordLink.ToPlan(PlanId("bali"), personal = false), recordedAtEpochMillis = 3_000))

            val page = repo.getRecordsPage(limit = 10)

            assertTrue(page is Result.Success)
            assertEquals(listOf("mine"), page.data.map { it.id.value })
            val kept = repo.getById(RecordId("trip"))
            assertTrue(kept is Result.Success)
            assertEquals(RecordLink.ToPlan(PlanId("bali"), personal = false), kept.data?.link)
        }
}
