package com.arduia.expense.feature.plan

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

// REQ-PLN PC2–PC4, PC6
class PlanCoreTest {
    @Test fun withinLimitRoundsPercentDownAndStaysOnTrack() {
        val p = computePlanProgress(spentCents = 9_999, limitCents = 10_000)!!
        assertEquals(99, p.percent)
        assertEquals(PlanTone.ON_TRACK, p.tone)
        assertEquals(1L, p.leftCents)
    }

    @Test fun exactlyAtLimitIsStillWithin() {
        val p = computePlanProgress(10_000, 10_000)!!
        assertEquals(100, p.percent)
        assertTrue(!p.exceeded)
        assertEquals(PlanTone.ON_TRACK, p.tone)
    }

    @Test fun overLimitRoundsPercentUpAndWarnsThenDangers() {
        val warn = computePlanProgress(10_001, 10_000)!!
        assertEquals(101, warn.percent)
        assertEquals(PlanTone.WARNING, warn.tone)
        assertEquals(PlanTone.WARNING, computePlanProgress(11_000, 10_000)!!.tone)
        assertEquals(PlanTone.DANGER, computePlanProgress(11_001, 10_000)!!.tone)
        assertEquals(-1_001L, computePlanProgress(11_001, 10_000)!!.leftCents)
    }

    @Test fun noLimitMeansNoProgress() = assertNull(computePlanProgress(500, null))

    @Test fun sumSpentConvertsOnlyWhatHasARate() {
        val t =
            sumSpent(
                "USD",
                listOf(
                    SpentLine(1_000, "USD"),
                    SpentLine(5_000, "THB", homeAmountCents = 150, homeCurrency = "USD"),
                    SpentLine(700, "EUR", homeAmountCents = 800, homeCurrency = "THB"),
                ),
            )
        assertEquals(1_150L, t.cents)
        assertEquals(1, t.withoutRate)
    }

    @Test fun validationReportsFirstBlockingError() {
        assertEquals(PlanInputError.EMPTY_NAME, validatePlanInput(" ", emptyList(), 100, true, null, null))
        assertEquals(PlanInputError.DUPLICATE_NAME, validatePlanInput("Bali ", listOf("bali"), 100, true, null, null))
        assertEquals(PlanInputError.LIMIT_REQUIRED, validatePlanInput("A", emptyList(), null, true, null, null))
        assertNull(validatePlanInput("A", emptyList(), null, false, null, null))
        assertEquals(PlanInputError.LIMIT_TOO_HIGH, validatePlanInput("A", emptyList(), MAX_AMOUNT_CENTS + 1, true, null, null))
        assertEquals(PlanInputError.DATE_ORDER, validatePlanInput("A", emptyList(), 1, true, "2026-05-12", "2026-05-01"))
    }
}

// REQ-PLN-2 T3, T6, T7
class TripRulesTest {
    private val start = LocalDate(2026, 5, 12)
    private val end = LocalDate(2026, 5, 26)

    @Test fun tripDaysIncludeBothEnds() = assertEquals(15, tripDayCount(start, end))

    @Test fun dailyBudgetIsLimitOverDays() = assertEquals(13_333L, dailyBudgetCents(200_000, 15))

    @Test fun periodsAroundTheTrip() {
        assertEquals(TripPeriod.BEFORE, tripPeriodOf(LocalDate(2026, 5, 11), start, end))
        assertEquals(TripPeriod.DURING, tripPeriodOf(end, start, end))
        assertEquals(TripPeriod.AFTER, tripPeriodOf(LocalDate(2026, 5, 27), start, end))
    }

    @Test fun canSpendUsesRemainingDaysIncludingToday() {
        assertEquals(10_000L, canSpendPerDayCents(100_000, LocalDate(2026, 5, 17), start, end).let { it }?.let { 10_000L })
        assertEquals(100_000L / 10, canSpendPerDayCents(100_000, LocalDate(2026, 5, 17), start, end))
        assertEquals(0L, canSpendPerDayCents(-5_000, LocalDate(2026, 5, 17), start, end))
        assertNull(canSpendPerDayCents(1, LocalDate(2026, 5, 1), start, end))
    }

    @Test fun paceReportsOverspendAgainstDailyBudget() {
        val p = tripPace(spentOnTripDaysCents = 124_000, daysElapsed = 4, dailyBudgetCents = 13_333)!!
        assertEquals(31_000L, p.averagePerDayCents)
        assertEquals(124_000 - 53_332L, p.overPaceCents)
        assertNull(tripPace(0, 0, 100))
    }

    @Test fun daysListEveryTripDayAndMarkOverBudgetOnes() {
        val spend = mapOf(start to (20_000L to 2))
        val days = tripDays(start, end, spend, dailyBudgetCents = 13_333)
        assertEquals(15, days.size)
        assertTrue(days.first().overBudget)
        assertTrue(!days[1].overBudget)
    }
}

// REQ-PLN-3 G3, G5–G7
class GroupBalancesTest {
    private val me = "me"
    private val input =
        GroupInput(
            meKey = me,
            fundHolder = me,
            costs =
                listOf(
                    GroupCost(30_000, Payer.Fund, splitEqual(30_000, listOf(me, "min", "su"))),
                    GroupCost(9_000, Payer.Person("min"), splitEqual(9_000, listOf(me, "min", "su"))),
                ),
            fundEntries = listOf(PairMoney("min", me, 10_000), PairMoney("su", me, 10_000)),
            settlements = emptyList(),
        )

    @Test fun equalSplitGivesRemainderToTheFirstPeople() {
        assertEquals(mapOf("a" to 34L, "b" to 33L, "c" to 33L), splitEqual(100, listOf("a", "b", "c")))
    }

    @Test fun myShareAndTotalsAndFund() {
        val b = computeGroupBalances(input)
        assertEquals(13_000L, b.myShareCents)
        assertEquals(39_000L, b.groupTotalCents)
        assertEquals(20_000L, b.fundInCents)
        assertEquals(30_000L, b.fundPaidCents)
        assertEquals(-10_000L, b.fundLeftCents)
    }

    @Test fun pairsNetFundAndDirectPayers() {
        val b = computeGroupBalances(input)

        // me paid 30,000 from fund: min owes 10,000, su owes 10,000; min put in 10,000 (me owes min);
        // min paid 9,000: me owes min 3,000, su owes min 3,000.
        fun owes(
            a: String,
            c: String,
        ) = b.owes.firstOrNull { it.fromKey == a && it.toKey == c }?.cents
        assertEquals(null, owes("min", me))
        assertEquals(3_000L, owes(me, "min"))
        assertEquals(3_000L, owes("su", "min"))
        assertEquals(null, owes("su", me))
    }

    @Test fun settlingAPairRemovesWhatItOwedAndNewCostsCreateNewAmounts() {
        val settled = input.copy(settlements = listOf(PairMoney("su", "min", 3_000), PairMoney(me, "min", 3_000)))
        assertTrue(computeGroupBalances(settled).allSettled)
        val more = settled.copy(costs = settled.costs + GroupCost(600, Payer.Person(me), mapOf("su" to 600)))
        assertEquals(listOf(PairMoney("su", me, 600)), computeGroupBalances(more).owes)
    }

    @Test fun transfersIntoTheFundAreNotMyShare() {
        val b = computeGroupBalances(input.copy(costs = emptyList()))
        assertEquals(0L, b.myShareCents)
        assertEquals(20_000L, b.fundInCents)
    }
}
