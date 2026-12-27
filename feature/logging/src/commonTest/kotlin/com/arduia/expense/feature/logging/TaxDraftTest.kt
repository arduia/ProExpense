package com.arduia.expense.feature.logging

import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.IncludedTax
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.TaxPercent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** REQ-LOG-2 R5, R6, R8, R9: what the tax sheet starts from and what it accepts. */
class TaxDraftTest {
    private val eight = TaxPercent(800)
    private val paid = Money(Amount(5_400), CurrencyCode("USD"))

    // C6
    @Test
    fun aPercent_givesTheTaxInsideTheAmount() {
        val draft = TaxDraft(isPercent = true, percentRaw = "5")
        assertEquals(IncludedTax(Amount(257), TaxPercent(500)), draft.taxOf(paid))
    }

    // C9
    @Test
    fun anExactTax_isAcceptedUpToTheAmount() {
        assertEquals(IncludedTax(Amount(5_400)), TaxDraft(isPercent = false, amountRaw = "54").taxOf(paid))
        val over = TaxDraft(isPercent = false, amountRaw = "60")
        assertNull(over.taxOf(paid))
        assertTrue(over.isOver(paid))
    }

    @Test
    fun nothingTyped_isNoTax_andNoError() {
        listOf(true, false).forEach { isPercent ->
            val empty = TaxDraft(isPercent)
            assertNull(empty.taxOf(paid))
            assertFalse(empty.isOver(paid))
            assertFalse(empty.isPercentOver)
        }
    }

    @Test
    fun aPercentAbove100_isRefused() {
        val draft = TaxDraft(isPercent = true, percentRaw = "108")
        assertTrue(draft.isPercentOver)
        assertNull(draft.taxOf(paid))
        assertFalse(TaxDraft(isPercent = true, percentRaw = "100").isPercentOver)
    }

    @Test
    fun startsFrom_theEnteredTax_elseTheUsualPercent() {
        assertEquals(TaxDraft(isPercent = true, percentRaw = "8"), TaxDraft.startingFrom(null, eight))
        assertEquals(
            TaxDraft(isPercent = true, percentRaw = "5"),
            TaxDraft.startingFrom(IncludedTax(Amount(257), TaxPercent(500)), eight),
        )
        assertEquals("3.75", TaxDraft.startingFrom(IncludedTax(Amount(375)), eight).amountRaw)
        assertEquals("4", TaxDraft.startingFrom(IncludedTax(Amount(400)), eight).amountRaw)
        assertFalse(TaxDraft.startingFrom(IncludedTax(Amount(375)), eight).isPercent)
        assertEquals(TaxDraft(isPercent = true), TaxDraft.startingFrom(null, null))
    }

    // C20
    @Test
    fun onlyADifferentPercent_canBecomeTheUsualOne() {
        assertEquals(TaxPercent(500), TaxDraft(isPercent = true, percentRaw = "5").newUsualPercent(eight))
        assertNull(TaxDraft(isPercent = true, percentRaw = "8.00").newUsualPercent(eight))
        assertNull(TaxDraft(isPercent = true, percentRaw = "5").newUsualPercent(null))
        assertNull(TaxDraft(isPercent = false, percentRaw = "5", amountRaw = "3").newUsualPercent(eight))
    }
}
