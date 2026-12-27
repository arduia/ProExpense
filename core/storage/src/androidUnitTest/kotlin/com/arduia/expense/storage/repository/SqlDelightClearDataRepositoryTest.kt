package com.arduia.expense.storage.repository

import com.arduia.expense.data.Result
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SqlDelightClearDataRepositoryTest {
    private fun seedRecord(
        database: com.arduia.expense.storage.db.ProExpenseDatabase,
        id: String,
        tagType: String?,
        tagId: String?,
    ) {
        database.financeRecordQueries.insertRecord(
            id = id,
            amount_cents = 1_000,
            currency_code = "USD",
            home_amount_cents = null,
            category_id = "food",
            type = 0L,
            note = null,
            recorded_at = 1_000,
            updated_at = 1_000,
            tag_type = tagType,
            tag_id = tagId,
            integrity_algo = "SHA-256",
            integrity_hash = "dummy",
            home_currency_code = null,
            wallet_id = null,
            tax_cents = null,
            tax_basis_points = null,
        )
    }

    @Test
    fun clearEvents_detachesDanglingPlanLinks_onSurvivingRecords() =
        runTest {
            val database = inMemoryDatabase()
            seedRecord(database, "rec-1", "PLAN", "plan-1")
            seedRecord(database, "rec-2", null, null)
            val repo = SqlDelightClearDataRepository(database, Dispatchers.Unconfined)

            assertTrue(repo.clearEvents() is Result.Success)

            val row = database.financeRecordQueries.selectRecordById("rec-1").executeAsOne()
            assertEquals(null, row.tag_type)
            assertEquals(null, row.tag_id)
        }

    @Test
    fun clearLoans_detachesDanglingLoanLinks_onSurvivingRecords() =
        runTest {
            val database = inMemoryDatabase()
            seedRecord(database, "rec-1", "DEBT", "loan-1")
            val repo = SqlDelightClearDataRepository(database, Dispatchers.Unconfined)

            assertTrue(repo.clearLoans() is Result.Success)

            val row = database.financeRecordQueries.selectRecordById("rec-1").executeAsOne()
            assertEquals(null, row.tag_type)
        }

    @Test
    fun clearSharedCosts_detachesDanglingSharedCostLinks_onSurvivingRecords() =
        runTest {
            val database = inMemoryDatabase()
            seedRecord(database, "rec-1", "SHARED_COST", "sc-1")
            val repo = SqlDelightClearDataRepository(database, Dispatchers.Unconfined)

            assertTrue(repo.clearSharedCosts() is Result.Success)

            val row = database.financeRecordQueries.selectRecordById("rec-1").executeAsOne()
            assertEquals(null, row.tag_type)
        }

    @Test
    fun clearEvents_leavesUnrelatedTagsIntact() =
        runTest {
            val database = inMemoryDatabase()
            seedRecord(database, "rec-1", "DEBT", "loan-1")
            val repo = SqlDelightClearDataRepository(database, Dispatchers.Unconfined)

            assertTrue(repo.clearEvents() is Result.Success)

            val row = database.financeRecordQueries.selectRecordById("rec-1").executeAsOne()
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
            seedRecord(database, "rec-1", "PLAN", "plan-1")
            val repo = SqlDelightClearDataRepository(database, Dispatchers.Unconfined)

            assertTrue(repo.clearAll() is Result.Success)

            assertTrue(
                database.financeRecordQueries
                    .selectAllRecords()
                    .executeAsList()
                    .isEmpty(),
            )
        }
}
