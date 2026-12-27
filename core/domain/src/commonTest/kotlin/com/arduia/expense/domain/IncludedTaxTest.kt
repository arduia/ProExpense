package com.arduia.expense.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

// REQ-LOG-2 R5, R6, R10, R11, R15.
class IncludedTaxTest {
    private fun usd(cents: Long) = Money(Amount(cents), CurrencyCode("USD"))

    private fun yen(units: Long) = Money(Amount(units * 100), CurrencyCode("JPY"))

    private fun percent(text: String) = TaxPercent.parseOrNull(text)!!

    private fun taxCents(
        paid: Money,
        percent: String,
    ) = TaxCalculator.included(paid, percent(percent))?.amount?.valueInCents

    private fun record(
        money: Money = usd(54_00),
        tax: IncludedTax? = null,
        type: RecordType = RecordType.EXPENSE,
    ) = FinanceRecord(
        id = RecordId("r1"),
        money = money,
        homeCurrencyMoney = money,
        categoryId = CategoryId("shopping"),
        type = type,
        note = "ink",
        recordedAtEpochMillis = 1_000,
        tax = tax,
    )

    @Test
    fun taxIsThePartInsideTheAmountPaid() {
        assertEquals(4_00, taxCents(usd(54_00), "8")) // C4
        assertEquals(2_57, taxCents(usd(54_00), "5")) // C6
        assertEquals(8_00, taxCents(usd(108_00), "8")) // C11
        assertEquals(136_00, taxCents(yen(1_500), "10")) // C7
        assertEquals(50, taxCents(usd(1_00), "100"))
    }

    @Test
    fun roundsHalfUp() {
        assertEquals(1, taxCents(usd(1), "100")) // 0.5 cent
        assertEquals(2, taxCents(usd(3), "100")) // 1.5 cents
        assertEquals(1_00, taxCents(yen(1), "100")) // half a yen
    }

    @Test
    fun aTaxThatRoundsToZeroIsNone() {
        assertNull(taxCents(usd(5), "8")) // C8
        assertNull(taxCents(usd(0), "8"))
        assertNull(taxCents(yen(1), "8"))
    }

    @Test
    fun theLargestAmountAndTheSmallestPercentStayExact() {
        val largest = usd(Amount.MAX_VALUE_IN_CENTS)
        assertEquals(50_000_000_000, taxCents(largest, "100"))
        assertEquals(9_999_000, taxCents(largest, "0.01"))
    }

    @Test
    fun percentIsAboveZeroAndAtMostHundredWithTwoDecimals() {
        assertEquals(1, percent("0.01").basisPoints)
        assertEquals(825, percent("8.25").basisPoints)
        assertEquals(850, percent("8.5").basisPoints)
        assertEquals(800, percent("8.").basisPoints)
        assertEquals(10_000, percent("100").basisPoints)
        listOf("", "0", "0.00", ".", "100.01", "8.255", "-8", "+8", "1e1", "8,5", "8.2.5", "1000").forEach {
            assertNull(TaxPercent.parseOrNull(it), "'$it' must not be a percent")
        }
        assertFailsWith<IllegalArgumentException> { TaxPercent(0) }
        assertFailsWith<IllegalArgumentException> { TaxPercent(10_001) }
    }

    @Test
    fun percentReadsWithoutTrailingZeros() {
        listOf("8", "8.5", "8.25", "0.05", "10", "100").forEach { assertEquals(it, percent(it).toString()) }
    }

    @Test
    fun aPercentFollowsTheAmountAndAnExactTaxOnlyFits() {
        val byPercent = IncludedTax(Amount(4_00), percent("8"))
        assertEquals(8_00, byPercent.fitTo(usd(108_00))?.amount?.valueInCents)
        val exact = IncludedTax(Amount(3_75))
        assertEquals(exact, exact.fitTo(usd(108_00)))
        assertEquals(exact, exact.fitTo(usd(3_75)))
        assertNull(exact.fitTo(usd(3_00)))
    }

    @Test
    fun incomeAndATaxAboveTheAmountCarryNoTax() {
        val exact = IncludedTax(Amount(3_75))
        assertEquals(exact, record(tax = exact).withUsableTax().tax)
        assertNull(record(tax = exact, type = RecordType.INCOME).withUsableTax().tax)
        assertNull(record(usd(3_00), exact).withUsableTax().tax)
        assertNull(record(tax = IncludedTax(Amount.ZERO)).withUsableTax().tax)
    }

    @Test
    fun aRewrittenRecordKeepsTheTaxThatStillApplies() {
        val exact = IncludedTax(Amount(3_75))
        val byPercent = IncludedTax(Amount(4_00), percent("8"))
        assertEquals(
            8_00,
            record(usd(108_00))
                .keepingTaxOf(record(tax = byPercent))
                .tax
                ?.amount
                ?.valueInCents,
        )
        assertEquals(exact, record(usd(108_00)).keepingTaxOf(record(tax = exact)).tax)
        assertNull(record(usd(3_00)).keepingTaxOf(record(tax = exact)).tax)
        assertNull(record(yen(1_500)).keepingTaxOf(record(tax = exact)).tax, "an exact tax belongs to its currency")
        assertNull(record(type = RecordType.INCOME).keepingTaxOf(record(tax = byPercent)).tax)
        assertNull(record().keepingTaxOf(null).tax)
    }

    @Test
    fun aRecordWithoutATaxKeepsItsChecksumForm() {
        val plain = record().canonicalPayload()
        assertTrue(plain.startsWith("v2\u001F") && plain.endsWith("\u001Fink\u001F-1"))
        val exact = record(tax = IncludedTax(Amount(4_00))).canonicalPayload()
        val byPercent = record(tax = IncludedTax(Amount(4_00), percent("8"))).canonicalPayload()
        assertTrue(exact.startsWith("v3"))
        assertNotEquals(exact, byPercent)
    }
}
