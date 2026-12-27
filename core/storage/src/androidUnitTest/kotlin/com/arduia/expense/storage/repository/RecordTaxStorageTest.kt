package com.arduia.expense.storage.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.arduia.expense.data.ExportFormat
import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.Result
import com.arduia.expense.data.SharedCostInput
import com.arduia.expense.data.TaxSettings
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.IncludedTax
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.domain.LoanId
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.Participant
import com.arduia.expense.domain.ParticipantId
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.SplitStrategy
import com.arduia.expense.domain.TaxPercent
import com.arduia.expense.storage.db.ProExpenseDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val usd = CurrencyCode("USD")
private val eight = TaxPercent(800)
private val byPercent = IncludedTax(Amount(4_00), eight)
private val exact = IncludedTax(Amount(3_75))

private fun expense(
    id: String = "e1",
    tax: IncludedTax? = null,
    cents: Long = 54_00,
    note: String? = "ink",
) = FinanceRecord(
    id = RecordId(id),
    money = Money(Amount(cents), usd),
    homeCurrencyMoney = Money(Amount(cents), usd),
    categoryId = CategoryId("shopping"),
    type = RecordType.EXPENSE,
    note = note,
    recordedAtEpochMillis = 1_000,
    tax = tax,
)

private class Store(
    val db: ProExpenseDatabase = inMemoryDatabase(),
) {
    val records =
        SqlDelightFinanceRecordRepository(
            queries = db.financeRecordQueries,
            tombstoneQueries = db.financeRecordTombstoneQueries,
            dispatcher = Dispatchers.Unconfined,
        )
    val loans = SqlDelightLoanRepository(db.debtQueries, records, Dispatchers.Unconfined)
    val shared = SqlDelightSharedCostRepository(db.sharedCostQueries, records, Dispatchers.Unconfined)
    val transfer =
        SqlDelightImportExportRepository(
            financeRecordRepository = records,
            loanRepository = loans,
            sharedCostRepository = shared,
            dispatcher = Dispatchers.Unconfined,
        )
    val sync =
        SqlDelightSyncDataRepository(
            db,
            records,
            loans,
            shared,
            SqlDelightSettlementRepository(db.settlementQueries, Dispatchers.Unconfined),
            SqlDelightPersonAliasRepository(db.personAliasQueries, Dispatchers.Unconfined),
            Dispatchers.Unconfined,
        )

    suspend fun files(): Map<String, String> = sync.exportFiles().value()

    suspend fun receive(files: Map<String, String>) = sync.mergeRemote(files).value()

    suspend fun tax(id: String = "e1") = records.read(id)?.tax
}

private suspend fun FinanceRecordRepository.read(id: String = "e1") = getById(RecordId(id)).value()

private fun <T> Result<T>.value(): T = (this as Result.Success).data

// REQ-LOG-2 R10, R14; C2, C15–C18.
class RecordTaxStorageTest {
    @Test
    fun aTaxIsReadBackAndCoveredByTheChecksum() =
        runTest {
            val store = Store()
            listOf(byPercent, exact, null).forEach { tax ->
                store.records.upsert(expense(tax = tax))
                assertEquals(tax, store.tax())
                assertTrue(store.records.verifyIntegrity(RecordId("e1")).value())
            }
        }

    @Test
    fun anUnusableTaxIsNotKeptAndTheExpenseIs() =
        runTest {
            val store = Store()
            store.records.upsert(expense(tax = IncludedTax(Amount(60_00))))
            assertEquals(
                54_00,
                store.records
                    .read()
                    ?.money
                    ?.amount
                    ?.valueInCents,
            )
            assertNull(store.tax())
            assertTrue(store.records.verifyIntegrity(RecordId("e1")).value())
        }

    @Test
    fun exportAndImportBringTheTaxBack() =
        runTest {
            val source = Store()
            source.records.upsert(expense("percent", IncludedTax(Amount(4_12), TaxPercent(825))))
            source.records.upsert(expense("exact", exact, note = "says \"tax\":{\"cents\":9}"))
            source.records.upsert(expense("none"))
            ExportFormat.entries.filter { it == ExportFormat.CSV || it == ExportFormat.JSON }.forEach { format ->
                val target = Store()
                val content = source.transfer.exportAll(format).value()
                target.transfer.importFrom(content, format)
                assertEquals(IncludedTax(Amount(4_12), TaxPercent(825)), target.tax("percent"), "$format")
                assertEquals(exact, target.tax("exact"), "$format")
                assertNull(target.tax("none"), "$format")
            }
        }

