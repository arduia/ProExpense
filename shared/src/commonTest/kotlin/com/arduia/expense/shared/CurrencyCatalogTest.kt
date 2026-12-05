package com.arduia.expense.shared

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** US-LOG-2 Scenario 4 (REQ-LOG-1 R4): decimals follow the currency's ISO minor unit. */
class CurrencyCatalogTest {
    @Test
    fun zeroDecimalCurrencies_haveNoMinorUnit() {
        listOf("JPY", "KRW", "VND").forEach { assertEquals(0, CurrencyCatalog.fractionDigitsFor(it), it) }
    }

    @Test
    fun otherCurrencies_andUnknownCodes_keepTwoDecimals() {
        assertEquals(2, CurrencyCatalog.fractionDigitsFor("USD"))
        assertEquals(2, CurrencyCatalog.fractionDigitsFor("XYZ"))
    }

    // Amounts are stored at 2 decimals, so no supported currency may need more.
    @Test
    fun noSupportedCurrency_needsMoreThanTwoDecimals() {
        assertTrue(CurrencyCatalog.ALL.all { it.fractionDigits in 0..2 })
    }
}
