package com.arduia.expense.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// REQ-HOME-4 R10–R12, R14, R15.
class SafeToSpendTest {
    private val usd = CurrencyCode("USD")
    private val monthEnd = CivilDate(2026, 5, 31).toEpochDay()

    private fun day(
        month: Int,
        day: Int,
    ) = CivilDate(2026, month, day).toEpochDay()

    private fun bill(
        cents: Long,
        next: Long,
        anchorDay: Int = CivilDate.fromEpochDay(next).day,
        currency: CurrencyCode = usd,
        active: Boolean = true,
    ) = RepeatRule(
        id = RepeatRuleId("r-$cents-$next"),
        sourceRecordId = null,
        money = Money(Amount(cents), currency),
        categoryId = CategoryId("home"),
        note = null,
        frequency = RepeatFrequency.MONTHLY,
        anchorDay = anchorDay,
        anchorMonth = null,
        nextDueEpochDay = next,
        isActive = active,
    )

    @Test
    fun `C1 bills are set aside before the daily figure`() {
        val bills = BillsToPay.of(listOf(bill(65_000, day(5, 25)), bill(999, day(5, 25))), monthEnd, usd)
        assertEquals(65_999, bills.totalCents)
        assertEquals(SafeToSpend.PerDay(2_300, 14_200, 6), SafeToSpend.of(140_000, 59_801, bills.totalCents, 6))
    }

    @Test
    fun `C2 logging a bill moves it to spent and the daily figure stays`() {
        val before = SafeToSpend.of(140_000, 59_801, 65_999, 6)
        assertEquals(before, SafeToSpend.of(140_000, 59_801 + 65_000, 999, 6))
    }

    @Test
    fun `C3 skipping a bill frees its money`() {
        assertEquals(SafeToSpend.PerDay(13_200, 79_200, 6), SafeToSpend.of(140_000, 59_801, 999, 6))
    }

    @Test
    fun `C4 bills larger than what is left are reported as short`() {
        assertEquals(SafeToSpend.BillsShort(23_999), SafeToSpend.of(140_000, 98_000, 65_999, 6))
    }

    @Test
    fun `C5 spending more than the budget wins over everything else`() {
        assertEquals(SafeToSpend.Over(4_250), SafeToSpend.of(140_000, 144_250, 65_999, 0))
    }

    @Test
    fun `C6 the last day keeps the exact amount`() {
        assertEquals(SafeToSpend.LastDay(14_250), SafeToSpend.of(140_000, 125_750, 0, 0))
    }

    @Test
    fun `exactly used up is not over and leaves zero a day`() {
        assertEquals(SafeToSpend.PerDay(0, 0, 6), SafeToSpend.of(140_000, 140_000, 0, 6))
        assertEquals(SafeToSpend.PerDay(0, 0, 6), SafeToSpend.of(140_000, 100_000, 40_000, 6))
    }

    @Test
    fun `C7 a bill of the 31st counts on the last day of a shorter month`() {
        val rule = bill(1_000, day(6, 30), anchorDay = 31)
        assertEquals(1_000, BillsToPay.of(listOf(rule), day(6, 30), usd).totalCents)
        assertEquals(0, BillsToPay.of(listOf(rule), day(6, 29), usd).totalCents)
    }

    @Test
    fun `C8 a bill late since last month and due again counts twice`() {
        assertEquals(2_000, BillsToPay.of(listOf(bill(1_000, day(4, 28))), monthEnd, usd).totalCents)
    }

    @Test
    fun `C9 a bill in another currency is counted by number only`() {
        val rules = listOf(bill(299, day(5, 25), currency = CurrencyCode("EUR")), bill(1_000, day(5, 31)))
        assertEquals(BillsToPay(1_000, 1), BillsToPay.of(rules, monthEnd, usd))
    }

    @Test
    fun `next month's and stopped bills do not count`() {
        val rules = listOf(bill(1_000, day(6, 1)), bill(2_000, day(5, 26), active = false))
        assertEquals(BillsToPay(0, 0), BillsToPay.of(rules, monthEnd, usd))
    }

    @Test
    fun `C10 the usual day needs seven days with spending`() {
        assertNull(UsualDay.of(listOf(100L, 200, 300, 400, 500, 600, 0, 0)))
        assertEquals(400, UsualDay.of(listOf(700L, 100, 200, 300, 400, 500, 600, 0)))
    }

    @Test
    fun `one large day does not move the usual day and an even count takes the middle two`() {
        assertEquals(450, UsualDay.of(listOf(100L, 200, 300, 400, 500, 600, 700, 9_000_000)))
    }
}
