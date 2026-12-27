package com.arduia.expense.feature.logging

import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.IncludedTax
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.TaxPercent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private val eight = TaxPercent(800)

private fun usd(cents: Long) = Money(Amount(cents), CurrencyCode("USD"))

private fun percentTax(
    cents: Long,
    percent: TaxPercent = eight,
) = IncludedTax(Amount(cents), percent)

/** REQ-LOG-2 R7, R8, R10, R11 and the Amount rows of the state matrix. */
class EntryTaxTest {
    private fun taxOf(
        paid: Long,
        entered: IncludedTax? = null,
        removed: IncludedTax? = null,
        usual: TaxPercent? = eight,
        type: RecordType = RecordType.EXPENSE,
    ) = entryTaxOf(usd(paid), type, entered, removed, usual)

    @Test
    fun nothingIsDrawn_whenNoTaxIsOfferedOrEntered() {
        assertEquals(EntryTax.None, taxOf(5_400, usual = null))
    }

    @Test
    fun income_neverShowsATax() {
        assertEquals(EntryTax.None, taxOf(5_400, entered = percentTax(400), type = RecordType.INCOME))
    }

    @Test
    fun theOffer_isNeverTakenByItself() {
        assertEquals(EntryTax.Offered(percentTax(400)), taxOf(5_400))
    }

    @Test
    fun theOffer_waitsForAnAmount_andForATaxAboveZero() {
        assertEquals(EntryTax.Waiting(eight, entered = false), taxOf(0))
        assertEquals(EntryTax.Waiting(eight, entered = false), taxOf(5))
    }

    // C11
    @Test
    fun aPercent_followsTheAmount() {
        assertEquals(EntryTax.Included(percentTax(800)), taxOf(10_800, entered = percentTax(400)))
    }

    // C12, C13
    @Test
    fun anEnteredTax_staysWithoutAnOffer() {
        assertEquals(EntryTax.Included(percentTax(400)), taxOf(5_400, entered = percentTax(400), usual = null))
    }

    // C10
    @Test
    fun anExactTaxAboveTheAmount_isShownAsAProblem() {
        val exact = IncludedTax(Amount(375))
        assertEquals(EntryTax.OverAmount(exact), taxOf(300, entered = exact))
        assertEquals(EntryTax.Included(exact), taxOf(375, entered = exact))
    }

    @Test
    fun aTaxTappedOff_isTheOneOfferedAgain() {
        val exact = IncludedTax(Amount(375))
        assertEquals(EntryTax.Offered(exact), taxOf(5_400, removed = exact))
    }

    @Test
    fun anExactTax_isCutToWholeUnits_inACurrencyWithoutDecimals() {
        assertEquals(IncludedTax(Amount(300)), IncludedTax(Amount(375)).inCurrency("JPY"))
        assertNull(IncludedTax(Amount(75)).inCurrency("JPY"))
        assertEquals(IncludedTax(Amount(375)), IncludedTax(Amount(375)).inCurrency("EUR"))
        assertEquals(percentTax(375), percentTax(375).inCurrency("JPY"))
    }
}
