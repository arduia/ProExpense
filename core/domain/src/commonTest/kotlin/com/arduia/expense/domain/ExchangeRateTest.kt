package com.arduia.expense.domain

import kotlin.math.roundToLong
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** REQ-HIS-3 R3, R4, R17. */
class ExchangeRateTest {
    private fun money(
        cents: Long,
        currency: String,
    ) = Money(Amount(cents), CurrencyCode(currency))

    private fun rate(
        original: Long,
        home: Long,
    ) = assertNotNull(ExchangeRate.between(money(original, "EUR"), money(home, "USD")))

    // C2
    @Test
    fun display_isTheStoredHomeAmountOverTheOriginal() {
        assertEquals("1.08", rate(4500, 4860).toDisplayString())
        assertEquals("0.65", rate(99_999_999_999, 65_000_000_000).toDisplayString())
    }

    // C4: a weak currency never reads as zero.
    @Test
    fun display_keepsFourSignificantDigitsHoweverSmallTheRate() {
        assertEquals("0.000061", rate(5_000_000, 305).toDisplayString())
        assertEquals("0.00006098", rate(1_640_000_000, 100_000).toDisplayString())
    }

    @Test
    fun display_ofALargeRateIsAPlainNumber() {
        assertEquals("16390", rate(100, 1_639_344).toDisplayString())
        assertEquals("4200", rate(100, 420_000).toDisplayString())
        assertEquals("10", rate(100, 999_999 / 1000 + 1).toDisplayString())
    }

    // C19: what the form holds gives the stored home amount again.
    @Test
    fun input_givesTheStoredHomeAmountBack() {
        assertEquals("0.000061", rate(5_000_000, 305).toInputString())
        assertEquals("1.08", rate(4500, 4860).toInputString())
        listOf(
            99_999_999_999L to 65_123_456_789L,
            123_456L to 7L,
            100L to 1_639_344L,
            7L to 99_999_999_999L,
            33_333L to 11_111L,
        ).forEach { (original, home) ->
            val input = rate(original, home).toInputString()
            assertEquals(home, (original * input.toDouble()).roundToLong(), "$original at $input")
        }
    }

    // C1, and a rate of nothing.
    @Test
    fun between_isNullWithoutTwoCurrenciesAndTwoAmounts() {
        assertNull(ExchangeRate.between(money(1240, "USD"), money(1240, "USD")))
        assertNull(ExchangeRate.between(money(0, "EUR"), money(100, "USD")))
        assertNull(ExchangeRate.between(money(100, "EUR"), money(0, "USD")))
    }
}
