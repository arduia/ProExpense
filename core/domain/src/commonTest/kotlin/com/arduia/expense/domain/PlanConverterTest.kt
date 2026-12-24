package com.arduia.expense.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private fun line(
    cents: Long,
    currency: String,
    home: Long? = null,
    homeCurrency: String = "USD",
) = SpentLine(cents, currency, home, homeCurrency)

// REQ-PLN-5 R10–R12, C5–C7, C9
class PlanConverterTest {
    private val baht = PlanConverter("THB", mapOf("USD" to 35_700_000L))

    @Test
    fun anExpenseInThePlanCurrencyCountsAsItIsEvenWithARate() =
        assertEquals(500L, baht.toPlanCents(line(500, "THB", home = 15, homeCurrency = "USD")))

    @Test
    fun theRecordedHomeAmountIsUsedWhenHomeIsThePlanCurrency() =
        assertEquals(2_000L, PlanConverter("USD").toPlanCents(line(71_400, "THB", home = 2_000)))

    @Test
    fun thePlanRateConvertsTheExpenseCurrencyThenTheHomeAmount() {
        assertEquals(71_400L, baht.toPlanCents(line(2_000, "USD")))
        assertEquals(35_700L, baht.toPlanCents(line(150_000, "JPY", home = 1_000, homeCurrency = "USD")))
    }

    @Test
    fun withoutARateTheExpenseIsNotCounted() = assertNull(PlanConverter("THB").toPlanCents(line(2_000, "USD")))

    @Test
    fun eachExpenseIsRoundedHalfUpSoTheRowsAddUpToTheTotal() {
        val rates = mapOf("EUR" to 1_005_000L)
        val total =
            sumSpent(
                "USD",
                listOf(line(100, "EUR", homeCurrency = "THB"), line(100, "EUR", homeCurrency = "THB")),
                rates,
            )
        assertEquals(SpentTotal(202L, 0), total)
    }

    @Test
    fun aConvertedAmountNeverGoesPastTheLargestAmount() {
        assertEquals(Amount.MAX_VALUE_IN_CENTS, applyRate(Amount.MAX_VALUE_IN_CENTS, 1_000_000_000_000L))
        assertEquals(Amount.MAX_VALUE_IN_CENTS, applyRate(Amount.MAX_VALUE_IN_CENTS, 1_000_001L))
    }

    @Test
    fun ratesAreAboveZeroWithAtMostSixDecimals() {
        assertEquals(35_700_000L, parseRate("35.7"))
        assertEquals(28L, parseRate(".000028"))
        assertEquals(1_250_000_000L, parseRate("1,250"))
        listOf("", ".", "0", "0.0000001", "-1", "1.2.3", "abc", "1000001").forEach { assertNull(parseRate(it), it) }
        assertEquals("35.7", formatRate(35_700_000L))
        assertEquals("35", formatRate(35_000_000L))
    }
}
