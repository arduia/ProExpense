package com.arduia.expense.storage.sync

import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** UTC calendar month ("yyyy-MM") of [epochMillis], stored on a deletion record. */
fun yearMonthOf(epochMillis: Long): String {
    val date = Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(TimeZone.UTC).date
    val year = date.year.toString().padStart(YEAR_DIGITS, '0')
    val month = date.monthNumber.toString().padStart(MONTH_DIGITS, '0')
    return "$year-$month"
}

private const val YEAR_DIGITS = 4
private const val MONTH_DIGITS = 2
