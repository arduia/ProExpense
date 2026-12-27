package com.arduia.expense.ui

import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.ui.design.PlatformDateFormatter
import java.util.Calendar

/**
 * REQ-HOME-2 R13, R14, R16, R17: the Home week card's selection is one local start-of-day in
 * epoch millis, `null` meaning today. The displayed week is derived from it, so a midnight or week
 * change can never leave a stale index. Selection never passes today and never goes before the
 * week of the oldest record (the current week when there are none). Every calculation copies
 * [now], so its time zone and first day of the week (the user's, REQ-MORE-4 R7) apply.
 */
internal object HomeWeekNavigation {
    fun weekOffsetOf(
        selectedDay: Long?,
        now: Calendar,
    ): Int {
        if (selectedDay == null) return 0
        val days = daysBetween(homeWeekStartOf(now.timeInMillis, now), homeWeekStartOf(selectedDay, now))
        return Math.floorDiv(days, DAYS_IN_WEEK)
    }

    /** The selected cell, 0 = the first day of the user's week. */
    fun dayIndexOf(
        selectedDay: Long?,
        now: Calendar,
    ): Int {
        val day = selectedDay ?: homeStartOfDay(now.timeInMillis, now)
        return daysBetween(homeWeekStartOf(day, now), day)
    }

    /** The date of cell [index] in the week [weekOffset] weeks from the current one; null = today. */
    fun dayAt(
        weekOffset: Int,
        index: Int,
        now: Calendar,
    ): Long? {
        val day =
            shiftDays(homeWeekStartOf(now.timeInMillis, now), weekOffset * DAYS_IN_WEEK + index, now)
        return day.takeUnless { it == homeStartOfDay(now.timeInMillis, now) }
    }

    /** R13: one day toward the start (-1) or the end (+1); unchanged at today and the oldest week. */
    fun stepDay(
        selectedDay: Long?,
        direction: Int,
        now: Calendar,
        oldestRecordMillis: Long?,
    ): Long? {
        val current = selectedDay ?: homeStartOfDay(now.timeInMillis, now)
        return bounded(shiftDays(current, direction, now), selectedDay, now, oldestRecordMillis)
    }

    /** R14: the same weekday [delta] weeks away, clamped to today; unchanged past the oldest week. */
    fun shiftWeek(
        selectedDay: Long?,
        delta: Int,
        now: Calendar,
        oldestRecordMillis: Long?,
    ): Long? {
        val current = selectedDay ?: homeStartOfDay(now.timeInMillis, now)
        val target = shiftDays(current, delta * DAYS_IN_WEEK, now)
        val today = homeStartOfDay(now.timeInMillis, now)
        return if (target > today && weekOffsetOf(target, now) == 0) {
            null
        } else {
            bounded(target, selectedDay, now, oldestRecordMillis)
        }
    }

    fun canGoPrevious(
        selectedDay: Long?,
        now: Calendar,
        oldestRecordMillis: Long?,
    ): Boolean {
        val shown = homeWeekStartOf(selectedDay ?: now.timeInMillis, now)
        return shown > oldestWeekStart(now, oldestRecordMillis)
    }

    fun canGoNext(
        selectedDay: Long?,
        now: Calendar,
    ): Boolean = weekOffsetOf(selectedDay, now) < 0

    /** R16: a new entry on [selectedDay] at the current time of day; today means now. */
    fun dateAtCurrentTime(
        selectedDay: Long?,
        now: Calendar,
    ): Long {
        if (selectedDay == null || selectedDay == homeStartOfDay(now.timeInMillis, now)) return now.timeInMillis
        return (now.clone() as Calendar)
            .apply {
                val day = (now.clone() as Calendar).apply { timeInMillis = selectedDay }
                set(day.get(Calendar.YEAR), day.get(Calendar.MONTH), day.get(Calendar.DAY_OF_MONTH))
            }.timeInMillis
    }

    /** R17: the local calendar date (year, month 1–12, day) of [epochMillis], for Journal's day filter. */
    fun calendarDate(
        epochMillis: Long,
        now: Calendar,
    ): Triple<Int, Int, Int> {
        val day = (now.clone() as Calendar).apply { timeInMillis = epochMillis }
        return Triple(day.get(Calendar.YEAR), day.get(Calendar.MONTH) + 1, day.get(Calendar.DAY_OF_MONTH))
    }

    private fun bounded(
        target: Long,
        unchanged: Long?,
        now: Calendar,
        oldestRecordMillis: Long?,
    ): Long? {
        val today = homeStartOfDay(now.timeInMillis, now)
        return when {
            target > today -> unchanged
            target < oldestWeekStart(now, oldestRecordMillis) -> unchanged
            target == today -> null
            else -> target
        }
    }
}

// Calendar helpers shared by the rules above; every one copies [now] for its zone and week start.
internal fun homeStartOfDay(
    epochMillis: Long,
    now: Calendar,
): Long =
    (now.clone() as Calendar)
        .apply {
            timeInMillis = epochMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

internal fun homeWeekStartOf(
    epochMillis: Long,
    now: Calendar,
): Long {
    val day = (now.clone() as Calendar).apply { timeInMillis = homeStartOfDay(epochMillis, now) }
    val offset = (day.get(Calendar.DAY_OF_WEEK) - day.firstDayOfWeek + DAYS_IN_WEEK) % DAYS_IN_WEEK
    return shiftDays(day.timeInMillis, -offset, now)
}

private fun oldestWeekStart(
    now: Calendar,
    oldestRecordMillis: Long?,
): Long = homeWeekStartOf(minOf(oldestRecordMillis ?: now.timeInMillis, now.timeInMillis), now)

private fun shiftDays(
    dayMillis: Long,
    days: Int,
    now: Calendar,
): Long =
    (now.clone() as Calendar)
        .apply {
            timeInMillis = dayMillis
            add(Calendar.DAY_OF_YEAR, days)
        }.timeInMillis

// Rounded, so a daylight-saving day of 23 or 25 hours still counts as one day.
private fun daysBetween(
    fromDay: Long,
    toDay: Long,
): Int = Math.round((toDay - fromDay).toDouble() / DAY_MILLIS).toInt()

/** The shown week's seven days with their today / future flags and records, newest first. */
internal fun homeWeekDays(
    weekStart: Calendar,
    todayKey: String,
    byDay: Map<String, List<FinanceRecord>>,
): List<Triple<Calendar, Pair<Boolean, Boolean>, List<FinanceRecord>>> {
    var reachedToday = false
    return (0 until DAYS_IN_WEEK).map { index ->
        val day = (weekStart.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, index) }
        val key = PlatformDateFormatter.dayKey(day.timeInMillis)
        val isToday = key == todayKey
        val isFuture = reachedToday && !isToday
        if (isToday) reachedToday = true
        Triple(day, isToday to isFuture, byDay[key].orEmpty().sortedByDescending { it.recordedAtEpochMillis })
    }
}

private const val DAYS_IN_WEEK = 7
private const val DAY_MILLIS = 24.0 * 60 * 60 * 1000
