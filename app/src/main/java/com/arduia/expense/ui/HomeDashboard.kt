package com.arduia.expense.ui

import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.UNCATEGORIZED_CATEGORY_ID
import com.arduia.expense.domain.WeekBounds
import com.arduia.expense.domain.WeekCategoryNaming
import com.arduia.expense.domain.WeekSummary
import com.arduia.expense.domain.isVisibleInHomeRecents
import com.arduia.expense.domain.kind
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.PlatformDateFormatter
import com.arduia.expense.ui.design.resolveCategoryLabel
import com.arduia.expense.ui.design.weekBarLabels
import com.arduia.expense.ui.preview.HOME_WEEK_OTHER
import com.arduia.expense.ui.preview.HomeWeekBiggest
import com.arduia.expense.ui.preview.HomeWeekCategory
import com.arduia.expense.ui.preview.HomeWeekDay
import com.arduia.expense.ui.preview.HomeWeekOption
import com.arduia.expense.ui.preview.HomeWeekState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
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
 * REQ-HOME-5: the week [weekOffset] weeks from the current one (locale week start) with its days, average,
 * change from the week before, categories and the list of weeks the menu offers.
 */
internal fun buildHomeWeek(
    records: List<FinanceRecord>,
    symbol: String,
    now: Calendar,
    weekOffset: Int = 0,
    categoryNames: Map<String, String> = emptyMap(),
): HomeWeekState {
    val todayKey = PlatformDateFormatter.dayKey(now.timeInMillis)
    val weekStart =
        (now.clone() as Calendar).apply {
            timeInMillis = homeWeekStartOf(now.timeInMillis, now)
            add(Calendar.DAY_OF_YEAR, weekOffset * DAYS_IN_WEEK)
        }
    val byDay = records.groupBy { PlatformDateFormatter.dayKey(it.recordedAtEpochMillis) }
    val raw = homeWeekDays(weekStart, todayKey, byDay)
    val todayIndex = raw.indexOfFirst { it.second.first }
    val elapsedDays = if (todayIndex < 0) DAYS_IN_WEEK else todayIndex + 1
    val summary =
        WeekSummary.of(
            records = records,
            bounds =
                WeekBounds(
                    dayStarts = dayStartsFrom(weekStart),
                    previousDayStarts =
                        dayStartsFrom(
                            (weekStart.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -DAYS_IN_WEEK) },
                        ),
                    elapsedDays = elapsedDays,
                ),
            naming =
                WeekCategoryNaming(
                    isOther = { isOtherCategory(it.value, categoryNames) },
                    nameOf = { resolveCategoryLabel(it.value, categoryNames) },
                ),
        )
    return HomeWeekState(
        days = homeWeekDayStates(raw, summary, symbol),
        weekTotalLabel = AmountInput.formatMoney(summary.totalCents, symbol),
        todayIndex = todayIndex.coerceAtLeast(0),
        weekOffset = weekOffset,
        rangeLabel = weekRangeLabel(raw.first().first, raw.last().first),
        canGoPrevious =
            HomeWeekNavigation.canGoPrevious(
                selectedDay = weekStart.timeInMillis,
                now = now,
                oldestRecordMillis = records.minOfOrNull { it.recordedAtEpochMillis },
            ),
        averageCents = summary.averageCents,
        changeCents = summary.changeCents,
        categories = homeWeekCategories(summary, symbol, elapsedDays, categoryNames),
        weeks = homeWeekOptions(records, symbol, now),
        symbol = symbol,
    )
}

/** REQ-HOME-5 R5: the user's own "Other" and uncategorised entries always count in the last cell. */
private fun isOtherCategory(
    id: String,
    categoryNames: Map<String, String>,
): Boolean = id == UNCATEGORIZED_CATEGORY_ID || categoryNames[id]?.trim().equals("Other", ignoreCase = true)

/** The eight local midnights bounding the week that starts at [weekStart]. */
private fun dayStartsFrom(weekStart: Calendar): List<Long> =
    (0..DAYS_IN_WEEK).map {
        (weekStart.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, it) }.timeInMillis
    }