    @Test
    fun aFileFromAnEarlierVersionImportsWithoutATax() =
        runTest {
            val store = Store()
            val csv =
                "id,money_cents,money_code,category_id,type,note,recorded_at,link_type,link_id," +
                    "home_money_cents,home_money_code\n" +
                    "\"e1\",\"5400\",\"USD\",\"shopping\",\"EXPENSE\",\"ink\",\"1000\",\"\",\"\",\"5400\",\"USD\""
            assertEquals(
                1,
                store.transfer
                    .importFrom(csv, ExportFormat.CSV)
                    .value()
                    .importedCount,
            )
            assertNull(store.tax())
        }

    @Test
    fun anUnusableTaxInAFileStillImportsTheExpense() =
        runTest {
            listOf("abc" to "8", "-5" to "", "0" to "", "6000" to "", "99999999999999999999" to "8").forEach { (cents, percent) ->
                val store = Store()
                val csv = expensesToCsv(listOf(expense(tax = byPercent))).replace("\"400\",\"8\"", "\"$cents\",\"$percent\"")
                assertEquals(
                    1,
                    store.transfer
                        .importFrom(csv, ExportFormat.CSV)
                        .value()
                        .importedCount,
                    cents,
                )
                assertNull(store.tax(), cents)
            }
        }

    @Test
    fun aSyncedExpenseWithoutATaxReadsAsItDidBefore() {
        val rows = expensesToCsv(listOf(expense()), mapOf("e1" to 7L)).lines()
        assertTrue(rows.first().endsWith("updated_at,tax_cents,tax_percent"))
        assertTrue(rows.last().endsWith("\"USD\",\"7\""))
    }

    @Test
    fun aChangeOfTheTaxReachesTheOtherPhone() =
        runTest {
            val a = Store()
            val b = Store()
            a.records.upsert(expense(tax = byPercent))
            a.stamp(100)
            b.receive(a.files())
            assertEquals(byPercent, b.tax())

            a.records.upsert(expense())
            a.stamp(200)
            b.receive(a.files())
            assertNull(b.tax(), "a tax the user removed goes away everywhere")
        }

    // C17: the older version sends its rows back without the columns.
    @Test
    fun aPhoneOnAnOlderVersionDoesNotEraseTheTax() =
        runTest {
            val a = Store()
            a.records.upsert(expense(tax = byPercent))
            a.stamp(100)
            val older = Store()
            older.records.upsert(expense())
            older.stamp(100)

            a.receive(older.files().asOlderVersion())
            assertEquals(byPercent, a.tax(), "same change time")

            older.records.upsert(expense(cents = 108_00))
            older.stamp(200)
            a.receive(older.files().asOlderVersion())
            assertEquals(IncludedTax(Amount(8_00), eight), a.tax(), "a newer amount fits the percent again")
            assertEquals(
                108_00,
                a.records
                    .read()
                    ?.money
                    ?.amount
                    ?.valueInCents,
            )
        }

    // The older phone's row, passed on by a third phone in the new form, is unknown rather than removed.
    @Test
    fun aThirdPhoneThatNeverHeldTheTaxDoesNotEraseIt() =
        runTest {
            val a = Store()
            a.records.upsert(expense(tax = exact))
            a.stamp(100)
            val third = Store()
            third.records.upsert(expense())
            third.stamp(100)

            a.receive(third.files())
            assertEquals(exact, a.tax())
        }

