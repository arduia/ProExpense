package com.arduia.expense.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** REQ-PRD-6 R5, R7: what a shared cost holds, and that nothing else is read from strangers' phones. */
class SharedContentTest {
    private val ken = SharedPerson(1, "Ken", avatarIndex = 3)
    private val maya = SharedPerson(2, "Maya", tag = "0a0b0c0d", putInCents = 10_000)
    private val su = SharedPerson(3, "စု")

    private fun bill(
        at: Long,
        shares: List<SharedShare> = listOf(SharedShare(1, 3_600), SharedShare(2, 3_600), SharedShare(3, 3_600, paidCents = 3_100)),
        payer: Long = 1,
    ) = SharedBill("Bill $at", at, 10_800, "USD", payer, shares)

    private fun content(
        bills: List<SharedBill> = listOf(bill(1)),
        kind: SharedKind = SharedKind.GROUP,
        people: List<SharedPerson> = listOf(ken, maya, su),
    ) = SharedContent(
        costTag = "0011223344556677",
        kind = kind,
        title = "Penang weekend",
        currencyCode = "USD",
        atEpochMillis = 1_798_900_000_000,
        people = people,
        bills = bills,
        spentCents = bills.sumOf { it.cents },
        fund = SharedFund(1, 30_000, 15_000),
    )

    private fun reopened(content: SharedContent) =
        assertIs<SharedContentFormat.Opened.Content>(SharedContentFormat.open(SharedContentFormat.render(content))).content

    @Test
    fun aCostComesBackAsItWas() {
        val expenses = listOf(SharedBill("Dinner", 5, 15_000, "USD", isFromFund = true), SharedBill("Taxi", 6, 900, "MYR"))
        val sent =
            content(expenses + bill(7)).copy(leftOut = 4, leftOutDebts = listOf(SharedDebt(3, 1, 250, "EUR")))
        assertEquals(sent, reopened(sent))
        val nobodyHoldsIt = sent.copy(fund = SharedFund(null, 1, 0))
        assertEquals(nobodyHoldsIt, reopened(nobodyHoldsIt))
        assertNull(reopened(sent.copy(fund = null)).fund)
    }

    @Test
    fun theLargestAmountFits() {
        val large = bill(1, listOf(SharedShare(2, 99_999_999_999))).copy(cents = 99_999_999_999)
        assertEquals(large, reopened(content(listOf(large))).bills.single())
    }

    @Test
    fun aPayerOwesNothingAndOnlyTheRestIsOpen() {
        assertEquals(listOf(SharedDebt(2, 1, 3_600, "USD"), SharedDebt(3, 1, 500, "USD")), content().debts())
    }

    // C24
    @Test
    fun aFriendCanOweAnotherFriend() {
        val byMaya = bill(1, listOf(SharedShare(3, 500), SharedShare(2, 700)), payer = 2)
        assertEquals(listOf(SharedDebt(3, 2, 500, "USD")), content(listOf(byMaya)).debts())
    }

    // C7
    @Test
    fun aGroupThatIsTooLargeKeepsItsBalancesAndItsNewestBills() {
        val whole = content(List(60) { bill(it.toLong()) })
        val limit = SharedContentFormat.render(whole).size / 3
        val cut = assertNotNull(whole.fitting { SharedContentFormat.render(it).size <= limit })
        assertTrue(cut.bills.size in 10..59)
        assertEquals(60, cut.bills.size + cut.leftOut)
        assertEquals((59L downTo 60L - cut.bills.size).toList(), cut.bills.map { it.atEpochMillis })
        assertEquals(whole.debts().toSet(), cut.debts().toSet())
        assertEquals(whole.spentCents, cut.spentCents)
        assertEquals(cut, reopened(cut))
    }

    @Test
    fun aSplitKeepsItsBillAndShortensNames() {
        val long = content(people = listOf(ken, maya, su.copy(name = "S".repeat(40))), kind = SharedKind.SPLIT)
        val cut = assertNotNull(long.fitting { SharedContentFormat.render(it).size <= SharedContentFormat.render(long).size - 10 })
        assertEquals(long.bills, cut.bills)
        assertEquals("S".repeat(20), cut.people.last().name)
        assertEquals(long, long.fitting { true })
        assertNull(long.fitting { false })
    }

    @Test
    fun anythingElseIsRefusedAndNeverThrows() {
        val good = SharedContentFormat.render(content())
        assertEquals(SharedContentFormat.Opened.Newer, SharedContentFormat.open(good.copyOf().also { it[0] = 2 }))
        val broken = listOf(ByteArray(0), good + 0, good.copyOf().also { it[1] = 9 }) + good.indices.map { good.copyOf(it) }
        broken.forEach { assertEquals(SharedContentFormat.Opened.Unusable, SharedContentFormat.open(it)) }
        good.indices.forEach { at -> SharedContentFormat.open(good.copyOf().also { it[at] = (it[at] + 97).toByte() }) }
    }

    @Test
    fun aHiddenSignInATitleIsTakenOut() {
        assertEquals("Dinner", reopened(content().copy(title = "Din\u202Ener")).title)
    }
}
