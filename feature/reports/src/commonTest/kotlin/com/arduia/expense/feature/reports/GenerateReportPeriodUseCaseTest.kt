package com.arduia.expense.feature.reports

import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private fun record(
    id: String,
    categoryId: String,
    amountCents: Long,
    recordedAtEpochMillis: Long,
    type: RecordType = RecordType.EXPENSE,
) = FinanceRecord(
    id = RecordId(id),
    money = Money(Amount(amountCents), CurrencyCode("USD")),
    homeCurrencyMoney = Money(Amount(amountCents), CurrencyCode("USD")),
    categoryId = CategoryId(categoryId),
    type = type,
    note = null,
    recordedAtEpochMillis = recordedAtEpochMillis,
)

class GenerateReportPeriodUseCaseTest {
    private val useCase = GenerateReportPeriodUseCase()

    @Test
    fun invoke_returnsEmptyResultWhenNoRecordsInPeriod() {
        val result = useCase(emptyList(), periodStartEpochMillis = 0, periodEndEpochMillis = 100, daysInPeriod = 7)

        assertTrue(result.empty)
        assertEquals(0L, result.totalCents)
        assertEquals(0L, result.dailyAvgCents)
        assertEquals(emptyList(), result.categories)
    }

    @Test
    fun invoke_filtersByTypeAndDateRangeAndComputesTotals() {
        val records =
            listOf(
                record("r1", "food", 1000, recordedAtEpochMillis = 10),
                record("r2", "food", 500, recordedAtEpochMillis = 50, type = RecordType.INCOME),
                record("r3", "food", 2000, recordedAtEpochMillis = 200),
                record("r4", "food", 3000, recordedAtEpochMillis = 99),
            )

        val result = useCase(records, periodStartEpochMillis = 0, periodEndEpochMillis = 100, daysInPeriod = 4)

        assertEquals(false, result.empty)
        assertEquals(4000L, result.totalCents)
        assertEquals(1000L, result.dailyAvgCents)
    }

    @Test
    fun invoke_returnsTopFiveCategoriesSortedDescendingWithFraction() {
        val records =
            (1..5).map { i ->
                record("r$i", "cat$i", amountCents = (100L * i), recordedAtEpochMillis = 10)
            }

        val result = useCase(records, periodStartEpochMillis = 0, periodEndEpochMillis = 100, daysInPeriod = 1)

        assertEquals(5, result.categories.size)
        assertEquals("cat5", result.categories.first().categoryId)
        assertEquals("cat1", result.categories.last().categoryId)
        val totalCents = result.totalCents
        assertEquals(500f / totalCents, result.categories.first().fraction)
    }

    @Test
    fun invoke_rollsUpCategoriesBeyondTopFiveIntoOther() {
        val records =
            (1..7).map { i ->
                record("r$i", "cat$i", amountCents = (100L * i), recordedAtEpochMillis = 10)
            }

        val result = useCase(records, periodStartEpochMillis = 0, periodEndEpochMillis = 100, daysInPeriod = 1)

        assertEquals(6, result.categories.size)
        assertEquals("cat7", result.categories.first().categoryId)
        val other = result.categories.last()
        assertEquals(REPORT_OTHER_CATEGORY_ID, other.categoryId)
        assertTrue(other.isOtherRollup)
        // cat1 (100) + cat2 (200) roll up into Other.
        assertEquals(300L, other.amountCents)
        val totalCents = result.totalCents
        assertEquals(300f / totalCents, other.fraction)
    }

    @Test
    fun invoke_omitsOtherBucketWhenFiveOrFewerCategories() {
        val records =
            (1..5).map { i ->
                record("r$i", "cat$i", amountCents = (100L * i), recordedAtEpochMillis = 10)
            }

        val result = useCase(records, periodStartEpochMillis = 0, periodEndEpochMillis = 100, daysInPeriod = 1)

        assertTrue(result.categories.none { it.isOtherRollup })
    }

