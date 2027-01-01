package com.arduia.expense.feature.loan

import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.domain.LoanId
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.Participant
import com.arduia.expense.domain.ParticipantId
import com.arduia.expense.domain.PersonLedger
import com.arduia.expense.domain.SharedCost
import com.arduia.expense.domain.SharedCostId
import com.arduia.expense.domain.SplitStrategy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** REQ-SHC-3 R7, R12-R16 · C1, C6, C13-C17. */
class FromSplitsTest {
    private val usd = CurrencyCode("USD")

    private fun person(
        id: String,
        name: String,
        isFriend: Boolean = false,
    ) = Participant(ParticipantId(id), name, isFriend = isFriend)

    private fun split(
        id: String,
        at: Long,
        vararg others: Participant,
        payer: String? = null,
        paid: Set<String> = emptySet(),
    ) = SharedCost(
        id = SharedCostId(id),
        title = id,
        total = Money(Amount(3_000L * (others.size + 1)), usd),
        participants = listOf(person("me-$id", "You")) + others,
        splitStrategy = SplitStrategy.EqualSplit,
        recordedAtEpochMillis = at,
        payerId = payer?.let(::ParticipantId),
        settledParticipantIds = paid.map(::ParticipantId).toSet(),
    )

    private fun data(
        vararg splits: SharedCost,
        loans: List<Loan> = emptyList(),
        friends: List<Friend> = emptyList(),
    ) = PeopleData(
        PersonLedger.build(splits.toList(), loans, emptyList()),
        emptyList(),
        friends = friends,
        splits = splits.toList(),
    )

    private val dinner = split("dinner", 3, person("b", "Ben", true), person("m", "Mira"), person("p4", "Person 4"))
    private val taxi = split("taxi", 2, person("p2", "Person 2"))
    private val concert = split("concert", 1, person("l", "Lena"), payer = "l")

    @Test
    fun everyOpenShareOfSomebodyWhoIsNoFriendNewestBillFirstInTheOrderOfTheBill() {
        val rows = FromSplits.rows(data(concert, taxi, dinner))
        assertEquals(listOf("Mira", "Person 4", "Person 2", "Lena"), rows.map { it.name })
        assertEquals(listOf(true, true, true, false), rows.map { it.isOwedToYou })
        assertEquals(listOf("m", "p4", "p2", "me-concert"), rows.map { it.paidShareId })
        assertEquals(listOf(2, 1, 1), FromSplits.byBill(rows).map { it.rows.size })
    }

    @Test
    fun oneNameOnTwoBillsIsNeverAddedUp() {
        val rows = FromSplits.rows(data(split("a", 2, person("m1", "Mira")), split("b", 1, person("m2", "Mira"))))
        assertEquals(listOf(3_000L, 3_000L), rows.map { it.money.amount.valueInCents })
    }

    @Test
    fun aPaidShareIsGone() {
        val paid = split("taxi", 2, person("p2", "Person 2"), paid = setOf("p2"))
        assertTrue(FromSplits.rows(data(paid)).isEmpty())
    }

    @Test
    fun filterAndSearchCoverTheGroup() {
        val rows = FromSplits.rows(data(concert, taxi, dinner))
        assertEquals(listOf("Lena"), FromSplits.matching(rows, FriendFilter.YOU_OWE).map { it.name })
        assertEquals(3, FromSplits.matching(rows, FriendFilter.OWES_YOU).size)
        assertTrue(FromSplits.matching(rows, FriendFilter.SETTLED).isEmpty())
        assertEquals(listOf("Mira"), FromSplits.matching(rows, FriendFilter.ALL, " mi ").map { it.name })
    }

    @Test
    fun somebodyJustAddedStaysInPlaceAndNotInBothLists() {
        val added = split("dinner", 3, person("b", "Ben", true), person("m", "Mira", true), person("p4", "Person 4"))
        val now = data(concert, taxi, added, friends = listOf(Friend("f", "Mira")))
        val rows = FromSplits.rows(now, setOf("m"))
        assertEquals(listOf("Mira", "Person 4", "Person 2", "Lena"), rows.map { it.name })
        assertEquals(listOf(true, false, false, false), rows.map { it.isFriend })
        assertEquals(setOf("mira"), FromSplits.newFriendsHere(now, setOf("m")))
        assertEquals(listOf("Person 4", "Person 2", "Lena"), FromSplits.rows(now).map { it.name })
    }

    @Test
    fun somebodyWhoJoinedAFriendFromBeforeIsInThatFriendsRowOnly() {
        val added = split("dinner", 3, person("m", "Mira", true))
        val loan = Loan(LoanId("x"), "Mira", Money(Amount(500), usd), LoanDirection.OWED_TO_ME, recordedAtEpochMillis = 0)
        val now = data(added, loans = listOf(loan), friends = listOf(Friend("f", "Mira")))
        assertTrue(FromSplits.newFriendsHere(now, setOf("m")).isEmpty())
        assertTrue(FromSplits.rows(now, setOf("m")).isEmpty())
    }

    @Test
    fun theFriendsListAndTheSamePersonQuestionLeaveThemOut() =
        runTest {
            val mirah = split("lunch", 4, person("x", "Mirah"))
            val friends = listOf(Friend("f", "Mira"), Friend("g", "Ken"))
            val observe =
                ObservePeopleUseCase(
                    flowOf(listOf(mirah, dinner)),
                    flowOf(emptyList()),
                    flowOf(emptyList()),
                    flowOf(emptyList()),
                    flowOf(friends),
                )
            val seen = observe().first()
            assertTrue(seen.pendingPairs.isEmpty())
            assertEquals(listOf("Ben", "Ken", "Mira"), PeopleModel.friends(seen.ledger, friends, 0, usd).map { it.name })
        }

    @Test
    fun theRequestOfARowNamesTheBillAndTheFriendsOnIt() {
        val mira = FromSplits.rows(data(dinner)).first()
        val request = mira.toRequest(7)
        assertEquals("m", request.bill?.shareId)
        assertEquals("dinner", request.bill?.title)
        assertEquals(setOf("ben"), request.friendKeysOnBill)
    }
}
