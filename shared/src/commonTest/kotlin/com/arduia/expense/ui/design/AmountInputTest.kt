package com.arduia.expense.ui.design

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AmountInputTest {
    @Test
    fun applyDigit_buildsWholeAmount() {
        assertEquals("12", AmountInput.applyKey("", "1").let { AmountInput.applyKey(it, "2") })
    }

    @Test
    fun applyDecimal_insertsSinglePoint() {
        assertEquals("0.", AmountInput.applyKey("", "."))
        assertEquals("12.5", AmountInput.applyKey("12.", "5"))
        assertEquals("12.5", AmountInput.applyKey("12.5", "."))
    }

    @Test
    fun canProceed_requiresPositiveValue() {
        assertFalse(AmountInput.canProceed(""))
        assertFalse(AmountInput.canProceed("0"))
        assertTrue(AmountInput.canProceed("12.50"))
    }

    @Test
    fun formatDisplay_groupsThousands() {
        assertEquals("1,234.50", AmountInput.formatDisplay("1234.50"))
    }

    @Test
    fun formatMoney_dropsFractionWhenWhole() {
        assertEquals("22", AmountInput.formatMoney(2200))
        assertEquals("0", AmountInput.formatMoney(0))
    }

    @Test
    fun formatMoney_keepsTwoDigitFractionWhenNonZero() {
        assertEquals("22.50", AmountInput.formatMoney(2250))
        assertEquals("22.05", AmountInput.formatMoney(2205))
    }

    @Test
    fun formatMoney_groupsThousandsOnWholeAndFractional() {
        assertEquals("1,234", AmountInput.formatMoney(123_400))
        assertEquals("1,234.56", AmountInput.formatMoney(123_456))
    }

    @Test
    fun formatMoney_withSymbol_prefixesSymbol() {
        assertEquals("$22", AmountInput.formatMoney(2200, "$"))
        assertEquals("$22.50", AmountInput.formatMoney(2250, "$"))
    }

    @Test
    fun formatMoneySigned_prependsMinusBeforeSymbol() {
        assertEquals("-$22.50", AmountInput.formatMoneySigned(-2250, "$"))
        assertEquals("$22.50", AmountInput.formatMoneySigned(2250, "$"))
        assertEquals("$0", AmountInput.formatMoneySigned(0, "$"))
    }

    // US-LOG-2 Scenario 4: a 0-decimal currency ignores the decimal point.
    @Test
    fun applyKey_zeroDecimalCurrency_ignoresDecimalPoint() {
        assertEquals("12", AmountInput.applyKey("12", ".", maxFractionDigits = 0))
        assertEquals("125", AmountInput.applyKey("12", "5", maxFractionDigits = 0))
    }

    // US-LOG-2 Scenario 3/4: a 2-decimal currency stops at the second decimal.
    @Test
    fun applyKey_twoDecimalCurrency_ignoresThirdDecimal() {
        assertEquals("12.34", AmountInput.applyKey("12.34", "5", maxFractionDigits = 2))
    }

    // US-LOG-2 Scenario 4: switching to a currency with fewer decimals drops the extra digits.
    @Test
    fun clampFraction_dropsDecimalsBeyondTheCurrencyMinorUnit() {
        assertEquals("12", AmountInput.clampFraction("12.50", 0))
        assertEquals("12", AmountInput.clampFraction("12.", 0))
        assertEquals("12.50", AmountInput.clampFraction("12.50", 2))
        assertEquals("7", AmountInput.clampFraction("7", 0))
    }
}