    @Test
    fun invoke_flagsAllUncategorizedWhenEveryRecordIsUncategorized() {
        val records =
            listOf(
                record("r1", "uncategorized", 1000, recordedAtEpochMillis = 10),
                record("r2", "uncategorized", 500, recordedAtEpochMillis = 20),
            )

        val result = useCase(records, periodStartEpochMillis = 0, periodEndEpochMillis = 100, daysInPeriod = 1)

        assertTrue(result.allUncategorized)
    }

    @Test
    fun invoke_doesNotFlagAllUncategorizedWhenOnlySomeRecordsAreUncategorized() {
        val records =
            listOf(
                record("r1", "uncategorized", 1000, recordedAtEpochMillis = 10),
                record("r2", "food", 500, recordedAtEpochMillis = 20),
            )

        val result = useCase(records, periodStartEpochMillis = 0, periodEndEpochMillis = 100, daysInPeriod = 1)

        assertEquals(false, result.allUncategorized)
    }

    @Test
    fun invoke_zeroDaysInPeriodAvoidsDivisionByZero() {
        val records = listOf(record("r1", "food", 1000, recordedAtEpochMillis = 10))

        val result = useCase(records, periodStartEpochMillis = 0, periodEndEpochMillis = 100, daysInPeriod = 0)

        assertEquals(0L, result.dailyAvgCents)
    }

    // US-REP-4 Scenario 4: one expense total per day of the week; income ignored; empty days are 0.
    @Test
    fun invoke_bucketsExpensesPerDayOfThePeriod() {
        val day = 86_400_000L
        val records =
            listOf(
                record("r1", "food", 1000, recordedAtEpochMillis = 10),
                record("r2", "food", 500, recordedAtEpochMillis = day + 5),
                record("r3", "food", 700, recordedAtEpochMillis = day + 9),
                record("r4", "food", 9000, recordedAtEpochMillis = day + 20, type = RecordType.INCOME),
                record("r5", "bills", 300, recordedAtEpochMillis = 6 * day + 1),
            )

        val result = useCase(records, periodStartEpochMillis = 0, periodEndEpochMillis = 7 * day, daysInPeriod = 7)

        assertEquals(listOf(1000L, 1200L, 0L, 0L, 0L, 0L, 300L), result.dailyCents)
    }

    @Test
    fun invoke_emptyPeriod_hasAZeroForEveryDay() {
        val result = useCase(emptyList(), periodStartEpochMillis = 0, periodEndEpochMillis = 100, daysInPeriod = 7)

        assertEquals(List(7) { 0L }, result.dailyCents)
    }

    // US-REP-4 Scenario 4: days follow local midnights, so a 23h DST day keeps its late records.
    @Test
    fun expenseTotalsPerDay_shortDstDay_keepsLateRecordOnThatDay() {
        val hour = 3_600_000L
        val dayStarts = listOf(0L, 23 * hour, 47 * hour)
        val records =
            listOf(
                record("r1", "food", 400, recordedAtEpochMillis = 22 * hour + 30),
                record("r2", "food", 600, recordedAtEpochMillis = 23 * hour + 30),
                record("r3", "food", 200, recordedAtEpochMillis = 70 * hour),
            )

        val totals = expenseTotalsPerDay(records, dayStarts, endEpochMillis = 71 * hour)

        assertEquals(listOf(400L, 600L, 200L), totals)
    }

    // REQ-UI-3 R4 / C7 / C11: per-day entry counts count expenses only and keep empty days at zero.
    @Test
    fun expenseCountsPerDay_countsExpensesPerDay_ignoringIncomeAndOutsideRecords() {
        val day = 86_400_000L
        val records =
            listOf(
                record("r1", "food", 400, recordedAtEpochMillis = 10),
                record("r2", "food", 600, recordedAtEpochMillis = 20),
                record("r3", "food", 900, recordedAtEpochMillis = 20, type = RecordType.INCOME),
                record("r4", "food", 200, recordedAtEpochMillis = 2 * day + 5),
                record("r5", "food", 200, recordedAtEpochMillis = 9 * day),
            )

        val counts = expenseCountsPerDay(records, periodStartEpochMillis = 0L, days = 7)

        assertEquals(listOf(2, 0, 1, 0, 0, 0, 0), counts)
    }
}
