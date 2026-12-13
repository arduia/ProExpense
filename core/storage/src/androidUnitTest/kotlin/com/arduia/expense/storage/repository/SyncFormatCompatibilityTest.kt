package com.arduia.expense.storage.repository

import com.arduia.expense.data.ExportFormat
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** REQ-SYNC-1 R1: the synced files add `updated_at` and `deletions.csv`, and format 2 readers must still import them. */
class SyncFormatCompatibilityTest {
    @Test
    fun `the importer reads the synced file set without a format bump`() =
        runTest {
            val db = inMemoryDatabase()
            val records =
                SqlDelightFinanceRecordRepository(
                    queries = db.financeRecordQueries,
                    eventQueries = db.eventQueries,
                    tombstoneQueries = db.financeRecordTombstoneQueries,
                    monthSyncQueries = db.financeRecordMonthSyncQueries,
                    dispatcher = Dispatchers.Unconfined,
                )
            val debts = SqlDelightDebtRepository(db.debtQueries, records, Dispatchers.Unconfined)
            val shared = SqlDelightSharedCostRepository(db.sharedCostQueries, records, Dispatchers.Unconfined)
            val sync =
                SqlDelightSyncDataRepository(
                    db,
                    records,
                    debts,
                    shared,
                    SqlDelightSettlementRepository(db.settlementQueries, Dispatchers.Unconfined),
                    SqlDelightPersonAliasRepository(db.personAliasQueries, Dispatchers.Unconfined),
                    Dispatchers.Unconfined,
                )
            records.upsert(
                FinanceRecord(
                    id = RecordId("e1"),
                    money = Money(Amount(500), CurrencyCode("USD")),
                    homeCurrencyMoney = Money(Amount(500), CurrencyCode("USD")),
                    categoryId = CategoryId("food"),
                    type = RecordType.EXPENSE,
                    note = "lunch",
                    recordedAtEpochMillis = 1_000L,
                ),
            )
            val files = (sync.exportFiles() as Result.Success).data
            assertTrue(
                files
                    .getValue("expenses.csv")
                    .lines()
                    .first()
                    .endsWith("updated_at"),
            )

            val target = inMemoryDatabase()
            val targetRecords =
                SqlDelightFinanceRecordRepository(
                    queries = target.financeRecordQueries,
                    eventQueries = target.eventQueries,
                    tombstoneQueries = target.financeRecordTombstoneQueries,
                    monthSyncQueries = target.financeRecordMonthSyncQueries,
                    dispatcher = Dispatchers.Unconfined,
                )
            val importer =
                SqlDelightImportExportRepository(
                    financeRecordRepository = targetRecords,
                    eventRepository = SqlDelightEventRepository(target.eventQueries, Dispatchers.Unconfined),
                    debtRepository = SqlDelightDebtRepository(target.debtQueries, targetRecords, Dispatchers.Unconfined),
                    sharedCostRepository =
                        SqlDelightSharedCostRepository(target.sharedCostQueries, targetRecords, Dispatchers.Unconfined),
                    dispatcher = Dispatchers.Unconfined,
                )
            val imported = importer.importFrom(files.getValue("expenses.csv"), ExportFormat.CSV)
            val people = importer.importPeopleData(files)

            assertEquals(1, (imported as Result.Success).data.importedCount)
            assertTrue(people is Result.Success)
        }
}
