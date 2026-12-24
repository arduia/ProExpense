package com.arduia.expense.feature.plan

import com.arduia.expense.domain.SpentLine
import com.arduia.expense.domain.sumSpent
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
