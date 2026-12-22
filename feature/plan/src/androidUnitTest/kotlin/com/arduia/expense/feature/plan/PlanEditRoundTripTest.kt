package com.arduia.expense.feature.plan

import com.arduia.expense.domain.Amount
import kotlin.test.Test
import kotlin.test.assertEquals

// REQ-PLN-5 R9, C5: what the edit form shows is read back as the same amount.
class PlanEditRoundTripTest {
    @Test
    fun anAmountShownInTheEditFormIsReadBackUnchanged() {
        val amounts = listOf(1L, 50L, 100L, 199_950L, 200_000L, 99_999_999_999L)

        val readBack = amounts.map { Amount.parseOrNull(centsToRaw(it))?.valueInCents }

        assertEquals<List<Long?>>(amounts, readBack)
    }

    @Test
    fun onlyAnAmountWithCentsShowsThem() {
        assertEquals("1999.50", centsToRaw(199_950L))
        assertEquals("2000", centsToRaw(200_000L))
    }
}
