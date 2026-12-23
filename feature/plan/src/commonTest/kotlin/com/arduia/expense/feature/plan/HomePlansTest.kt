package com.arduia.expense.feature.plan

import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanStatus
import com.arduia.expense.domain.PlanType
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

// REQ-HOME-4 R2, R3, R5–R7 (C11–C15).
class HomePlansTest {
    private val today = LocalDate(2026, 5, 25)
    private val eur = CurrencyCode("EUR")
    private val idr = CurrencyCode("IDR")

    private fun plan(
        id: String = "p",
        type: PlanType = PlanType.TRIP,
        start: String? = null,
        end: String? = null,
        limit: Long? = null,
        status: PlanStatus = PlanStatus.ACTIVE,
        archived: Boolean = false,
    ) = Plan(PlanId(id), id, type, eur, limit, start, end, status = status, archived = archived)

    private fun spent(
        daysAgo: Int,
        cents: Long?,
        currency: CurrencyCode = eur,
        at: Long = -daysAgo.toLong(),
    ) = PlanSpending(today.minus(DatePeriod(days = daysAgo)), at, currency, cents)

    private fun runs(
        plan: Plan,
        vararg spending: PlanSpending,
    ) = RunningPlans.isRunning(plan, spending.toList(), today)

    private fun names(vararg plans: Plan): List<String> {
        val summaries = plans.map { PlanSummary(it, 0, 0, null, 0) }
        return RunningPlans.of(summaries, { listOf(spent(0, 100)) }, today).map { it.plan.name }
    }

    @Test
    fun `C11 C15 a dated plan runs on its first and last day and stops the day after`() {
        assertTrue(runs(plan(start = "2026-05-25", end = "2026-05-30")))
        assertTrue(runs(plan(start = "2026-05-20", end = "2026-05-25")))
        assertFalse(runs(plan(start = "2026-05-20", end = "2026-05-24"), spent(0, 100)))
        assertFalse(runs(plan(start = "2026-05-26", end = "2026-05-30"), spent(0, 100)))
    }

    @Test
    fun `a plan without dates runs for seven days after an expense`() {
        assertTrue(runs(plan(), spent(6, 100)))
        assertFalse(runs(plan(), spent(7, 100)))
        assertFalse(runs(plan()))
        assertFalse(runs(plan(), spent(-1, 100)), "an expense dated tomorrow is not recent use")
    }

    @Test
    fun `closed and archived plans never run`() {
        assertFalse(runs(plan(start = "2026-05-01", end = "2026-05-31", status = PlanStatus.CLOSED)))
        assertFalse(runs(plan(start = "2026-05-01", end = "2026-05-31", archived = true)))
    }

    @Test
    fun `C14 the soonest end comes first and plans without dates come last`() {
        val order =
            names(
                plan("flat", PlanType.GROUP),
                plan("trip", start = "2026-05-01", end = "2026-06-10"),
                plan("wedding", PlanType.EVENT, "2026-05-01", "2026-05-28", limit = 100),
            )
        assertEquals(listOf("wedding", "trip", "flat"), order)
    }

    @Test
    fun `C11 a trip without a limit shows today the total and the average`() {
        val trip = plan(start = "2026-05-22", end = "2026-06-05")
        val f = PlanHomeFigures.of(trip, listOf(spent(3, 30_000), spent(1, 11_600), spent(0, 6_400)), today)
        assertEquals(6_400, f.todayCents)
        assertEquals(48_000, f.spentCents)
        assertEquals(12_000, f.averagePerDayCents)
        assertEquals(4, f.dayNumber)
        assertEquals(15, f.dayCount)
        assertNull(f.leftCents)
        assertNull(f.canSpendPerDayCents)
    }

    @Test
    fun `C12 a trip with a limit shows what is left and what can be spent a day`() {
        val trip = plan(start = "2026-05-22", end = "2026-06-05", limit = 120_000)
        val f = PlanHomeFigures.of(trip, listOf(spent(1, 48_000)), today)
        assertEquals(72_000, f.leftCents)
        assertEquals(6_000, f.canSpendPerDayCents)
    }

    @Test
    fun `C13 a group cost shows what is left of its budget and a limit can be passed`() {
        val flat = plan(type = PlanType.GROUP, limit = 90_000)
        assertEquals(18_600, PlanHomeFigures.of(flat, listOf(spent(2, 71_400)), today).leftCents)
        assertEquals(-1_000, PlanHomeFigures.of(flat, listOf(spent(2, 91_000)), today).leftCents)
    }

    @Test
    fun `an expense without a rate is left out of every figure`() {
        val f = PlanHomeFigures.of(plan(), listOf(spent(0, null, idr), spent(0, 500)), today)
        assertEquals(500, f.todayCents)
        assertEquals(500, f.spentCents)
    }

    @Test
    fun `C11 Add continues a trip in its latest currency and starts in the plan's`() {
        assertEquals(eur, nextExpenseCurrency(plan(), emptyList()))
        assertEquals(idr, nextExpenseCurrency(plan(), listOf(spent(3, 100, at = 1), spent(0, null, idr, at = 2))))
        assertEquals(eur, nextExpenseCurrency(plan(type = PlanType.GROUP), listOf(spent(0, null, idr))))
    }
}
