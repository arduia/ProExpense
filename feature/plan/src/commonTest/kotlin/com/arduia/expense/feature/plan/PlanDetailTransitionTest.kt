package com.arduia.expense.feature.plan

import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FundEntry
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanPerson
import com.arduia.expense.domain.PlanRate
import com.arduia.expense.domain.PlanStatus
import com.arduia.expense.domain.PlanType
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// REQ-PLN-5 state matrix: every change to an open plan goes from one complete page to the next.
class PlanDetailTransitionTest {
    private val pid = PlanId("g1")
    private val plan = Plan(pid, "Penang", PlanType.GROUP, usd, 100_000L)
    private val plans = FakePlans(listOf(plan))
    private val records = SlowRecords()
    private val group = FakeGroup()
    private val observe = ObservePlanDetail(plans, records, NoItems, group)

    /** Every page emitted after the first complete one; each must be complete and of this plan. */
    private suspend fun TestScope.pagesAfter(change: suspend () -> Unit): List<PlanDetail> {
        val seen = mutableListOf<PlanDetailState>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) { observe(pid).toList(seen) }
        records.rows.emit(listOf(record("g1", 500)))
        val before = seen.size
        change()
        job.cancel()
        val after = seen.drop(before)
        assertTrue(after.isNotEmpty(), "the change must reach the page")
        assertTrue(after.all { it is PlanDetailState.Loaded }, "no loading or empty page in between: $after")
        return after.map { (it as PlanDetailState.Loaded).detail }
    }

    @Test
    fun anAddedMovedOrDeletedExpenseGoesStraightToTheNewList() =
        runTest {
            val pages =
                pagesAfter {
                    records.rows.emit(listOf(record("g1", 500), record("g1", 700)))
                    records.rows.emit(listOf(record("g1", 700)))
                }

            assertEquals(listOf(2, 1), pages.map { it.linked.size })
        }

    @Test
    fun closingAndReopeningKeepsTheExpensesOnScreen() =
        runTest {
            val pages =
                pagesAfter {
                    plans.upsert(plan.copy(status = PlanStatus.CLOSED))
                    plans.upsert(plan)
                }

            assertEquals(listOf(PlanStatus.CLOSED, PlanStatus.ACTIVE), pages.map { it.plan.status })
            assertTrue(pages.all { it.linked.size == 1 })
        }

    @Test
    fun aRaisedLimitReplacesTheOldOneWithoutAPause() =
        runTest {
            val pages = pagesAfter { plans.upsert(plan.copy(limitCents = 200_000L)) }

            assertEquals(listOf<Long?>(200_000L), pages.map { it.plan.limitCents })
            assertEquals(1, pages.single().linked.size)
        }

    @Test
    fun aRemovedFundEntryNeverShowsAnEmptyHistoryOnTheWay() =
        runTest {
            group.setPeople(pid, listOf(PlanPerson(pid, "me", true), PlanPerson(pid, "min")))
            group.fund.value = listOf(FundEntry("f1", pid, "min", 100), FundEntry("f2", pid, "min", 200))

            val pages = pagesAfter { group.fund.value = group.fund.value.filterNot { it.id == "f1" } }

            assertEquals(listOf(listOf("f2")), pages.map { page -> page.group.fund.map { it.id } })
        }

    @Test
    fun aSavedRateArrivesWithTheNewTotalInTheSameStep() =
        runTest {
            val pages = pagesAfter { plans.rates.value = listOf(PlanRate(pid, CurrencyCode("THB"), 30_000L)) }

            assertEquals(listOf(1), pages.map { it.rates.size })
            assertEquals(1, pages.single().linked.size)
        }
}
