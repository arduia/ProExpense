package com.arduia.expense.ui

import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.isVisibleInHomeRecents
import com.arduia.expense.domain.kind
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.PlatformDateFormatter
import com.arduia.expense.ui.preview.HomeWeekDay
import com.arduia.expense.ui.preview.HomeWeekState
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

/**
 * REQ-HOME-2 R5, R14: the week [weekOffset] weeks from the current one (locale week start),
 * one cell per day with its total and how many entries it has.
 */
internal fun buildHomeWeek(
    records: List<FinanceRecord>,
    symbol: String,
    now: Calendar,
    weekOffset: Int = 0,
): HomeWeekState {
    val todayKey = PlatformDateFormatter.dayKey(now.timeInMillis)
    val weekStart =
        (now.clone() as Calendar).apply {
            timeInMillis = homeWeekStartOf(now.timeInMillis, now)
            add(Calendar.DAY_OF_YEAR, weekOffset * DAYS_IN_WEEK)
        }
    val letterFormat = SimpleDateFormat("EEEEE", Locale.getDefault())
    val captionFormat = SimpleDateFormat("EEE · MMM d", Locale.US)
    val byDay = records.groupBy { PlatformDateFormatter.dayKey(it.recordedAtEpochMillis) }
    val raw = homeWeekDays(weekStart, todayKey, byDay)
    val dayTotals = raw.map { (_, _, dayRecords) -> dayRecords.expenseCents() }
    val maxTotal = dayTotals.maxOrNull()?.takeIf { it > 0L }

    val days =
        raw.mapIndexed { index, (day, flags, dayRecords) ->
            val (isToday, isFuture) = flags
            val totalCents = dayTotals[index]
            HomeWeekDay(
                letter = letterFormat.format(day.time),
                caption = captionFormat.format(day.time),
                totalCents = totalCents,
                totalLabel = AmountInput.formatMoney(totalCents, symbol),
                barFraction = if (maxTotal == null) 0f else totalCents.toFloat() / maxTotal,
                isToday = isToday,
                isFuture = isFuture,
                entryCount = dayRecords.count { it.kind().isVisibleInHomeRecents() },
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
private const val THOUSAND = 1_000L
private const val MILLION = 1_000_000L
private const val BILLION = 1_000_000_000L
private val SHORT_SCALES = listOf(THOUSAND to "K", MILLION to "M", BILLION to "B")

private fun List<FinanceRecord>.expenseCents(): Long =
    filter { it.type == RecordType.EXPENSE }.sumOf { it.homeCurrencyMoney.amount.valueInCents }
