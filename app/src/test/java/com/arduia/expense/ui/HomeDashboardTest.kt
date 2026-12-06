package com.arduia.expense.ui

import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordType
import com.arduia.expense.ui.preview.HomeTransactionItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale

/** US-HOME-5 (REQ-HOME-2): budget ring, week chart, day pace and "why" on Home. */
class HomeDashboardTest {
    private fun at(
        day: Int,
        hour: Int = 12,
    ) = Calendar.getInstance(Locale.UK).apply {
        // Locale.UK starts the week on Monday, so May 23 2022 (a Monday) begins the week.
        firstDayOfWeek = Calendar.MONDAY
        set(2022, Calendar.MAY, day, hour, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }

    private fun record(
        id: String,
        cents: Long,
        day: Int,
        hour: Int = 12,
        note: String? = null,
    ) = FinanceRecord(
        id = RecordId(id),
        money = Money(Amount(cents), CurrencyCode("USD")),
        homeCurrencyMoney = Money(Amount(cents), CurrencyCode("USD")),
        categoryId = CategoryId("food"),
        type = RecordType.EXPENSE,
        note = note,
        recordedAtEpochMillis = at(day, hour).timeInMillis,
    )

    private val toItem: (FinanceRecord) -> HomeTransactionItem = { r ->
        HomeTransactionItem(id = r.id.value, categoryId = "food", note = r.note ?: "Food", meta = "", amount = "")
    }

    // Scenario 1
    @Test
    fun pace_showsPercentLeftAndSafePerDay() {
        val pace = requireNotNull(buildHomePace(8_090, 13_000, 6, "$"))
        assertEquals(62, pace.percentUsed)
        assertEquals("$8", pace.safePerDayLabel)
        assertEquals("$49.10", pace.leftLabel)
        assertEquals("$130", pace.budgetLabel)
        assertFalse(pace.isOverBudget)
    }

    // Scenario 4
    @Test
    fun pace_overBudget_hasNoSafePace() {
        val pace = requireNotNull(buildHomePace(8_090, 7_500, 6, "$"))
        assertTrue(pace.isOverBudget)
        assertEquals("$5.90", pace.overLabel)
        assertEquals(1f, pace.ringFraction)
        assertNull(pace.safePerDayLabel)
    }

    // Scenario 7
    @Test
    fun pace_isNull_withoutBudget() {
        assertNull(buildHomePace(8_090, null, 6, "$"))
    }

    // Scenario 2 (FR2): last day of the month has no days remaining after today
    @Test
    fun daysRemaining_isZeroOnLastDay() {
        assertEquals(0, daysRemainingAfterToday(at(31)))
        assertEquals(6, daysRemainingAfterToday(at(25)))
    }

    // Scenario 9
    @Test
    fun week_marksTodayAndFutureDays_andScalesBars() {
        val records = listOf(record("m", 1_000, 23), record("w", 6_290, 25))
        val week = buildHomeWeek(records, "$", 800L, at(25), toItem)
        assertEquals(7, week.days.size)
        assertEquals(2, week.todayIndex)
        assertTrue(week.days[2].isToday)
        assertFalse(week.days[1].isFuture)
        assertTrue(week.days[3].isFuture)
        assertEquals(1f, week.days[2].barFraction)
        assertEquals("$72.90", week.weekTotalLabel)
    }

    // Scenario 10
    @Test
    fun week_dayTotalAndEntriesInTimeOrder() {
        val records =
            listOf(
                record("a", 1_240, 25, hour = 12),
                record("b", 4_200, 25, hour = 17),
                record("i", 5_000, 25, hour = 9).copy(type = RecordType.INCOME),
            )
        val today = buildHomeWeek(records, "$", 800L, at(25), toItem).days[2]
        assertEquals(5_440L, today.totalCents)
        assertEquals(listOf("b", "a", "i"), today.entries.map { it.id })
    }

    // Scenario 5 and 8
    @Test
    fun week_dayOverPace_explainsBiggestEntry() {
        val records =
            listOf(
                record("g", 4_200, 25, hour = 17, note = "Groceries"),
                record("l", 1_240, 25, hour = 12),
                record("t", 350, 25, hour = 9),
                record("c", 500, 25, hour = 8),
            )
        val today = buildHomeWeek(records, "$", 800L, at(25), toItem).days[2]
        val pace = requireNotNull(today.pace)
        assertTrue(pace.isOver)
        assertEquals("$54.90", pace.overLabel)
        val why = requireNotNull(today.why)
        assertEquals("Groceries", why.name)
        assertEquals("$42", why.amountLabel)
        assertEquals(67, why.percent)
        assertEquals(listOf("g", "l", "c", "t"), today.biggestFirst.map { it.id })
    }

    // Scenario 6
    @Test
    fun week_dayOnPace_hasNoWhy() {
        val today = buildHomeWeek(listOf(record("t", 800, 25)), "$", 800L, at(25), toItem).days[2]
        assertFalse(requireNotNull(today.pace).isOver)
        assertNull(today.why)
    }

    // Scenario 7: no budget means no pace line
    @Test
    fun week_withoutSafePace_hasNoPaceLine() {
        val today = buildHomeWeek(listOf(record("t", 800, 25)), "$", null, at(25), toItem).days[2]
        assertNull(today.pace)
    }

    // REQ-HOME-2 C14, C18 / R14, R15
    @Test
    fun pastWeek_showsItsDaysAndTotals_withoutPaceOrWhy() {
        val records = listOf(record("p", 4_830, 18), record("q", 9_000, 20), record("t", 6_290, 25))
        val week = buildHomeWeek(records, "$", 800L, at(25), toItem, weekOffset = -1)

        assertEquals(-1, week.weekOffset)
        assertEquals("May 16 – 22", week.rangeLabel)
        assertEquals("$138.30", week.weekTotalLabel)
        assertEquals("$48.30", week.days[2].totalLabel)
        assertEquals(1, week.days[2].entries.size)
        assertTrue(week.days.none { it.isToday || it.isFuture })
        assertTrue(week.days.all { it.pace == null && it.why == null })
    }

    // REQ-HOME-2 C17 / R14
    @Test
    fun oldestWeek_cannotGoPrevious() {
        val records = listOf(record("p", 4_830, 18), record("t", 6_290, 25))

        assertTrue(buildHomeWeek(records, "$", 800L, at(25), toItem).canGoPrevious)
        assertFalse(buildHomeWeek(records, "$", 800L, at(25), toItem, weekOffset = -1).canGoPrevious)
        assertFalse(buildHomeWeek(emptyList(), "$", 800L, at(25), toItem).canGoPrevious)
    }

    // REQ-HOME-2 R14: a range across two months names both
    @Test
    fun rangeLabel_acrossMonths_namesBothMonths() {
        val week = buildHomeWeek(listOf(record("p", 100, 2)), "$", null, at(2), toItem, weekOffset = -1)

        assertEquals("Apr 25 – May 1", week.rangeLabel)
    }

    // REQ-HOME-2 C26 / R12: the week is rebuilt from the records, so a deleted entry is gone
    @Test
    fun pastWeek_afterDelete_reflectsTheRemainingEntries() {
        val before = listOf(record("p", 4_830, 18), record("x", 1_000, 18))
        val after = before.filterNot { it.id.value == "x" }

        assertEquals("$58.30", buildHomeWeek(before, "$", null, at(25), toItem, weekOffset = -1).days[2].totalLabel)
        assertEquals("$48.30", buildHomeWeek(after, "$", null, at(25), toItem, weekOffset = -1).days[2].totalLabel)
    }

    // REQ-HOME-2 R18, C28: full → whole units → short form, rounded down
    @Test
    fun barValueLabels_shortenFromFullToShortForm() {
        assertEquals(listOf("$62.90", "$62"), barValueLabels(6_290, "$"))
        assertEquals(listOf("$8"), barValueLabels(800, "$"))
        assertEquals(listOf("$1,240.50", "$1,240", "$1.2K"), barValueLabels(124_050, "$"))
        assertEquals(
            listOf("$999,999,999.99", "$999,999,999", "$999.9M"),
            barValueLabels(99_999_999_999, "$"),
        )
        assertEquals(listOf("$2,000", "$2K"), barValueLabels(200_000, "$"))
        assertTrue(barValueLabels(0, "$").isEmpty())
    }

    // REQ-HOME-2 R16: every day carries its own date for long-press and Journal
    @Test
    fun week_daysCarryTheirStartOfDay() {
        val week = buildHomeWeek(emptyList(), "$", null, at(25), toItem, weekOffset = -1)

        assertEquals(at(18, hour = 0).timeInMillis, week.days[2].dayStartMillis)
    }
}
