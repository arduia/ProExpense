package com.arduia.expense.feature.logging.capture

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** US-LOG-10 (REQ-PRD-1 R8; C5, C6). */
class ReceiptTextParserTest {
    private val receipt =
        """
        FRESH MART
        12 Market Street
        11/12/2026 14:05
        Milk 3.20
        Bread 2.60
        SUBTOTAL 40.10
        TAX 2.70
        TOTAL 42.80
        CASH 50.00
        """.trimIndent()

    @Test
    fun readableReceipt_givesTotalDateAndShop() {
        val reading = ReceiptTextParser.parse(receipt)
        assertEquals(4_280L, reading.totalCents)
        assertEquals(LocalDate(2026, 12, 11), reading.date)
        assertEquals("FRESH MART", reading.merchant)
        assertEquals("food", reading.categoryId)
    }

    @Test
    fun subtotalAlone_isNotTheTotal() {
        val reading = ReceiptTextParser.parse("Shop\nSUBTOTAL 40.10\nThanks")
        assertNull(reading.totalCents)
    }

    @Test
    fun amountDue_winsOverAPlainTotalLine() {
        val reading = ReceiptTextParser.parse("Cafe Uno\nTotal items 3\nTotal 18.00\nAmount due 19.80")
        assertEquals(1_980L, reading.totalCents)
    }

    @Test
    fun unreadableTotal_keepsTheDate() {
        val reading = ReceiptTextParser.parse("PHARMACY PLUS\nDec 11, 2026\n~~ smudged ~~")
        assertNull(reading.totalCents)
        assertEquals(LocalDate(2026, 12, 11), reading.date)
        assertEquals("health", reading.categoryId)
    }

    @Test
    fun dateForms_dayFirstMonthFirstAndIso() {
        assertEquals(LocalDate(2026, 4, 3), ReceiptTextParser.parse("03/04/2026").date)
        assertEquals(LocalDate(2026, 3, 4), ReceiptTextParser.parse("03/04/2026", monthFirst = true).date)
        assertEquals(LocalDate(2026, 12, 25), ReceiptTextParser.parse("2026-12-25").date)
        assertEquals(LocalDate(2026, 12, 25), ReceiptTextParser.parse("12/25/26").date)
        assertNull(ReceiptTextParser.parse("31/02/2026").date)
    }

    @Test
    fun thousandsSeparator_andCommaDecimals() {
        assertEquals(123_450L, ReceiptTextParser.parse("TOTAL 1,234.50").totalCents)
        assertEquals(1_250L, ReceiptTextParser.parse("TOTAL 12,50").totalCents)
    }
}
