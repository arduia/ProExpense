package com.arduia.expense.feature.plan

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// REQ-PLN-1 E9 / REQ-PLN-2 T10 — closed recap.
class PlanRecapTest {
    private val expenses = listOf(RecapExpense("Catering", 85_000), RecapExpense("Flowers", 12_000))

    @Test
    fun recapHoldsCountBiggestAndAverage() {
        val r = computePlanRecap(expenses, spentCents = 97_000, dayCount = 4)
        assertEquals(2, r.count)
        assertEquals("Catering", r.biggest?.title)
        assertEquals(24_250L, r.averagePerDayCents)
    }

    @Test
    fun undatedPlanHasNoAverage() {
        assertNull(computePlanRecap(expenses, 97_000, null).averagePerDayCents)
    }

    @Test
    fun emptyPlanHasNoBiggest() {
        val r = computePlanRecap(emptyList(), 0, 3)
        assertEquals(0, r.count)
        assertNull(r.biggest)
    }
}
