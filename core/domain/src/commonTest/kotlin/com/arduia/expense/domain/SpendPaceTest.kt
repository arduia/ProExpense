package com.arduia.expense.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

// US-HOME-5 — safe-to-spend pace.
class SpendPaceTest {
    @Test
    fun safe_pace_is_left_over_days_remaining_rounded_down_to_whole_units() {
        val pace = SpendPace.month(budgetCents = 13_000, spentCents = 8_090, daysRemainingAfterToday = 6)

        assertEquals(62, pace.percentUsed)
        assertEquals(4_910, pace.leftCents)
        assertEquals(800L, pace.safePerDayCents)
        assertFalse(pace.isOverBudget)
    }

    @Test
    fun last_day_of_month_safe_pace_is_whole_amount_left() {
        val pace = SpendPace.month(budgetCents = 10_000, spentCents = 8_760, daysRemainingAfterToday = 0)

        assertEquals(1_240L, pace.safePerDayCents)
    }

    @Test
    fun spent_equal_to_budget_is_full_but_not_over() {
        val pace = SpendPace.month(budgetCents = 10_000, spentCents = 10_000, daysRemainingAfterToday = 3)

        assertEquals(100, pace.percentUsed)
        assertEquals(1f, pace.ringFraction)
        assertFalse(pace.isOverBudget)
        assertEquals(0L, pace.safePerDayCents)
    }

    @Test
    fun over_budget_has_overspend_full_ring_and_no_safe_pace() {
        val pace = SpendPace.month(budgetCents = 7_500, spentCents = 8_090, daysRemainingAfterToday = 6)

        assertTrue(pace.isOverBudget)
        assertEquals(590, pace.overCents)
        assertEquals(1f, pace.ringFraction)
        assertEquals(108, pace.percentUsed)
        assertNull(pace.safePerDayCents)
    }

    @Test
    fun day_over_safe_pace_reports_the_overspend() {
        val day = SpendPace.day(dayTotalCents = 6_290, safePerDayCents = 800)

        assertEquals(DayPace.Over(overCents = 5_490), day)
    }

    @Test
    fun day_at_or_under_safe_pace_is_on_pace() {
        assertEquals(DayPace.OnPace, SpendPace.day(dayTotalCents = 800, safePerDayCents = 800))
        assertEquals(DayPace.OnPace, SpendPace.day(dayTotalCents = 0, safePerDayCents = 800))
    }

    @Test
    fun no_budget_means_no_day_pace() {
        assertEquals(DayPace.None, SpendPace.day(dayTotalCents = 6_290, safePerDayCents = null))
    }

    @Test
    fun biggest_entry_share_is_rounded_percent_of_the_day() {
        assertEquals(67, SpendPace.sharePercent(partCents = 4_200, totalCents = 6_290))
        assertEquals(0, SpendPace.sharePercent(partCents = 0, totalCents = 0))
    }
}
