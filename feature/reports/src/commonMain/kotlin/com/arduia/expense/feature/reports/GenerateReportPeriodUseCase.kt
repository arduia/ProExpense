package com.arduia.expense.feature.reports

import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.UNCATEGORIZED_CATEGORY_ID

/** Portable category breakdown within a report period. */
data class ReportCategoryBreakdown(
    val categoryId: String,
    val amountCents: Long,
    val fraction: Float,
    val isOtherRollup: Boolean = false,
)

/** Sentinel id for the rolled-up "Other" bucket beyond the top-5 ranked categories. */
const val REPORT_OTHER_CATEGORY_ID = "other"

/** Portable totals for a single reporting period (design plan §ReportsViewModel). */
data class ReportPeriodResult(
    val periodStartEpochMillis: Long,
    val totalCents: Long,
    val dailyAvgCents: Long,
    val daysInPeriod: Int,
    val categories: List<ReportCategoryBreakdown>,
    val empty: Boolean,
    /** True only when every expense in the period is Uncategorized (US-REP-3 Scenario 3). */
    val allUncategorized: Boolean = false,
    /** Expense total per day of the period, index 0 = the first day (US-REP-4 Scenario 4). */
    val dailyCents: List<Long> = emptyList(),
)

/** Computes spend totals and top-5 category breakdown for a date range, given raw epoch bounds. */
class GenerateReportPeriodUseCase {
    operator fun invoke(
        records: List<FinanceRecord>,
        periodStartEpochMillis: Long,
        periodEndEpochMillis: Long,
        daysInPeriod: Int,
    ): ReportPeriodResult {
        val inPeriod =
            records.filter { record ->
                record.type == RecordType.EXPENSE &&
                    record.recordedAtEpochMillis >= periodStartEpochMillis &&
                    record.recordedAtEpochMillis < periodEndEpochMillis
            }

        if (inPeriod.isEmpty()) {
            return ReportPeriodResult(
                periodStartEpochMillis = periodStartEpochMillis,
                totalCents = 0L,
                dailyAvgCents = 0L,
                daysInPeriod = daysInPeriod,
                categories = emptyList(),
                empty = true,
                dailyCents = List(daysInPeriod.coerceAtLeast(0)) { 0L },
            )
        }

        val totalCents = inPeriod.sumOf { it.homeCurrencyMoney.amount.valueInCents }
        val dailyAvgCents = if (daysInPeriod > 0) totalCents / daysInPeriod else 0L

        val rankedEntries =
            inPeriod
                .groupBy { it.categoryId.value }
                .mapValues { (_, group) -> group.sumOf { it.homeCurrencyMoney.amount.valueInCents } }
                .entries
                .sortedByDescending { it.value }

        val topEntries = rankedEntries.take(5)
        val otherCents = rankedEntries.drop(5).sumOf { it.value }

        val categories =
            topEntries.map { (categoryId, amountCents) ->
                val fraction = if (totalCents == 0L) 0f else amountCents.toFloat() / totalCents
                ReportCategoryBreakdown(categoryId, amountCents, fraction)
            } +
                if (otherCents > 0L) {
                    listOf(
                        ReportCategoryBreakdown(
                            categoryId = REPORT_OTHER_CATEGORY_ID,
                            amountCents = otherCents,
                            fraction = if (totalCents == 0L) 0f else otherCents.toFloat() / totalCents,
                            isOtherRollup = true,
                        ),
                    )
                } else {
                    emptyList()
                }

        return ReportPeriodResult(
            periodStartEpochMillis = periodStartEpochMillis,
            totalCents = totalCents,
            dailyAvgCents = dailyAvgCents,
            daysInPeriod = daysInPeriod,
            categories = categories,
            empty = false,
            allUncategorized = inPeriod.all { it.categoryId.value == UNCATEGORIZED_CATEGORY_ID },
            dailyCents = expenseTotalsPerDay(inPeriod, periodStartEpochMillis, daysInPeriod),
        )
    }
}

private const val DAY_MILLIS = 86_400_000L

/**
 * Expense total per day for [days] days from [periodStartEpochMillis] (US-REP-4 Scenario 4).
 * Income and records outside the span are ignored.
 */
fun expenseTotalsPerDay(
    records: List<FinanceRecord>,
    periodStartEpochMillis: Long,
    days: Int,
): List<Long> =
    expenseTotalsPerDay(
        records = records,
        dayStartsEpochMillis = List(days.coerceAtLeast(0)) { periodStartEpochMillis + it * DAY_MILLIS },
        endEpochMillis = periodStartEpochMillis + days.coerceAtLeast(0) * DAY_MILLIS,
    )

/**
 * Expense totals per day where each day starts at the matching [dayStartsEpochMillis] entry (ascending
 * local midnights, so a 23h or 25h DST day keeps its own records) and the last day ends at [endEpochMillis].
 */
fun expenseTotalsPerDay(
    records: List<FinanceRecord>,
    dayStartsEpochMillis: List<Long>,
    endEpochMillis: Long,
): List<Long> {
    val totals = LongArray(dayStartsEpochMillis.size)
    val start = dayStartsEpochMillis.firstOrNull() ?: return emptyList()
    records
        .filter { it.type == RecordType.EXPENSE && it.recordedAtEpochMillis in start until endEpochMillis }
        .forEach { record ->
            val index = dayStartsEpochMillis.indexOfLast { it <= record.recordedAtEpochMillis }
            totals[index] += record.homeCurrencyMoney.amount.valueInCents
        }
    return totals.toList()
}

/** Number of expense entries per day for [days] days from [periodStartEpochMillis]; same span rules as the totals. */
fun expenseCountsPerDay(
    records: List<FinanceRecord>,
    periodStartEpochMillis: Long,
    days: Int,
): List<Int> =
    expenseCountsPerDay(
        records = records,
        dayStartsEpochMillis = List(days.coerceAtLeast(0)) { periodStartEpochMillis + it * DAY_MILLIS },
        endEpochMillis = periodStartEpochMillis + days.coerceAtLeast(0) * DAY_MILLIS,
    )

/** Expense entry counts per day, where each day starts at the matching [dayStartsEpochMillis] entry. */
fun expenseCountsPerDay(
    records: List<FinanceRecord>,
    dayStartsEpochMillis: List<Long>,
    endEpochMillis: Long,
): List<Int> {
    val counts = IntArray(dayStartsEpochMillis.size)
    val start = dayStartsEpochMillis.firstOrNull() ?: return emptyList()
    records
        .filter { it.type == RecordType.EXPENSE && it.recordedAtEpochMillis in start until endEpochMillis }
        .forEach { record -> counts[dayStartsEpochMillis.indexOfLast { it <= record.recordedAtEpochMillis }]++ }
    return counts.toList()
}
