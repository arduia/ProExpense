package com.arduia.expense.storage.repository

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

            assertTrue(repo.clearEvents() is Result.Success)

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

            assertTrue(repo.clearLoans() is Result.Success)

            val row = database.recordQueries.selectRecordById("rec-1").executeAsOne()
            assertEquals(null, row.tag_type)
        }

    @Test
    fun clearSharedCosts_detachesDanglingSharedCostLinks_onSurvivingRecords() =
        runTest {
            val database = inMemoryDatabase()
            seedRecord(database, "rec-1", RecordLink.ToSharedCost(SharedCostId("sc-1")))
            val repo = SqlDelightClearDataRepository(database, Dispatchers.Unconfined)

            assertTrue(repo.clearSharedCosts() is Result.Success)

            val row = database.recordQueries.selectRecordById("rec-1").executeAsOne()
            assertEquals(null, row.tag_type)
        }

    @Test
    fun clearEvents_leavesUnrelatedTagsIntact() =
        runTest {
            val database = inMemoryDatabase()
            seedRecord(database, "rec-1", RecordLink.ToLoan(LoanId("loan-1")))
            val repo = SqlDelightClearDataRepository(database, Dispatchers.Unconfined)

            assertTrue(repo.clearEvents() is Result.Success)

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

            repo.clearLoans()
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
}
