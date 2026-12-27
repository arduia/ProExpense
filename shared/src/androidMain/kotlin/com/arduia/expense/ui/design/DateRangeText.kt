package com.arduia.expense.ui.design

import android.content.res.Resources
import android.icu.text.DateFormatSymbols
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.arduia.expense.shared.R
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar
import java.util.Locale

private const val SUNDAY_ISO = 7
private const val DAYS_PER_WEEK = 7

/** `Calendar` counts Sunday 1 … Saturday 7; ISO counts Monday 1 … Sunday 7. */
internal fun isoDayOf(calendarDay: Int): Int = if (calendarDay == Calendar.SUNDAY) SUNDAY_ISO else calendarDay - 1

private fun calendarDayOf(isoDay: Int): Int = isoDay % DAYS_PER_WEEK + 1

/** The phone's own region, not the app language, which carries no region (REQ-UI-4 R7). */
fun regionFirstDayOfWeek(): Int {
    val phoneLocale = Resources.getSystem().configuration.locales[0]
    return isoDayOf(Calendar.getInstance(phoneLocale).firstDayOfWeek)
}

/** Writes calendar days in the app language, always Gregorian with Latin digits like the rest of the app. */
@Immutable
class DateRangeText(
    private val resources: Resources,
    private val locale: Locale,
    private val currentYear: Int,
) {
    private val utc = java.util.TimeZone.getTimeZone("UTC")
    private val narrowWeekdays: Array<String> =
        DateFormatSymbols(locale).getWeekdays(DateFormatSymbols.STANDALONE, DateFormatSymbols.NARROW)

    /** [day] written with a date pattern of the calling module's own resources. */
    fun format(
        day: LocalDate,
        @StringRes pattern: Int,
    ): String =
        SimpleDateFormat(resources.getString(pattern), locale)
            .apply {
                calendar = GregorianCalendar(utc, locale)
                numberFormat = NumberFormat.getIntegerInstance(Locale.US).apply { isGroupingUsed = false }
            }.format(Date(day.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()))

    fun weekdayLetter(isoDay: Int): String = narrowWeekdays[calendarDayOf(isoDay)]

    fun month(day: LocalDate): String = format(day, R.string.date_range_pattern_month)

    fun full(day: LocalDate): String = format(day, R.string.date_range_pattern_full)

    fun field(day: LocalDate): String =
        format(
            day,
            if (day.year == currentYear) {
                R.string.date_range_pattern_weekday
            } else {
                R.string.date_range_pattern_weekday_year
            },
        )

    private fun short(day: LocalDate): String =
        format(
            day,
            if (day.year == currentYear) {
                R.string.date_range_pattern_day
            } else {
                R.string.date_range_pattern_day_year
            },
        )

    /** A month by its dates; the one [today] is in needs no year, not even across New Year (REQ-MORE-4 R14, C9). */
    fun monthDates(
        span: DateSpan,
        today: LocalDate,
    ): String {
        val isNear = today in span.start..span.end || span.start.year == today.year && span.end.year == today.year
        val pattern = if (isNear) R.string.date_range_pattern_day else R.string.date_range_pattern_day_year
        return "${format(span.start, pattern)} – ${format(span.end, pattern)}"
    }

    fun use(span: DateSpan): String {
        val dates = if (span.isOneDay) short(span.start) else "${short(span.start)} – ${short(span.end)}"
        val days = resources.getQuantityString(R.plurals.date_range_days, span.days, span.days.toString())
        return resources.getString(R.string.date_range_use, dates, days)
    }
}

@Composable
fun rememberDateRangeText(currentYear: Int): DateRangeText {
    val resources = LocalContext.current.resources
    val locale = LocalConfiguration.current.locales[0]
    return remember(resources, locale, currentYear) { DateRangeText(resources, locale, currentYear) }
}
