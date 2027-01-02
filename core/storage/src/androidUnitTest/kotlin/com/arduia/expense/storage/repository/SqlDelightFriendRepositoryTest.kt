package com.arduia.expense.storage.repository

import com.arduia.expense.data.FriendDeleteResult
import com.arduia.expense.data.FriendDraft
import com.arduia.expense.data.FriendSaveResult
import com.arduia.expense.data.PhotoChange
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FriendError
import com.arduia.expense.domain.FriendField
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.domain.LoanId
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.Participant
import com.arduia.expense.domain.ParticipantId
import com.arduia.expense.domain.Settlement
import com.arduia.expense.domain.SettlementDirection
import com.arduia.expense.domain.SharedCost
import com.arduia.expense.domain.SharedCostId
import com.arduia.expense.domain.SplitStrategy
import kotlinx.coroutines.runBlocking
import org.junit.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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

    private fun usd(cents: Long) = Money(Amount(cents), CurrencyCode("USD"))

    private fun loan(
        id: String,
        person: String,
        at: Long,
    ) = db.transaction {
        db.writeLoan(Loan(LoanId(id), person, usd(1000), LoanDirection.OWED_TO_ME, recordedAtEpochMillis = at))
    }

    private fun split(
        id: String,
        vararg names: String,
    ) = db.transaction {
        val people = names.mapIndexed { i, name -> Participant(ParticipantId("p$i"), name, isFriend = i > 0) }
        db.writeSplit(SharedCost(SharedCostId(id), "Dinner", usd(3000), people, SplitStrategy.EqualSplit, 3))
    }

    @Test
    fun somebodyWithALoanWhoIsAddedAsAFriendKeepsTheLoan() =
        runBlocking {
            loan("d1", "aiko", 1)
            val friend = saved("Aiko")
            assertEquals(1, ok(repo.recordCount(friend.id)))
            assertEquals(
                "Aiko",
                db.loanQueries
                    .selectLoanById("d1")
                    .executeAsOne()
                    .person_name,
            )
            assertEquals(
                listOf(friend.id),
                db.personQueries
                    .selectLivePeople()
                    .executeAsList()
                    .map { it.id },
            )
        }

    // C28: a deleted name can be used again by somebody else.
    @Test
    fun aDeletedNameCanBeUsedByAnotherFriend() =
        runBlocking {
            val rob = saved("Rob")
            val bob = saved("Bob")
            ok(repo.delete(rob.id))
            ok(repo.update(bob.id, FriendDraft("Rob")))
            assertEquals(listOf(bob.id to "Rob"), ok(repo.getAll()).map { it.id to it.name })
        }

    // C29: the same friend added on two phones is one friend with everything from both.
    @Test
    fun twoFriendsOfOneNameBecomeOneWithTheirLoansAndDetails() =
        runBlocking {
            val here = (ok(repo.create(FriendDraft("Rob", phone = "1"))) as FriendSaveResult.Saved).friend
            loan("d1", "Rob", 1)
            db.personQueries.upsertFriend("a-there", "Rob", "rob", 4, null, "rob@b.co", null)
            db.personQueries.upsertPhoto(here.id, byteArrayOf(7))
            db.loanQueries.upsertLoan("d2", "a-there", 500, "USD", 0, null, 0, 0, 2, null)

            db.transaction { People(db).joinSameNames() }

            val rob = ok(repo.getAll()).single()
            assertEquals("a-there", rob.id)
            assertEquals("1", rob.phone)
            assertEquals("rob@b.co", rob.email)
            assertTrue(rob.hasPhoto)
            assertEquals(2, ok(repo.recordCount(rob.id)))
        }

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
            loan("d1", "aiko", 1)
            SqlDelightSettlementRepository(db)
                .record(Settlement("s1", "aiko", usd(500), SettlementDirection.THEY_PAID_ME, 2))
            split("c1", "You", "Aiko")
            val r = ok(repo.update(f.id, FriendDraft("Aiko Tanaka")))
            assertIs<FriendSaveResult.Saved>(r)
            assertEquals(
                "Aiko Tanaka",
                db.loanQueries
                    .selectLoanById("d1")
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
            assertEquals(
                listOf("You", "Aiko Tanaka"),
                db.splitQueries
                    .selectSplitById("c1")
                    .executeAsList()
                    .map { it.person_name },
            )
            assertEquals(3, ok(repo.recordCount(f.id)))
        }

    @Test
    fun deleteBlockedWithRecordsAllowedWithout() =
        runBlocking {
            val withLoan = saved("Aiko")
            val free = saved("Ken")
            loan("d1", "Aiko", 1)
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
            assertNull(db.personQueries.photoOf(f.id))
            assertTrue(
                db.syncQueries
                    .selectDeletedPersons()
                    .executeAsList()
                    .any { it.id == f.id },
            )
        }

    @Test
    fun linkAllCreatesOneFriendPerPersonWithLatestSpellingAndIsIdempotent() =
        runBlocking {
            loan("d1", "aiko", 1)
            loan("d2", "Aiko  ", 5)
            loan("d3", "Ben", 2)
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

    // REQ-PRD-3 R27, C35: also somebody who was only on a loan; a friend keeps their picture.
    @Test
    fun ensureGivesANewFriendAnAvatarNobodyHas() =
        runBlocking {
            loan("d1", "Mia", 1)
            val ben = ok(repo.ensure("Ben"))
            val mia = ok(repo.ensure("Mia"))
            val aiko = ok(repo.ensure("Aiko"))
            val avatars = listOf(ben, mia, aiko).map { it.avatarIndex }
            assertFalse(null in avatars)
            assertEquals(3, avatars.toSet().size)
            assertEquals(1, ok(repo.recordCount(mia.id)))
            assertEquals(ben.avatarIndex, ok(repo.ensure("ben")).avatarIndex)
        }
}
