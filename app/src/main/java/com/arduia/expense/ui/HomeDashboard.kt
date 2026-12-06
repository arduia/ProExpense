package com.arduia.expense.ui

import com.arduia.expense.domain.DayPace
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.SpendPace
import com.arduia.expense.domain.isVisibleInHomeRecents
import com.arduia.expense.domain.kind
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.PlatformDateFormatter
import com.arduia.expense.ui.preview.HomeDayPaceState
import com.arduia.expense.ui.preview.HomePaceState
import com.arduia.expense.ui.preview.HomeTransactionItem
import com.arduia.expense.ui.preview.HomeWeekDay
import com.arduia.expense.ui.preview.HomeWeekState
import com.arduia.expense.ui.preview.HomeWhyState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private const val DAYS_IN_WEEK = 7

/** Start of the calendar month that [now] falls in. */
internal fun monthStartOf(now: Calendar): Calendar =
    (now.clone() as Calendar).apply {
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

/** Whole days left in [now]'s month after today: 0 on the last day (US-HOME-5 FR2). */
internal fun daysRemainingAfterToday(now: Calendar): Int {
    val lastDay = now.getActualMaximum(Calendar.DAY_OF_MONTH)
    return lastDay - now.get(Calendar.DAY_OF_MONTH)
}

internal fun monthExpenseCents(
    records: List<FinanceRecord>,
    now: Calendar,
): Long {
    val start = monthStartOf(now)
    val end = (start.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
    return records
        .filter {
            it.type == RecordType.EXPENSE &&
                it.recordedAtEpochMillis >= start.timeInMillis &&
                it.recordedAtEpochMillis < end.timeInMillis
        }.sumOf { it.homeCurrencyMoney.amount.valueInCents }
}

/** US-HOME-5 / REQ-HOME-2 R1–R4: the budget ring card, or null when no budget is set. */
internal fun buildHomePace(
    spentCents: Long,
    budgetCents: Long?,
    daysRemainingAfterToday: Int,
    symbol: String,
): HomePaceState? {
    if (budgetCents == null || budgetCents <= 0L) return null
    val pace = SpendPace.month(budgetCents, spentCents, daysRemainingAfterToday)
    return HomePaceState(
        percentUsed = pace.percentUsed,
        ringFraction = pace.ringFraction,
        isOverBudget = pace.isOverBudget,
        safePerDayCents = pace.safePerDayCents,
        safePerDayLabel = pace.safePerDayCents?.let { AmountInput.formatMoney(it, symbol) },
        overLabel = AmountInput.formatMoney(pace.overCents, symbol),
        leftLabel = AmountInput.formatMoney(pace.leftCents, symbol),
        spentLabel = AmountInput.formatMoney(spentCents, symbol),
        budgetLabel = AmountInput.formatMoney(budgetCents, symbol),
        daysToGo = daysRemainingAfterToday,
    )
}

/**
 * REQ-HOME-2 R5–R9, R14, R15: the week [weekOffset] weeks from the current one (locale week start),
 * one entry per day with its total, entries in time order and biggest-first, and — for the current
 * week only — the pace line against [safePerDayCents].
 */
internal fun buildHomeWeek(
    records: List<FinanceRecord>,
    symbol: String,
    safePerDayCents: Long?,
    now: Calendar,
    toItem: (FinanceRecord) -> HomeTransactionItem,
    weekOffset: Int = 0,
): HomeWeekState {
    val todayKey = PlatformDateFormatter.dayKey(now.timeInMillis)
    val weekStart =
        (now.clone() as Calendar).apply {
            timeInMillis = HomeWeekNavigation.weekStartOf(now.timeInMillis, now)
            add(Calendar.DAY_OF_YEAR, weekOffset * DAYS_IN_WEEK)
        }
    val letterFormat = SimpleDateFormat("EEEEE", Locale.getDefault())
    val captionFormat = SimpleDateFormat("EEE · MMM d", Locale.US)
    val byDay = records.groupBy { PlatformDateFormatter.dayKey(it.recordedAtEpochMillis) }
    // R15: safe-to-spend is a current-month figure, so past weeks carry no pace line or "why".
    val weekSafePerDay = safePerDayCents.takeIf { weekOffset == 0 }

    var reachedToday = false
    val raw =
        (0 until DAYS_IN_WEEK).map { index ->
            val day = (weekStart.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, index) }
            val key = PlatformDateFormatter.dayKey(day.timeInMillis)
            val isToday = key == todayKey
            val isFuture = reachedToday && !isToday
            if (isToday) reachedToday = true
            val dayRecords = byDay[key].orEmpty().sortedByDescending { it.recordedAtEpochMillis }
            Triple(day, isToday to isFuture, dayRecords)
        }
    val dayTotals = raw.map { (_, _, dayRecords) -> dayRecords.expenseCents() }
    val maxTotal = dayTotals.maxOrNull()?.takeIf { it > 0L }

    val days =
        raw.mapIndexed { index, (day, flags, dayRecords) ->
            val (isToday, isFuture) = flags
            val totalCents = dayTotals[index]
            val visible = dayRecords.filter { it.kind().isVisibleInHomeRecents() }
            val entries = visible.map(toItem)
            val biggestFirst = visible.sortedByDescending { it.homeCurrencyMoney.amount.valueInCents }
            val dayPace = weekSafePerDay?.let { SpendPace.day(totalCents, it) }
            HomeWeekDay(
                letter = letterFormat.format(day.time),
                caption = captionFormat.format(day.time),
                totalCents = totalCents,
                totalLabel = AmountInput.formatMoney(totalCents, symbol),
                barFraction = if (maxTotal == null) 0f else totalCents.toFloat() / maxTotal,
                isToday = isToday,
                isFuture = isFuture,
                entries = entries,
                biggestFirst = biggestFirst.map(toItem),
                pace = dayPace?.toState(weekSafePerDay, totalCents, symbol),
                why =
                    (dayPace as? DayPace.Over)
                        ?.let {
                            biggestFirst.firstOrNull { record -> record.type == RecordType.EXPENSE }
                        }?.let { biggest -> whyFor(biggest, totalCents, isToday, symbol, toItem(biggest).note) },
                valueLabels = barValueLabels(totalCents, symbol),
                dayStartMillis = day.timeInMillis,
            )
        }
    return HomeWeekState(
        days = days,
        weekTotalLabel = AmountInput.formatMoney(dayTotals.sum(), symbol),
        todayIndex = raw.indexOfFirst { it.second.first }.coerceAtLeast(0),
        weekOffset = weekOffset,
        rangeLabel = weekRangeLabel(raw.first().first, raw.last().first),
        canGoPrevious =
            HomeWeekNavigation.canGoPrevious(
                selectedDay = weekStart.timeInMillis,
                now = now,
                oldestRecordMillis = records.minOfOrNull { it.recordedAtEpochMillis },
            ),
    )
}

/**
 * REQ-HOME-2 R18: the bar's value label, longest first — the full amount, then whole units, then a
 * short form ("$1.2K", "$999.9M") rounded down so it never overstates. The card shows the first one
 * that fits its cell. Empty for a day with no spend.
 */
internal fun barValueLabels(
    totalCents: Long,
    symbol: String,
): List<String> {
    if (totalCents <= 0L) return emptyList()
    val whole = totalCents / CENTS_PER_UNIT
    val labels = mutableListOf(AmountInput.formatMoney(totalCents, symbol))
    labels += AmountInput.formatMoney(whole * CENTS_PER_UNIT, symbol)
    val scale = SHORT_SCALES.lastOrNull { (unit, _) -> whole >= unit }
    if (scale != null) {
        val (unit, suffix) = scale
        val tenths = whole * TENTHS / unit
        val shortValue = if (tenths % TENTHS == 0L) "${tenths / TENTHS}" else "${tenths / TENTHS}.${tenths % TENTHS}"
        labels += symbol + shortValue + suffix
    }
    return labels.distinct()
}

private fun weekRangeLabel(
    first: Calendar,
    last: Calendar,
): String {
    val start = SimpleDateFormat("MMM d", Locale.US).format(first.time)
    val sameMonth = first.get(Calendar.MONTH) == last.get(Calendar.MONTH)
    val end = SimpleDateFormat(if (sameMonth) "d" else "MMM d", Locale.US).format(last.time)
    return "$start – $end"
}

private const val CENTS_PER_UNIT = 100L
private const val TENTHS = 10L
private val SHORT_SCALES = listOf(1_000L to "K", 1_000_000L to "M", 1_000_000_000L to "B")

private fun List<FinanceRecord>.expenseCents(): Long =
    filter { it.type == RecordType.EXPENSE }.sumOf { it.homeCurrencyMoney.amount.valueInCents }

private fun DayPace.toState(
    safePerDayCents: Long,
    totalCents: Long,
    symbol: String,
): HomeDayPaceState? =
    when (this) {
        DayPace.None -> null
        DayPace.OnPace -> {
            val fraction = if (safePerDayCents > 0L) totalCents.toFloat() / safePerDayCents else 0f
            HomeDayPaceState(
                isOver = false,
                overLabel = null,
                safeLabel = AmountInput.formatMoney(safePerDayCents, symbol),
                barFraction = fraction.coerceAtMost(1f),
            )
        }
        is DayPace.Over ->
            HomeDayPaceState(
                isOver = true,
                overLabel = AmountInput.formatMoney(overCents, symbol),
                safeLabel = AmountInput.formatMoney(safePerDayCents, symbol),
                barFraction = 1f,
            )
    }

private fun whyFor(
    biggest: FinanceRecord,
    totalCents: Long,
    isToday: Boolean,
    symbol: String,
    name: String,
): HomeWhyState {
    val cents = biggest.homeCurrencyMoney.amount.valueInCents
    return HomeWhyState(
        name = name,
        amountLabel = AmountInput.formatMoney(cents, symbol),
        percent = SpendPace.sharePercent(cents, totalCents),
        isToday = isToday,
    )
}
