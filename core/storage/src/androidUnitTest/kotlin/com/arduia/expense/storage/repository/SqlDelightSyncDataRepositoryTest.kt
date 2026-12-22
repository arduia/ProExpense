package com.arduia.expense.storage.repository

import com.arduia.expense.data.MergeReport
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Debt
import com.arduia.expense.domain.DebtDirection
import com.arduia.expense.domain.DebtId
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.PersonAlias
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.Settlement
import com.arduia.expense.domain.SettlementDirection
import com.arduia.expense.storage.db.ProExpenseDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private val usd = CurrencyCode("USD")

private class Phone {
    val db: ProExpenseDatabase = inMemoryDatabase()
    val records =
        SqlDelightFinanceRecordRepository(
            queries = db.financeRecordQueries,
            tombstoneQueries = db.financeRecordTombstoneQueries,
            dispatcher = Dispatchers.Unconfined,
        )
    val debts = SqlDelightDebtRepository(db.debtQueries, records, Dispatchers.Unconfined)
    val shared = SqlDelightSharedCostRepository(db.sharedCostQueries, records, Dispatchers.Unconfined)
    val settlements = SqlDelightSettlementRepository(db.settlementQueries, Dispatchers.Unconfined)
    val aliases = SqlDelightPersonAliasRepository(db.personAliasQueries, Dispatchers.Unconfined)
    val sync = SqlDelightSyncDataRepository(db, records, debts, shared, settlements, aliases, Dispatchers.Unconfined)

    /** One sync against a fake Drive: pull and merge, then upload the phone's whole file set. */
    suspend fun syncWith(drive: Drive): MergeReport {
        val report = (sync.mergeRemote(drive.files) as Result.Success).data
        drive.files = (sync.exportFiles() as Result.Success).data
        return report
    }
}

private class Drive(
    var files: Map<String, String> = emptyMap(),
)

private fun expense(
    id: String,
    cents: Long = 500,
) = FinanceRecord(
    id = RecordId(id),
    money = Money(Amount(cents), usd),
    homeCurrencyMoney = Money(Amount(cents), usd),
    categoryId = CategoryId("food"),
    type = RecordType.EXPENSE,
    note = "lunch",
    recordedAtEpochMillis = 1_000,
)

private fun loan(
    id: String,
    cents: Long = 3_000,
) = Debt(
    id = DebtId(id),
    personName = "Dewi",
    money = Money(Amount(cents), usd),
    direction = DebtDirection.OWED_TO_ME,
    dueEpochMillis = null,
    isSettled = false,
    note = null,
    recordedAtEpochMillis = 2_000,
    recordAsTransaction = false,
)

// REQ-SYNC-1 R1–R5, R7; cases C1–C5, C11, C14.
class SqlDelightSyncDataRepositoryTest {
    // REQ-HIS-2 R10: Undo holds on every phone even when a sync ran between the delete and the Undo.
    @Test
    fun `an undone delete survives a sync that already carried the deletion`() =
        runTest {
            val a = Phone()
            val b = Phone()
            val drive = Drive()
            a.records.upsert(expense("e1"))
            a.syncWith(drive)
            b.syncWith(drive)

            a.records.delete(RecordId("e1"))
            a.syncWith(drive)
            b.syncWith(drive)
            a.records.restore(expense("e1"))
            repeat(2) {
                a.syncWith(drive)
                b.syncWith(drive)
            }

            assertEquals("lunch", (a.records.getById(RecordId("e1")) as Result.Success).data?.note)
            assertEquals("lunch", (b.records.getById(RecordId("e1")) as Result.Success).data?.note)
        }

    @Test
    fun `a second phone receives expenses and people data the first pushed`() =
        runTest {
            val a = Phone()
            val b = Phone()
            val drive = Drive()
            a.records.upsert(expense("e1"))
            a.debts.upsert(loan("d1"))
            a.settlements.record(Settlement("s1", "dewi", Money(Amount(1_000), usd), SettlementDirection.THEY_PAID_ME, 3_000, null))
            a.aliases.answer(PersonAlias("dewi", "dewi a", true))

            a.syncWith(drive)
            val report = b.syncWith(drive)

            // expense, loan, payment, alias and the friend the loan's name was linked to
            assertEquals(5, report.received)
            assertEquals("lunch", (b.records.getById(RecordId("e1")) as Result.Success).data?.note)
            assertEquals(
                3_000L,
                (b.debts.getById(DebtId("d1")) as Result.Success)
                    .data
                    ?.money
                    ?.amount
                    ?.valueInCents,
            )
            assertEquals(1, (b.settlements.getAll() as Result.Success).data.size)
            assertEquals(true, (b.aliases.getAll() as Result.Success).data.single().isSamePerson)
        }

