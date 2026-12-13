package com.arduia.expense.storage.repository

import com.arduia.expense.data.FriendDeleteResult
import com.arduia.expense.data.FriendDraft
import com.arduia.expense.data.FriendSaveResult
import com.arduia.expense.data.PhotoChange
import com.arduia.expense.data.Result
import com.arduia.expense.domain.FriendError
import com.arduia.expense.domain.FriendField
import kotlinx.coroutines.runBlocking
import org.junit.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** REQ-PRD-3 R2, R5, R6, R9, R10, R15 — friends against the real schema. */
class SqlDelightFriendRepositoryTest {
    private val db = inMemoryDatabase()
    private var seq = 0
    private val repo = SqlDelightFriendRepository(db, newId = { "f${seq++}" })

    private fun <T> ok(r: Result<T>): T = (r as Result.Success).data

    private suspend fun saved(name: String) = (ok(repo.create(FriendDraft(name))) as FriendSaveResult.Saved).friend

    @Test
    fun createStoresTrimmedFriendWithInfo() =
        runBlocking {
            val r = ok(repo.create(FriendDraft(" Aiko ", avatarIndex = 3, phone = "+95 9", email = "a@b.co", note = "  ")))
            val f = (r as FriendSaveResult.Saved).friend
            assertEquals("Aiko", f.name)
            assertEquals(3, f.avatarIndex)
            assertEquals("+95 9", f.phone)
            assertNull(f.note)
        }

    @Test
    fun duplicateNameIsInvalid() =
        runBlocking {
            saved("Aiko")
            val r = ok(repo.create(FriendDraft("  aiko")))
            assertEquals(FriendError.NAME_TAKEN, (r as FriendSaveResult.Invalid).errors[FriendField.NAME])
        }

    @Test
    fun photoRoundTripAndRemove() =
        runBlocking {
            val f = (ok(repo.create(FriendDraft("Ken"), photo = byteArrayOf(1, 2, 3))) as FriendSaveResult.Saved).friend
            assertTrue(f.hasPhoto)
            assertContentEquals(byteArrayOf(1, 2, 3), ok(repo.photo(f.id)))
            ok(repo.update(f.id, FriendDraft("Ken"), PhotoChange.Remove))
            assertNull(ok(repo.photo(f.id)))
            assertEquals(false, ok(repo.getById(f.id))!!.hasPhoto)
        }

    @Test
    fun renameRewritesLoansPaymentsAndSplits() =
        runBlocking {
            val f = saved("Aiko")
            db.debtQueries.insertDebt("d1", "aiko", 1000, "USD", 0, null, 0, null, 1, 0)
            db.settlementQueries.insertSettlement("s1", "aiko", 500, "USD", 1, 2, null)
            db.sharedCostQueries.insertSharedCost(
                "c1",
                "Dinner",
                3000,
                "USD",
                1,
                """[{"id":"p1","name":"Aiko"},{"id":"p2","name":"Me"}]""",
                null,
                0,
                0,
                null,
                "[]",
                null,
            )
            val r = ok(repo.update(f.id, FriendDraft("Aiko Tanaka")))
            assertIs<FriendSaveResult.Saved>(r)
            assertEquals(
                "Aiko Tanaka",
                db.debtQueries
                    .selectDebtById("d1")
                    .executeAsOne()
                    .person_name,
            )
            assertEquals(
                "aiko tanaka",
                db.settlementQueries
                    .selectAllSettlements()
                    .executeAsList()
                    .single()
                    .person_key,
            )
            assertTrue(
                db.sharedCostQueries
                    .selectSharedCostById("c1")
                    .executeAsOne()
                    .participants_json
                    .contains("Aiko Tanaka"),
            )
            assertEquals(3, ok(repo.recordCount(f.id)))
        }

    @Test
    fun deleteBlockedWithRecordsAllowedWithout() =
        runBlocking {
            val withLoan = saved("Aiko")
            val free = saved("Ken")
            db.debtQueries.insertDebt("d1", "Aiko", 1000, "USD", 0, null, 0, null, 1, 0)
            assertEquals(FriendDeleteResult.HasRecords(1), ok(repo.delete(withLoan.id)))
            assertNotNull(ok(repo.getById(withLoan.id)))
            assertEquals(FriendDeleteResult.Deleted, ok(repo.delete(free.id)))
            assertNull(ok(repo.getById(free.id)))
        }

    @Test
    fun deleteRemovesPhotoAndLeavesTombstone() =
        runBlocking {
            val f = (ok(repo.create(FriendDraft("Ken"), photo = byteArrayOf(9))) as FriendSaveResult.Saved).friend
            ok(repo.delete(f.id))
            assertNull(db.friendQueries.selectPhoto(f.id).executeAsOneOrNull())
            assertTrue(
                db.peopleTombstoneQueries
                    .selectPeopleTombstones()
                    .executeAsList()
                    .any { it.kind == "FRIEND" && it.id == f.id },
            )
        }

    @Test
    fun linkAllCreatesOneFriendPerPersonWithLatestSpellingAndIsIdempotent() =
        runBlocking {
            db.debtQueries.insertDebt("d1", "aiko", 1000, "USD", 0, null, 0, null, 1, 0)
            db.debtQueries.insertDebt("d2", "Aiko  ", 1000, "USD", 0, null, 0, null, 5, 0)
            db.sharedCostQueries.insertSharedCost(
                "c1",
                "Dinner",
                3000,
                "USD",
                3,
                """[{"id":"p0","name":"You"},{"id":"p1","name":"Ben"},{"id":"p2","name":"AIKO"}]""",
                null,
                0,
                0,
                null,
                "[]",
                null,
            )
            assertEquals(2, ok(repo.linkAll()))
            val names = ok(repo.getAll()).map { it.name }.sorted()
            assertEquals(listOf("Aiko", "Ben"), names)
            assertEquals(0, ok(repo.linkAll()))
        }

    @Test
    fun ensureReturnsExistingOrCreates() =
        runBlocking {
            val a = ok(repo.ensure(" Mia "))
            val b = ok(repo.ensure("mia"))
            assertEquals(a.id, b.id)
            assertEquals(1, ok(repo.getAll()).size)
        }
}