/** REQ-HOME-5 R16: every week from this one back to the week of the first entry, with its total. */
private fun homeWeekOptions(
    records: List<FinanceRecord>,
    symbol: String,
    now: Calendar,
): List<HomeWeekOption> {
    val current =
        (now.clone() as Calendar).apply { timeInMillis = homeWeekStartOf(now.timeInMillis, now) }
    val oldest = records.minOfOrNull { it.recordedAtEpochMillis } ?: now.timeInMillis
    val starts = mutableListOf(current)
    while (starts.last().timeInMillis > oldest) {
        starts += (starts.last().clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -DAYS_IN_WEEK) }
    }
    val ascending = starts.asReversed().map { it.timeInMillis }
    val end = (current.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, DAYS_IN_WEEK) }.timeInMillis
    val totals = LongArray(ascending.size)
    records.forEach { record ->
        val at = record.recordedAtEpochMillis
        if (record.type == RecordType.EXPENSE && at < end) {
            val found = ascending.binarySearch(at)
            val index = if (found >= 0) found else -found - 2
            if (index >= 0) totals[index] += record.homeCurrencyMoney.amount.valueInCents
        }
    }
    return starts.mapIndexed { back, start ->
        val last = (start.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, DAYS_IN_WEEK - 1) }
        HomeWeekOption(
            offset = -back,
            rangeLabel = weekRangeLabel(start, last),
            totalLabel = AmountInput.formatMoney(totals[ascending.size - 1 - back], symbol),
        )
    }
}

private fun weekRangeLabel(
    first: Calendar,
    last: Calendar,
): String {
    val start = SimpleDateFormat("MMM d", Locale.US).format(first.time)
    val sameMonth = first.get(Calendar.MONTH) == last.get(Calendar.MONTH)
    val end = SimpleDateFormat(if (sameMonth) "d" else "MMM d", Locale.US).format(last.time)
    return if (sameMonth) "$start–$end" else "$start – $end"
}

private fun homeWeekDayStates(
    raw: List<Triple<Calendar, Pair<Boolean, Boolean>, List<FinanceRecord>>>,
    summary: WeekSummary,
    symbol: String,
): List<HomeWeekDay> {
    val letterFormat = SimpleDateFormat("EEEEE", Locale.getDefault())
    val captionFormat = SimpleDateFormat("EEE · MMM d", Locale.US)
    val weekdayFormat = SimpleDateFormat("EEE", Locale.getDefault())
    val maxTotal = summary.centsPerDay.maxOrNull()?.takeIf { it > 0L }
    return raw.mapIndexed { index, (day, flags, dayRecords) ->
        val (isToday, isFuture) = flags
        val totalCents = summary.centsPerDay[index]
        HomeWeekDay(
            letter = letterFormat.format(day.time),
            caption = captionFormat.format(day.time),
            weekday = weekdayFormat.format(day.time),
            totalCents = totalCents,
            totalLabel = AmountInput.formatMoney(totalCents, symbol),
            barFraction = if (maxTotal == null) 0f else totalCents.toFloat() / maxTotal,
            isToday = isToday,
            isFuture = isFuture,
            entryCount = dayRecords.count { it.kind().isVisibleInHomeRecents() },
            valueLabels = weekBarLabels(totalCents, symbol),
            dayStartMillis = day.timeInMillis,
        )
    }
}

private fun homeWeekCategories(
    summary: WeekSummary,
    symbol: String,
    elapsedDays: Int,
    categoryNames: Map<String, String>,
): List<HomeWeekCategory> {
    val weekdayFormat = SimpleDateFormat("EEE", Locale.getDefault())
    return summary.categories.map { cell ->
        val biggest = cell.biggest
        HomeWeekCategory(
            id = cell.categoryId?.value ?: HOME_WEEK_OTHER,
            name = cell.categoryId?.let { resolveCategoryLabel(it.value, categoryNames) },
            centsPerDay = cell.centsPerDay,
            percent = summary.share(cell),
            averageCents = cell.totalCents / elapsedDays,
            biggest =
                HomeWeekBiggest(
                    recordId = biggest.id.value,
                    title =
                        biggest.note?.trim()?.takeIf { it.isNotEmpty() }
                            ?: resolveCategoryLabel(biggest.categoryId.value, categoryNames),
                    kind = biggest.kind(),
                    amountLabel = AmountInput.formatMoney(biggest.homeCurrencyMoney.amount.valueInCents, symbol),
                    weekday = weekdayFormat.format(Date(biggest.recordedAtEpochMillis)),
                ),
        )
    }
}
