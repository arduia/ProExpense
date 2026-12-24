package com.arduia.expense.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** REQ-HOME-5 R1–R7. Days are 100 ms long here: the week starts at 700, the one before at 0. */
class WeekSummaryTest {
    private val starts = List(8) { 700L + it * 100 }
    private val previous = List(8) { it * 100L }
    private var ids = 0

    private fun expense(
        cents: Long,
        at: Long,
        category: String = "food",
        type: RecordType = RecordType.EXPENSE,
    ) = FinanceRecord(
        id = RecordId("r${ids++}"),
        money = Money(Amount(cents), CurrencyCode("USD")),
        homeCurrencyMoney = Money(Amount(cents), CurrencyCode("USD")),
        categoryId = CategoryId(category),
        type = type,
        note = null,
        recordedAtEpochMillis = at,
    )

    private fun summary(
        records: List<FinanceRecord>,
        elapsed: Int = 7,
    ) = WeekSummary.of(
        records,
        WeekBounds(starts, previous, elapsed),
        WeekCategoryNaming(isOther = { it.value == "other" }, nameOf = { it.value }),
    )

    private fun WeekSummary.cells() = categories.map { (it.categoryId?.value ?: "-") to it.totalCents }

    // R1, C1: ÷ 7 and rounded down to the cent; R2: change from the week before
    @Test
    fun pastWeek_averagesSevenDaysRoundedDown_andComparesWithTheWeekBefore() {
        val result = summary(listOf(expense(17_750, 700), expense(15_930, 100)))
        assertEquals(2_535L, result.averageCents)
        assertEquals(1_820L, result.changeCents)
    }

    // R1, R2, C2: the current week counts elapsed days, against the same days a week earlier
    @Test
    fun currentWeek_averagesElapsedDays_andComparesTheSameDays() {
        val records = listOf(expense(7_680, 1_000), expense(8_880, 300), expense(5_000, 400))
        val result = summary(records, elapsed = 4)
        assertEquals(1_920L, result.averageCents)
        assertEquals(-1_200L, result.changeCents)
    }

    // R2, C3
    @Test
    fun firstWeekEver_hasNoComparison() {
        assertNull(summary(listOf(expense(1_200, 700))).changeCents)
    }

    // R4, C4: empty week; R7: income is not counted
    @Test
    fun weekWithoutExpenses_isEmpty() {
        val result = summary(listOf(expense(900, 700, type = RecordType.INCOME), expense(500, 100)))
        assertEquals(0L, result.totalCents)
        assertEquals(-500L, result.changeCents)
        assertEquals(emptyList(), result.categories)
    }

    // R5, C12: four categories keep their names
    @Test
    fun fourCategories_areAllNamed() {
        val result = summary(listOf("a", "b", "c", "d").mapIndexed { i, c -> expense(400L - i, 700, c) })
        assertEquals(listOf("a" to 400L, "b" to 399L, "c" to 398L, "d" to 397L), result.cells())
    }

    // R5: three largest and Other; equal amounts by name
    @Test
    fun fiveCategories_foldTheSmallestIntoOther() {
        val records = listOf("e", "b", "a", "c", "d").map { expense(100, 700, it) }
        assertEquals(listOf("a" to 100L, "b" to 100L, "c" to 100L, "-" to 200L), summary(records).cells())
    }

    // R5, C13: the user's own Other counts in the last cell even when largest
    @Test
    fun usersOwnOther_isAlwaysLast() {
        val result = summary(listOf(expense(900, 700, "other"), expense(100, 700, "a"), expense(50, 700, "b")))
        assertEquals(listOf("a" to 100L, "b" to 50L, "-" to 900L), result.cells())
    }

    // R7, R12: per-day amounts, biggest expense and share of a category
    @Test
    fun category_hasPerDayAmounts_biggestExpense_andShare() {
        val records = listOf(expense(1_800, 1_100, "fun"), expense(2_800, 1_200, "fun"), expense(13_150, 700))
        val result = summary(records)
        val funCell = result.categories.first { it.categoryId?.value == "fun" }
        assertEquals(listOf(0L, 0L, 0L, 0L, 1_800L, 2_800L, 0L), funCell.centsPerDay)
        assertEquals(2_800L, funCell.biggest.homeCurrencyMoney.amount.valueInCents)
        assertEquals(26, result.share(funCell))
    }
}