    @Test
    fun `syncing again with nothing new changes nothing on either side`() =
        runTest {
            val a = Phone()
            val b = Phone()
            val drive = Drive()
            a.debts.upsert(loan("d1"))
            a.syncWith(drive)
            b.syncWith(drive)
            val before = drive.files

            val reportA = a.syncWith(drive)
            val reportB = b.syncWith(drive)

            assertEquals(MergeReport(0, 0), reportA)
            assertEquals(MergeReport(0, 0), reportB)
            assertEquals(before, drive.files)
        }

    @Test
    fun `the newer edit of the same loan wins on both phones`() =
        runTest {
            val a = Phone()
            val b = Phone()
            val drive = Drive()
            a.debts.upsert(loan("d1"))
            a.syncWith(drive)
            b.syncWith(drive)

            a.debts.upsert(loan("d1", cents = 4_000))
            Thread.sleep(5)
            b.debts.upsert(loan("d1", cents = 5_000))
            a.syncWith(drive)
            b.syncWith(drive)
            a.syncWith(drive)

            assertEquals(
                5_000L,
                (a.debts.getById(DebtId("d1")) as Result.Success)
                    .data
                    ?.money
                    ?.amount
                    ?.valueInCents,
            )
            assertEquals(
                5_000L,
                (b.debts.getById(DebtId("d1")) as Result.Success)
                    .data
                    ?.money
                    ?.amount
                    ?.valueInCents,
            )
        }

    @Test
    fun `a loan deleted on one phone is deleted on the other and stays deleted`() =
        runTest {
            val a = Phone()
            val b = Phone()
            val drive = Drive()
            a.debts.upsert(loan("d1"))
            a.syncWith(drive)
            b.syncWith(drive)

            a.debts.delete(DebtId("d1"))
            a.syncWith(drive)
            b.syncWith(drive)
            b.syncWith(drive)
            a.syncWith(drive)

            assertTrue((b.debts.getAll() as Result.Success).data.isEmpty())
            assertTrue((a.debts.getAll() as Result.Success).data.isEmpty())
        }

    @Test
    fun `an expense deleted on one phone is deleted on the other`() =
        runTest {
            val a = Phone()
            val b = Phone()
            val drive = Drive()
            a.records.upsert(expense("e1"))
            a.syncWith(drive)
            b.syncWith(drive)

            Thread.sleep(5)
            a.records.delete(RecordId("e1"))
            a.syncWith(drive)
            b.syncWith(drive)

            assertTrue((b.records.getAll() as Result.Success).data.isEmpty())
        }

    @Test
    fun `an edit newer than a deletion keeps the record`() =
        runTest {
            val a = Phone()
            val b = Phone()
            val drive = Drive()
            a.debts.upsert(loan("d1"))
            a.syncWith(drive)
            b.syncWith(drive)

            a.debts.delete(DebtId("d1"))
            a.syncWith(drive)
            Thread.sleep(5)
            b.debts.upsert(loan("d1", cents = 9_000))
            b.syncWith(drive)
            a.syncWith(drive)

            assertEquals(
                9_000L,
                (a.debts.getById(DebtId("d1")) as Result.Success)
                    .data
                    ?.money
                    ?.amount
                    ?.valueInCents,
            )
        }

    @Test
    fun `a phone with data connecting to a drive copy keeps both sets`() =
        runTest {
            val a = Phone()
            val b = Phone()
            val drive = Drive()
            a.records.upsert(expense("e1"))
            a.syncWith(drive)
            b.records.upsert(expense("e2"))

            b.syncWith(drive)
            a.syncWith(drive)

            assertEquals(setOf("e1", "e2"), (a.records.getAll() as Result.Success).data.map { it.id.value }.toSet())
            assertEquals(setOf("e1", "e2"), (b.records.getAll() as Result.Success).data.map { it.id.value }.toSet())
        }

    @Test
    fun `clearing the people data leaves no deletions to carry to other phones`() =
        runTest {
            val a = Phone()
            a.debts.upsert(loan("d1"))
            a.debts.delete(DebtId("d1"))
            a.db.peopleTombstoneQueries.deleteAllPeopleTombstones()

            assertTrue(
                a.db.peopleTombstoneQueries
                    .selectPeopleTombstones()
                    .executeAsList()
                    .isEmpty(),
            )
        }

    @Test
    fun `a drive copy written before change times existed is merged and loses ties`() =
        runTest {
            val a = Phone()
            a.debts.upsert(loan("d1", cents = 7_000))
            val oldCopy =
                mapOf("debts.csv" to PeopleCsv.debtsToCsv(listOf(loan("d1", cents = 1_000))))

            val report = (a.sync.mergeRemote(oldCopy) as Result.Success).data

            assertEquals(0, report.received)
            assertEquals(
                7_000L,
                (a.debts.getById(DebtId("d1")) as Result.Success)
                    .data
                    ?.money
                    ?.amount
                    ?.valueInCents,
            )
        }
}