    @Test
    fun editingASharedBillKeepsTheTaxOfItsExpense() =
        runTest {
            val store = Store()
            val bill =
                store.shared
                    .create(
                        SharedCostInput(
                            title = "Paper",
                            total = Money(Amount(54_00), usd),
                            participants = listOf(Participant(ParticipantId("p1"), "Alice")),
                            splitStrategy = SplitStrategy.EqualSplit,
                            recordedAtEpochMillis = 1_000,
                            recordAsTransaction = true,
                        ),
                    ).value()
            val id = bill.id.value
            store.records.upsert(store.records.read(id)!!.copy(tax = byPercent))
            store.shared.update(bill.copy(total = Money(Amount(108_00), usd)))
            assertEquals(IncludedTax(Amount(8_00), eight), store.tax(id))

            store.records.upsert(store.records.read(id)!!.copy(tax = exact))
            store.shared.update(bill.copy(title = "Ink"))
            assertEquals(exact, store.tax(id))
            store.shared.update(bill.copy(total = Money(Amount(3_00), usd)))
            assertNull(store.tax(id), "an exact tax above the new total is dropped")
        }

    @Test
    fun editingALoanKeepsTheTaxOfItsExpense() =
        runTest {
            val store = Store()
            val loan =
                Loan(
                    id = LoanId("d1"),
                    personName = "Dewi",
                    money = Money(Amount(54_00), usd),
                    direction = LoanDirection.OWED_TO_ME,
                    dueEpochMillis = null,
                    isSettled = false,
                    note = null,
                    recordedAtEpochMillis = 2_000,
                    recordAsTransaction = true,
                )
            store.loans.upsert(loan)
            store.records.upsert(store.records.read("d1")!!.copy(tax = byPercent))
            store.loans.upsert(loan.copy(money = Money(Amount(108_00), usd)))
            assertEquals(IncludedTax(Amount(8_00), eight), store.tax("d1"))
            store.loans.upsert(loan.copy(direction = LoanDirection.I_OWE))
            assertNull(store.tax("d1"), "income has no tax")
        }

    // C2: every expense as it was, and the setting off.
    @Test
    fun updatingFromTheVersionBeforeChangesNoExpense() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            val store = Store(inMemoryDatabase(driver))
            store.records.upsert(expense())
            val meta = AppMetaLocalStore(store.db.appMetaQueries, Dispatchers.Unconfined)
            meta.update { it.copy(homeCurrencyCode = "THB") }
            val before = store.records.read()
            driver.dropTaxColumns()

            ProExpenseDatabase.Schema.migrate(driver, 4, ProExpenseDatabase.Schema.version).value

            assertEquals(5, ProExpenseDatabase.Schema.version)
            assertEquals(before, store.records.read())
            assertTrue(store.records.verifyIntegrity(RecordId("e1")).value())
            assertEquals(TaxSettings(), AppMetaTaxSettingsRepository(meta).observe().first())
            assertEquals("THB", meta.read().homeCurrencyCode)
        }

    private fun Store.stamp(at: Long) = db.syncQueries.setExpenseStamp(at, "e1")

    private fun Map<String, String>.asOlderVersion(): Map<String, String> =
        this + (SyncFiles.EXPENSES to getValue(SyncFiles.EXPENSES).replace(",tax_cents,tax_percent", ""))
}

// REQ-LOG-2 R1, R3, R4, R9.
class AppMetaTaxSettingsRepositoryTest {
    private val meta = AppMetaLocalStore(inMemoryDatabase().appMetaQueries, Dispatchers.Unconfined)
    private val repository = AppMetaTaxSettingsRepository(meta)

    @Test
    fun aNewInstallHasTaxOffWithShoppingChosen() =
        runTest {
            val settings = repository.observe().first()
            assertFalse(settings.enabled)
            assertNull(settings.usualPercent)
            assertEquals(setOf("shopping"), settings.categoryIds)
            assertFalse(settings.offersTax("shopping"))
        }

    @Test
    fun savedSettingsAreReadBackAndOfferTaxForTheirCategoriesOnly() =
        runTest {
            val saved = TaxSettings(true, eight, setOf("shopping", "custom-1"))
            repository.save(saved)
            meta.update { it.copy(themeMode = "dark") }
            val read = repository.observe().first()
            assertEquals(saved, read)
            assertTrue(read.offersTax("custom-1"))
            assertFalse(read.offersTax("food"))
        }

    @Test
    fun aNewUsualPercentLeavesTheRestAlone() =
        runTest {
            repository.save(TaxSettings(true, eight, setOf("bills")))
            repository.setUsualPercent(TaxPercent(500))
            assertEquals(TaxSettings(true, TaxPercent(500), setOf("bills")), repository.observe().first())
        }
}
