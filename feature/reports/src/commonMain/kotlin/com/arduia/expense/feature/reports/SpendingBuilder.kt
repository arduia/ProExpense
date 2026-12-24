package com.arduia.expense.feature.reports

import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.RecordKind
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.kind
import kotlinx.datetime.LocalDate

private const val WHOLE = 100
private const val GROUPS = 3

internal fun spendingPart(
    inputs: ReportInputs,
    period: ReportPeriod,
): SpendingPart {
    val spent = inputs.expenses(period.span)
    val total = spent.sumOf { it.homeCents }
    val compared = inputs.expenses(period.comparedWith(inputs.today)).sumOf { it.homeCents }
    val hasEarlier = inputs.personal.any { it.record.type == RecordType.EXPENSE && it.day < period.start }
    val soFar = period.soFar(inputs.today)
    val parts = if (period.kind == ReportPeriodKind.Year) soFar.end.monthNumber else soFar.days
    val perTile = spent.groupBy { period.tileOf(it.day) }.mapValues { (_, rows) -> rows.sumOf { it.homeCents } }
    return SpendingPart(
        totalCents = total,
        changeCents = (total - compared).takeIf { hasEarlier },
        averageCents = total.dividedBy(parts),
        categories = categoryTotals(spent),
        highest =
            perTile.entries
                .filter { it.value > 0 }
                .sortedBy { it.key }
                .maxByOrNull { it.value }
                ?.let { DayTotal(it.key, it.value) },
        biggest = spent.filter { it.homeCents > 0 }.maxByOrNull { it.homeCents },
        perTile = perTile,
        levels = spendingLevels(perTile),
    )
}

/** What an entry is grouped under: its category, or what it really is when that category is only bookkeeping (R8). */
fun FinanceRecord.reportCategoryKey(): String =
    when (kind()) {
        RecordKind.DEBT_LENT -> REPORT_LENT_KEY
        RecordKind.SPLIT -> REPORT_SHARED_KEY
        else -> categoryId.value
    }

/** Largest first; equal amounts by key, so the order never jumps. */
internal fun categoryTotals(spent: List<DayedRecord>): List<CategoryTotal> {
    val groups =
        spent
            .groupBy { it.record.reportCategoryKey() }
            .map { (key, rows) -> Triple(key, rows.sumOf { it.homeCents }, rows.size) }
            .sortedWith(compareByDescending<Triple<String, Long, Int>> { it.second }.thenBy { it.first })
    val percents = wholePercents(groups.map { it.second })
    return groups.mapIndexed { index, (key, cents, entries) -> CategoryTotal(key, cents, percents[index], entries) }
}

/** Largest remainder: every share is rounded down, then the missing points go to those that lost the most. */
internal fun wholePercents(cents: List<Long>): List<Int> {
    val total = cents.sum()
    if (total <= 0L) return cents.map { 0 }
    val shares = cents.map { it.toDouble() / total * WHOLE }
    val floors = shares.map { it.toInt() }
    val missing = (WHOLE - floors.sum()).coerceAtLeast(0)
    val raised =
        shares.indices
            .sortedByDescending { shares[it] - floors[it] }
            .take(missing)
            .toSet()
    return floors.mapIndexed { index, floor -> if (index in raised) floor + 1 else floor }
}

/** Splits the tiles that have spending into three equal groups by rank; equal amounts share a level. */
internal fun spendingLevels(perTile: Map<LocalDate, Long>): Map<LocalDate, SpendingLevel> {
    val ranked = perTile.values.filter { it > 0 }.sorted()
    val firstRank = HashMap<Long, Int>()
    ranked.forEachIndexed { rank, cents -> if (cents !in firstRank) firstRank[cents] = rank }
    return perTile.mapValues { (_, cents) ->
        val rank = firstRank[cents]
        if (rank == null) SpendingLevel.None else SpendingLevel.entries[1 + rank * GROUPS / ranked.size]
    }
}
