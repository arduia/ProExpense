package com.arduia.expense.feature.plan

import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanType
import kotlin.test.Test
import kotlin.test.assertEquals

// REQ-PLN-4 hub cards (PC5): the line each plan type shows under its ring, or alone without a limit.
class PlanCardSummaryTest {
    private fun summaryOf(
        type: PlanType,
        limit: Long?,
        spent: Long,
    ): PlanSummary {
        val plan = Plan(PlanId("p"), "Plan", type, usd, limit, null, null)
        return summarize(listOf(plan), if (spent > 0) listOf(record("p", spent)) else emptyList()).single()
    }

    @Test
    fun aPlanWithALimitShowsTheRingAndWhatIsLeft() {
        val card = planCardSummary(summaryOf(PlanType.EVENT, limit = 80_000, spent = 46_000))
        assertEquals(PlanCardSummary(PlanCardLine.LEFT, 34_000, showsRing = true), card)
    }

    @Test
    fun overTheLimitShowsHowMuchOver() {
        val card = planCardSummary(summaryOf(PlanType.EVENT, limit = 40_000, spent = 44_500))
        assertEquals(PlanCardSummary(PlanCardLine.OVER, 4_500, showsRing = true), card)
    }

    @Test
    fun aBudgetedTripAddsItsPace() {
        val trip = summaryOf(PlanType.TRIP, limit = 200_000, spent = 76_000)
        assertEquals(PlanCardLine.LEFT_ON_PACE, planCardSummary(trip, paceOver = false).line)
        assertEquals(PlanCardLine.LEFT_OVER_PACE, planCardSummary(trip, paceOver = true).line)
    }

    @Test
    fun aTripWithoutABudgetShowsSpentAndDaysWithoutARing() {
        val card = planCardSummary(summaryOf(PlanType.TRIP, limit = null, spent = 42_000), tripDays = 4)
        assertEquals(PlanCardSummary(PlanCardLine.SPENT_DAYS, 42_000, showsRing = false, days = 4), card)
    }

    @Test
    fun aGroupWithoutALimitShowsTheFundLeftWhileItHasMoney() {
        val group = summaryOf(PlanType.GROUP, limit = null, spent = 19_200)
        assertEquals(
            PlanCardSummary(PlanCardLine.FUND_LEFT, 10_800, showsRing = false),
            planCardSummary(group, fundLeftCents = 10_800),
        )
        assertEquals(PlanCardSummary(PlanCardLine.SPENT, 19_200, showsRing = false), planCardSummary(group, fundLeftCents = 0))
    }
}
