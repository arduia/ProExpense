package com.arduia.expense.feature.plan

import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanPerson
import com.arduia.expense.domain.PlanType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// REQ-PLN-3 G5–G7 state matrix: "All settled" shows only once the data has settled as settled — never in between.
@OptIn(ExperimentalCoroutinesApi::class)
class GroupTransitionTest {
    private val usd = CurrencyCode("USD")
    private val planId = PlanId("g1")
    private val plans = FakePlans(listOf(Plan(planId, "Penang", PlanType.GROUP, usd)))
    private val costs = FakeSharedCosts()
    private val group = FakeGroup()
    private val expenses = GroupExpenseUseCases(plans, costs, now = { 1L })
    private val names = mapOf(ME_KEY to "You", "min" to "Min", "su" to "Su")

    private fun TestScope.observe(
        ids: List<PlanId>,
        into: MutableList<Map<PlanId, GroupSnapshot>>,
    ) = launch(UnconfinedTestDispatcher(testScheduler)) { GroupObserver(group, costs).observe(ids).toList(into) }

    @Test
    fun addingAnExpenseNeverShowsAllSettledWithCostsPresent() =
        runTest {
            group.people.value = listOf(ME_KEY, "min", "su").map { PlanPerson(planId, it, holdsFund = it == ME_KEY) }
            val seen = mutableListOf<Map<PlanId, GroupSnapshot>>()
            val job = observe(listOf(planId), seen)
            assertTrue(
                seen
                    .last()
                    .getValue(planId)
                    .balances.allSettled,
            )

            expenses.addEqual(planId, names, "Taxi", 9_000, "min")
            job.cancel()

            val withCosts = seen.map { it.getValue(planId) }.filter { it.costs.isNotEmpty() }
            assertTrue(withCosts.isNotEmpty())
            assertTrue(withCosts.all { !it.balances.allSettled && it.balances.groupTotalCents == 9_000L })
        }

    @Test
    fun settlingEveryPairEndsAllSettledWithoutAnEmptyFlash() =
        runTest {
            group.people.value = listOf(ME_KEY, "min").map { PlanPerson(planId, it, holdsFund = it == ME_KEY) }
            expenses.addEqual(planId, mapOf(ME_KEY to "You", "min" to "Min"), "Taxi", 10_000, "min")
            val seen = mutableListOf<Map<PlanId, GroupSnapshot>>()
            val job = observe(listOf(planId), seen)
            val owes =
                seen
                    .last()
                    .getValue(planId)
                    .balances.owes
                    .single()
            assertEquals(5_000, owes.cents)

            group.addPairSettlement(
                com.arduia.expense.domain
                    .PairSettlement("s1", planId, owes.fromKey, owes.toKey, 5_000),
            )
            job.cancel()
            val settled =
                seen.map {
                    it
                        .getValue(planId)
                        .balances.owes.size
                }
            assertEquals(listOf(1, 0), settled)
        }

    @Test
    fun observerWithNoGroupsEmitsAnEmptyMap() =
        runTest {
            val seen = mutableListOf<Map<PlanId, GroupSnapshot>>()
            val job = observe(emptyList(), seen)
            job.cancel()
            assertEquals(listOf(emptyMap()), seen)
        }
}
