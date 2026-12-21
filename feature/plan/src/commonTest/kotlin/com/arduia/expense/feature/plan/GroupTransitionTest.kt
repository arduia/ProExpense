package com.arduia.expense.feature.plan

import com.arduia.expense.domain.FundEntry
import com.arduia.expense.domain.FundPayment
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanPerson
import com.arduia.expense.domain.PlanType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// REQ-PLN-4 S5, S8 — group money and the fund mark; state matrix: fund left never goes past what was paid.
@OptIn(ExperimentalCoroutinesApi::class)
class GroupTransitionTest {
    private val planId = PlanId("g")
    private val plan = Plan(planId, "Penang", PlanType.GROUP, usd, 30_000)
    private val people = listOf(ME_KEY, "min").map { PlanPerson(planId, it, holdsFund = it == ME_KEY) }
    private val fund = listOf(FundEntry("f1", planId, "min", 10_000, "s1"))

    @Test
    fun spentIsEveryLinkedExpenseAndFundLeftIsPutInMinusPaid() {
        val linked = listOf(record("g", 6_000, at = 1), record("g", 2_000, at = 2))
        val snap = GroupSnapshot(planId, people, fund, listOf(FundPayment(linked[0].id.value, planId)))
        val m = groupMoney(plan, snap, linked)
        assertEquals(8_000L, m.spentCents)
        assertEquals(10_000L, m.putInCents)
        assertEquals(6_000L, m.paidFromFundCents)
        assertEquals(4_000L, m.fundLeftCents)
    }

    @Test
    fun aMarkOnARecordNoLongerLinkedIsIgnored() {
        val linked = listOf(record("g", 2_000, at = 2))
        val snap = GroupSnapshot(planId, people, fund, listOf(FundPayment("gone", planId)))
        assertEquals(0L, groupMoney(plan, snap, linked).paidFromFundCents)
        assertTrue(snap.paidRecordIds(linked).isEmpty())
    }

    @Test
    fun aFriendWithMoneyPutInIsInUse() {
        val snap = GroupSnapshot(planId, people, fund)
        assertTrue(snap.isInUse("min"))
        assertTrue(!snap.isInUse("su"))
        assertEquals(10_000L, snap.putInBy("min"))
    }

    @Test
    fun markingAnExpenseUpdatesTheSnapshotWithoutDroppingPeopleOrFund() =
        runTest {
            val group = FakeGroup()
            group.people.value = people
            group.fund.value = fund
            val seen = mutableListOf<Map<PlanId, GroupSnapshot>>()
            val job = launch(UnconfinedTestDispatcher(testScheduler)) { GroupObserver(group).observe(listOf(planId)).toList(seen) }
            group.addFundPayment(FundPayment("r1", planId))
            group.deleteFundPayment("r1")
            job.cancel()
            assertEquals(listOf(0, 1, 0), seen.map { it.getValue(planId).payments.size })
            assertTrue(seen.all { it.getValue(planId).people.size == 2 && it.getValue(planId).putInCents == 10_000L })
        }
}
