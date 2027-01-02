package com.arduia.expense.storage.repository

import com.arduia.expense.data.FriendDraft
import com.arduia.expense.data.FriendSaveResult
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.domain.LoanId
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.Participant
import com.arduia.expense.domain.ParticipantId
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.domain.SharedCost
import com.arduia.expense.domain.SharedCostId
import com.arduia.expense.domain.SplitStrategy
import com.arduia.expense.storage.mapping.parseParticipantsJson
import com.arduia.expense.storage.mapping.toParticipantsJson
import kotlinx.coroutines.Dispatchers.Unconfined
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs

// Two connected friends may have the same name; nothing of one may ever land on the other.
class SameNameFriendsTest {
    private val db = inMemoryDatabase()
    private val records = SqlDelightFinanceRecordRepository(db, Unconfined)
    private val loans = SqlDelightLoanRepository(db, records, Unconfined)
    private val splits = SqlDelightSharedCostRepository(db, records, Unconfined)
    private val friends = SqlDelightFriendRepository(db, Unconfined)
    private val usd = CurrencyCode("USD")
    private val key = PersonKey.ofAccount("Ken", "ab12cd34ef56")

    private fun <T> ok(result: Result<T>): T = (result as Result.Success).data

    private fun loan(
        id: String,
        separateKey: String?,
    ) = Loan(LoanId(id), "Ken", Money(Amount(500), usd), LoanDirection.OWED_TO_ME, separateKey = separateKey)

    private fun twoKens() {
        db.writeFriend("k1", FriendDraft("Ken"))
        db.writeFriend("k2", FriendDraft("Ken"), key)
    }

    @Test
    fun aLoanStaysWithItsFriendAlsoAfterAnEdit() =
        runTest {
            twoKens()
            ok(loans.upsert(loan("a", null)))
            ok(loans.upsert(loan("b", key)))
            ok(loans.upsert(ok(loans.getById(LoanId("b")))!!.copy(note = "Taxi")))
            val stored = ok(loans.getAll()).associate { it.id.value to it.personKey }
            assertEquals(mapOf("a" to "ken", "b" to key), stored)
            assertEquals(listOf(1, 1), listOf("k1", "k2").map { ok(friends.recordCount(it)) })
        }

    @Test
    fun aSplitWithBothKeepsThemApart() =
        runTest {
            twoKens()
            val people =
                listOf(
                    Participant(ParticipantId("1"), "You"),
                    Participant(ParticipantId("2"), "Ken", isFriend = true),
                    Participant(ParticipantId("3"), "Ken", isFriend = true, separateKey = key),
                )
            val cost = SharedCost(SharedCostId("s"), "Dinner", Money(Amount(900), usd), people, SplitStrategy.EqualSplit, 1)
            db.transaction { db.writeSplit(cost) }
            val stored = ok(splits.getById(SharedCostId("s")))!!
            assertEquals(listOf("ken", key), stored.participants.drop(1).map { it.personKey })
        }

    @Test
    fun joiningSameNamesLeavesThemTwoFriends() =
        runTest {
            twoKens()
            ok(friends.linkAll())
            assertEquals(listOf("ken", key), ok(friends.getAll()).map { it.key })
        }

    @Test
    fun aBackupKeepsThemApart() {
        val both = listOf(loan("a", null), loan("b", key))
        assertEquals(listOf("ken", key), PeopleCsv.parseLoans(PeopleCsv.loansToCsv(both)).map { it.personKey })
        assertFalse(PeopleCsv.PERSON_KEY in PeopleCsv.loansToCsv(both.take(1)), "the file is as before for everybody else")
        val kens = listOf(Friend("k1", "Ken"), Friend("k2", "Ken", note = "Work", separateKey = key))
        assertEquals(listOf("ken", key), FriendCsv.parse(FriendCsv.toCsv(kens)).map { it.key })
        assertEquals(FriendCsv.HEADER, FriendCsv.toCsv(kens.take(1)).lines().first())
        val people = listOf(Participant(ParticipantId("2"), "Ken", isFriend = true), Participant(ParticipantId("3"), "Ken", key))
        assertEquals(people, parseParticipantsJson(people.toParticipantsJson()))
    }

    @Test
    fun renamingTheSecondOneKeepsTheirRecords() =
        runTest {
            twoKens()
            ok(loans.upsert(loan("a", null)))
            ok(loans.upsert(loan("b", key)))
            assertIs<FriendSaveResult.Saved>(ok(friends.update("k2", FriendDraft("Kenny"))))
            val names = ok(loans.getAll()).associate { it.id.value to it.personName }
            assertEquals(mapOf("a" to "Ken", "b" to "Kenny"), names)
            assertIs<FriendSaveResult.Saved>(ok(friends.update("k2", FriendDraft("Ken"))))
            assertEquals(key, ok(friends.getById("k2"))?.key)
        }
}
