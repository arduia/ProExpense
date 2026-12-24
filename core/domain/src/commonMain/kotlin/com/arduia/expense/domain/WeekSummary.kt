package com.arduia.expense.domain

private const val DAYS_IN_WEEK = 7
private const val LEADING_CATEGORIES = 3
private const val PERCENT = 100

/**
 * [dayStarts] are the eight local midnights bounding the seven days, so a 23h or 25h day keeps its own
 * entries; [previousDayStarts] bound the week before the same way; [elapsedDays] is the days up to and
 * including today (7 for a past week).
 */
data class WeekBounds(
    val dayStarts: List<Long>,
    val previousDayStarts: List<Long>,
    val elapsedDays: Int,
)

/**
 * [isOther] marks the user's own "Other" and uncategorised entries, which always count in the last cell;
 * [nameOf] orders equal amounts.
 */
class WeekCategoryNaming(
    val isOther: (CategoryId) -> Boolean,
    val nameOf: (CategoryId) -> String,
)

/** One strip cell: a single category, or everything else when [categoryId] is null. */
data class WeekCategory(
    val categoryId: CategoryId?,
    val centsPerDay: List<Long>,
    val biggest: FinanceRecord,
) {
    val totalCents: Long get() = centsPerDay.sum()
}

/** REQ-HOME-5 R1–R7: the figures of one week of expenses in the home currency. */
class WeekSummary private constructor(
    val centsPerDay: List<Long>,
    val averageCents: Long,
    /** This week's total minus the same days of the week before; null when nothing came before this week. */
    val changeCents: Long?,
    /** Largest first, the rest of the categories last. */
    val categories: List<WeekCategory>,
) {
    val totalCents: Long get() = centsPerDay.sum()

    fun share(category: WeekCategory): Int =
        if (totalCents == 0L) 0 else ((category.totalCents * PERCENT + totalCents / 2) / totalCents).toInt()

    companion object {
        fun of(
            records: List<FinanceRecord>,
            bounds: WeekBounds,
            naming: WeekCategoryNaming,
        ): WeekSummary {
            val (dayStarts, previousDayStarts, elapsedDays) = bounds
            require(dayStarts.size == DAYS_IN_WEEK + 1 && previousDayStarts.size == DAYS_IN_WEEK + 1)
            val expenses = records.filter { it.type == RecordType.EXPENSE }
            val days = elapsedDays.coerceIn(1, DAYS_IN_WEEK)
            val week = expenses.between(dayStarts.first(), dayStarts.last())
            val centsPerDay = perDay(week, dayStarts)
            val previous = expenses.between(previousDayStarts.first(), previousDayStarts[days]).sumOf { it.homeCents }
            val hasEarlier = expenses.any { it.recordedAtEpochMillis < dayStarts.first() }
            return WeekSummary(
                centsPerDay = centsPerDay,
                averageCents = centsPerDay.sum() / days,
                changeCents = (centsPerDay.sum() - previous).takeIf { hasEarlier },
                categories = categoriesOf(week, dayStarts, naming),
            )
        }

        private fun categoriesOf(
            week: List<FinanceRecord>,
            dayStarts: List<Long>,
            naming: WeekCategoryNaming,
        ): List<WeekCategory> {
            val largestFirst =
                compareByDescending<Pair<CategoryId, List<FinanceRecord>>> { (_, entries) ->
                    entries.sumOf { it.homeCents }
                }.thenBy { (id, _) -> naming.nameOf(id) }
            val (others, named) =
                week
                    .groupBy { it.categoryId }
                    .toList()
                    .sortedWith(largestFirst)
                    .partition { (id, _) -> naming.isOther(id) }
            // Four named categories and nothing else: the fourth keeps its name instead of becoming "Other".
            val shown = if (others.isEmpty() && named.size == LEADING_CATEGORIES + 1) named.size else LEADING_CATEGORIES
            val cells = named.take(shown).map { (id, entries) -> cell(id, entries, dayStarts) }
            val rest = (named.drop(shown) + others).flatMap { (_, entries) -> entries }
            return if (rest.isEmpty()) cells else cells + cell(null, rest, dayStarts)
        }

        private fun cell(
            id: CategoryId?,
            records: List<FinanceRecord>,
            dayStarts: List<Long>,
        ) = WeekCategory(
            categoryId = id,
            centsPerDay = perDay(records, dayStarts),
            biggest = records.sortedByDescending { it.recordedAtEpochMillis }.maxBy { it.homeCents },
        )

        private fun perDay(
            records: List<FinanceRecord>,
            dayStarts: List<Long>,
        ): List<Long> {
            val totals = LongArray(DAYS_IN_WEEK)
            records.forEach { record ->
                val day = dayStarts.indexOfLast { it <= record.recordedAtEpochMillis }
                if (day in totals.indices) totals[day] += record.homeCents
            }
            return totals.toList()
        }

        private fun List<FinanceRecord>.between(
            start: Long,
            end: Long,
        ) = filter { it.recordedAtEpochMillis >= start && it.recordedAtEpochMillis < end }

        private val FinanceRecord.homeCents: Long get() = homeCurrencyMoney.amount.valueInCents
    }
}
