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
 * REQ-HOME-2 R5–R9: the current week (locale week start), one entry per day with its total,
 * entries in time order and biggest-first, and the pace line against [safePerDayCents].
 */
internal fun buildHomeWeek(
    records: List<FinanceRecord>,
    symbol: String,
    safePerDayCents: Long?,
    now: Calendar,
    toItem: (FinanceRecord) -> HomeTransactionItem,
): HomeWeekState {
    val todayKey = PlatformDateFormatter.dayKey(now.timeInMillis)
    val weekStart =
        (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            val offset = (get(Calendar.DAY_OF_WEEK) - firstDayOfWeek + DAYS_IN_WEEK) % DAYS_IN_WEEK
            add(Calendar.DAY_OF_YEAR, -offset)
        }
    val letterFormat = SimpleDateFormat("EEEEE", Locale.getDefault())
    val captionFormat = SimpleDateFormat("EEE · MMM d", Locale.US)
    val byDay = records.groupBy { PlatformDateFormatter.dayKey(it.recordedAtEpochMillis) }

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
            val dayPace = safePerDayCents?.let { SpendPace.day(totalCents, it) }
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
                pace = dayPace?.toState(safePerDayCents, totalCents, symbol),
                why =
                    (dayPace as? DayPace.Over)
                        ?.let {
                            biggestFirst.firstOrNull { record -> record.type == RecordType.EXPENSE }
                        }?.let { biggest -> whyFor(biggest, totalCents, isToday, symbol, toItem(biggest).note) },
            )
        }
    return HomeWeekState(
        days = days,
        weekTotalLabel = AmountInput.formatMoney(dayTotals.sum(), symbol),
        todayIndex = raw.indexOfFirst { it.second.first }.coerceAtLeast(0),
    )
}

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
