package com.arduia.expense.feature.plan

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

// REQ-PLN-2 T3, T4, T6, T7 (C11, C15)
class TripOverviewTest {
    private val start = LocalDate(2026, 5, 12)
    private val end = LocalDate(2026, 5, 26)

    private fun e(
        day: Int,
        cents: Long,
        month: Int = 5,
    ) = TripExpense(LocalDate(2026, month, day), cents)

    @Test
    fun tripDaysIncludeBothEndsAndFifteenDaysInTheExample() {
        val o = computeTripOverview(emptyList(), start, end, 150_000L, LocalDate(2026, 5, 14))
        assertEquals(15, o.dayCount)
        assertEquals(15, o.days.size)
        assertEquals(10_000L, o.dailyBudgetCents)
        assertEquals(3, o.daysElapsed)
    }

    @Test
    fun beforeAndAfterCountInSpentButNotInPace() {
        val o = computeTripOverview(listOf(e(10, 5_000), e(13, 9_000), e(30, 2_000)), start, end, 150_000L, LocalDate(2026, 5, 14))
        assertEquals(16_000L, o.spentCents)
        assertEquals(5_000L, o.beforeCents)
        assertEquals(2_000L, o.afterCents)
        assertEquals(9_000L, o.spentOnTripDaysCents)
        assertEquals(3_000L, o.averagePerDayCents)
    }

    @Test
    fun overPaceOnlyWhenSpendingBeatsTheDailyBudget() {
        val on = computeTripOverview(listOf(e(12, 10_000)), start, end, 150_000L, LocalDate(2026, 5, 12))
        assertEquals(0L, on.overPaceCents)
        val over = computeTripOverview(listOf(e(12, 25_000)), start, end, 150_000L, LocalDate(2026, 5, 12))
        assertEquals(15_000L, over.overPaceCents)
        assertEquals(1, over.daysOverBudget)
    }

    @Test
    fun canSpendIsLeftOverRemainingDaysIncludingToday() {
        val o = computeTripOverview(listOf(e(12, 30_000)), start, end, 150_000L, LocalDate(2026, 5, 12))
        assertEquals(15, o.daysRemainingIncludingToday)
        assertEquals(8_000L, o.canSpendPerDayCents)
    }

    @Test
    fun beforeTheStartShowsStartsInAndNoPace() {
        val o = computeTripOverview(emptyList(), start, end, 150_000L, LocalDate(2026, 5, 2))
        assertEquals(10, o.startsInDays)
        assertNull(o.canSpendPerDayCents)
    }

    @Test
    fun noDatesMeansTotalOnly() {
        val o = computeTripOverview(listOf(e(1, 700)), null, null, 5_000L, LocalDate(2026, 5, 2))
        assertEquals(700L, o.spentCents)
        assertTrue(o.days.isEmpty() && o.dailyBudgetCents == null && o.dayCount == null)
    }
}
