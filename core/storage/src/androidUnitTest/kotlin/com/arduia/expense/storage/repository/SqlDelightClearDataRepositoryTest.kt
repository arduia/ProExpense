package com.arduia.expense.storage.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.arduia.expense.data.DataKind
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.domain.LoanId
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.Participant
import com.arduia.expense.domain.ParticipantId
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanType
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.SharedCost
import com.arduia.expense.domain.SharedCostId
import com.arduia.expense.domain.SplitStrategy
import com.arduia.expense.storage.db.ProExpenseDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SqlDelightClearDataRepositoryTest {
    private suspend fun seedRecord(
        database: ProExpenseDatabase,
        id: String,
        link: RecordLink = RecordLink.None,
    ) {
        val records = SqlDelightFinanceRecordRepository(database, Dispatchers.Unconfined)
        val price = Money(Amount(1_000), CurrencyCode("USD"))
        when (link) {
            is RecordLink.ToPlan -> database.writePlan(Plan(link.planId, "Trip", PlanType.TRIP, price.currency), 1L, null)
            is RecordLink.ToLoan ->
                database.writeLoan(Loan(link.loanId, "Aiko", price, LoanDirection.I_OWE))
            is RecordLink.ToSharedCost ->
                database.writeSplit(
                    SharedCost(
                        id = link.sharedCostId,
                        title = "Dinner",
                        total = price,
                        participants = listOf(Participant(ParticipantId("a"), "You"), Participant(ParticipantId("b"), "Aiko")),
                        splitStrategy = SplitStrategy.EqualSplit,
                        recordedAtEpochMillis = 1_000,
                    ),
                )
            RecordLink.None -> Unit
        }
        records.upsert(FinanceRecord(RecordId(id), price, price, CategoryId("food"), RecordType.EXPENSE, null, 1_000, link))
    }

    @Test
    fun clearEvents_detachesDanglingPlanLinks_onSurvivingRecords() =
        runTest {
            val database = inMemoryDatabase()
            seedRecord(database, "rec-1", RecordLink.ToPlan(PlanId("plan-1")))
            seedRecord(database, "rec-2")
            val repo = SqlDelightClearDataRepository(database, Dispatchers.Unconfined)

            assertTrue(repo.clear(setOf(DataKind.PLANS)) is Result.Success)

            val row = database.recordQueries.selectRecordById("rec-1").executeAsOne()
            assertEquals(null, row.tag_type)
            assertEquals(null, row.tag_id)
        }

    @Test
    fun clearLoans_detachesDanglingLoanLinks_onSurvivingRecords() =
        runTest {
            val database = inMemoryDatabase()
            seedRecord(database, "rec-1", RecordLink.ToLoan(LoanId("loan-1")))
            val repo = SqlDelightClearDataRepository(database, Dispatchers.Unconfined)

            assertTrue(repo.clear(setOf(DataKind.LOANS)) is Result.Success)

            val row = database.recordQueries.selectRecordById("rec-1").executeAsOne()
            assertEquals(null, row.tag_type)
        }

    @Test
    fun clearSharedCosts_detachesDanglingSharedCostLinks_onSurvivingRecords() =
        runTest {
            val database = inMemoryDatabase()
            seedRecord(database, "rec-1", RecordLink.ToSharedCost(SharedCostId("sc-1")))
            val repo = SqlDelightClearDataRepository(database, Dispatchers.Unconfined)

            assertTrue(repo.clear(setOf(DataKind.SHARED_COSTS)) is Result.Success)

            val row = database.recordQueries.selectRecordById("rec-1").executeAsOne()
            assertEquals(null, row.tag_type)
        }

    @Test
    fun clearEvents_leavesUnrelatedTagsIntact() =
        runTest {
            val database = inMemoryDatabase()
            seedRecord(database, "rec-1", RecordLink.ToLoan(LoanId("loan-1")))
            val repo = SqlDelightClearDataRepository(database, Dispatchers.Unconfined)

            assertTrue(repo.clear(setOf(DataKind.PLANS)) is Result.Success)

            val row = database.recordQueries.selectRecordById("rec-1").executeAsOne()
            assertEquals("DEBT", row.tag_type)
            assertEquals("loan-1", row.tag_id)
        }

    // REQ-MORE-3 C14
    @Test
    fun clearAll_removesTheProfilePicture() =
        runTest {
            val database = inMemoryDatabase()
            database.profilePictureQueries.upsertPicture(avatar_index = 3, jpeg = null)
            val repo = SqlDelightClearDataRepository(database, Dispatchers.Unconfined)

            repo.clear(setOf(DataKind.LOANS))
            assertEquals(
                3,
                database.profilePictureQueries
                    .selectPicture()
                    .executeAsOne()
                    .avatar_index,
            )
            assertTrue(repo.clearAll() is Result.Success)

            assertEquals(null, database.profilePictureQueries.selectPicture().executeAsOneOrNull())
        }

    @Test
    fun clearAll_removesEveryTable() =
        runTest {
            val database = inMemoryDatabase()
            seedRecord(database, "rec-1", RecordLink.ToPlan(PlanId("plan-1")))
            val repo = SqlDelightClearDataRepository(database, Dispatchers.Unconfined)

            assertTrue(repo.clearAll() is Result.Success)

            assertTrue(
                database.recordQueries
                    .selectAllRecords()
                    .executeAsList()
                    .isEmpty(),
            )
        }

    // REQ-SYNC-3 R18: what stays on the phone must still reach Drive, also if it was never synced before.
    @Test
    fun clearing_leavesTheOtherRecordsToBeSentByThisPhone() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            val database = inMemoryDatabase(driver)
            seedRecord(database, "rec-1")
            seedRecord(database, "rec-2", RecordLink.ToLoan(LoanId("loan-1")))
            val sync = SqlDelightSyncRowRepository(driver, database, Dispatchers.Unconfined)

            assertTrue(SqlDelightClearDataRepository(database, Dispatchers.Unconfined).clear(setOf(DataKind.LOANS)) is Result.Success)
            sync.settle()

            assertEquals(2, sync.segmentsToSend().sumOf { segment -> sync.read(segment).rows.count { "\"record\"" in it } })
        }

    // Friends' photos and the copies made before the database update hold personal data too.
    @Test
    fun clearAll_deletesTheOldCopies() =
        runTest {
            var isDeleted = false
            val repo =
                SqlDelightClearDataRepository(inMemoryDatabase(), Dispatchers.Unconfined, deleteOldCopies = { isDeleted = true })

            assertTrue(repo.clearAll() is Result.Success)

            assertTrue(isDeleted)
        }
}
