package com.arduia.expense.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// REQ-SHC-3 R3, R4, R8–R10 · C7–C11, C27, C28.
class AddFriendCheckTest {
    private val usd = CurrencyCode("USD")
    private val mira = Friend("f1", "Mira")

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
    ) = SharedCost(
        id = SharedCostId(id),
        title = id,
        total = Money(Amount(6_000), usd),
        participants = listOf(person("me-$id", "You")) + others,
        splitStrategy = SplitStrategy.EqualSplit,
        recordedAtEpochMillis = at,
        payerId = payer?.let(::ParticipantId),
    )

    private fun check(
        name: String,
        shareId: String? = "here",
        onBill: Set<String> = emptySet(),
        friends: List<Friend> = emptyList(),
        splits: List<SharedCost> = emptyList(),
    ) = AddFriendCheck.check(name, shareId, onBill, friends, splits)

    @Test
    fun aNameNobodyElseHasIsSavedAtOnce() {
        val here = split("dinner", 1, person("here", "Mira"))
        assertEquals(AddFriendStep.SaveNow, check("Mira", splits = listOf(here)))
    }

    @Test
    fun theOtherBillsOfThatNameAreAskedAboutNewestFirst() {
        val splits =
            listOf(
                split("old", 1, person("s1", "mira ")),
                split("dinner", 2, person("here", "Mira")),
                split("new", 3, person("s3", "Mira"), payer = "s3"),
                split("other", 4, person("s4", "Mirah")),
            )
        val step = check("Mira", splits = splits) as AddFriendStep.AskBills
        assertEquals(listOf("s3", "s1"), step.others.map { it.shareId })
        assertEquals(listOf(false, true), step.others.map { it.isOwedToYou })
        assertEquals(listOf(3_000L, 3_000L), step.others.map { it.money.amount.valueInCents })
    }

    @Test
    fun aBillThatIsNotSavedYetAsksAboutEveryOtherOne() {
        val step = check("Mira", shareId = null, splits = listOf(split("old", 1, person("s1", "Mira"))))
        assertEquals(1, (step as AddFriendStep.AskBills).others.size)
    }

    @Test
    fun aFriendOfThatNameIsAskedAboutFirst() {
        val splits = listOf(split("old", 1, person("s1", "Mira")))
        assertEquals(AddFriendStep.AskSameFriend(mira), check("MIRA", friends = listOf(mira), splits = splits))
    }

    @Test
    fun aFriendAlreadyOnTheBillCannotJoinItAgain() {
        assertEquals(AddFriendStep.AlreadyOnBill(mira), check("Mira", onBill = setOf("mira"), friends = listOf(mira)))
    }

    @Test
    fun somebodyWithoutANameIsAskedForOne() {
        val kept = Friend("f2", "Person 2")
        val splits = listOf(split("old", 1, person("s1", "Person 2")))
        assertEquals(AddFriendStep.AskName, check("Person 2", friends = listOf(kept), splits = splits))
        assertEquals(AddFriendStep.AskName, check("  "))
    }

    @Test
    fun billsOfAFriendAreNotListed() {
        val splits = listOf(split("a", 1, person("s1", "Mira", isFriend = true)), split("b", 2, person("s2", "Mira")))
        assertEquals(listOf("s2"), AddFriendCheck.billsNamed("Mira", splits).map { it.shareId })
        assertTrue(AddFriendCheck.billsNamed("Person 2", splits).isEmpty())
    }

    @Test
    fun aBillBetweenTwoOthersOrAPaidOneIsNotOpen() {
        val mine = split("a", 1, person("s1", "Mira"))
        val paid = mine.copy(settledParticipantIds = setOf(ParticipantId("s1")))
        val others = split("b", 2, person("s2", "Mira"), person("s3", "Ben"), payer = "s3")
        val shares = AddFriendCheck.billsNamed("Mira", listOf(mine, paid, others))
        assertEquals(listOf(false, true, false), shares.map { it.isOpen })
        assertEquals(
            0L,
            shares
                .first()
                .money.amount.valueInCents,
        )
    }

    @Test
    fun aBillWhereAFriendHasTheSameNameIsNotListed() {
        val both = split("a", 1, person("s1", "Mira"), person("s2", "Mira", isFriend = true))
        assertTrue(AddFriendCheck.billsNamed("Mira", listOf(both)).isEmpty())
    }

    @Test
    fun onlyPersonAndANumberIsNoName() {
        assertTrue(UnnamedPerson.matches(" person  12 "))
        assertFalse(UnnamedPerson.matches("Person"))
        assertFalse(UnnamedPerson.matches("Person 4b"))
        assertFalse(UnnamedPerson.matches("Persona 4"))
    }
}
