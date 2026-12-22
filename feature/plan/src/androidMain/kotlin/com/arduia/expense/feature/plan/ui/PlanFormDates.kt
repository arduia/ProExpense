package com.arduia.expense.feature.plan.ui

import com.arduia.expense.feature.plan.ui.preview.EventCreateFormState
import com.arduia.expense.ui.design.DateSpan
import com.arduia.expense.ui.design.PlatformDateFormatter
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime

// The form keeps each date as that day's midnight on this phone, which is also how it is saved and
// labelled. The picker works in calendar days, so the day it returns is the day saved (REQ-UI-4 R13).
private fun Long.toLocalDay(): LocalDate {
    val instant = Instant.fromEpochMilliseconds(this)
    return instant.toLocalDateTime(TimeZone.currentSystemDefault()).date
}

private fun LocalDate.toLocalMillis(): Long = atStartOfDayIn(TimeZone.currentSystemDefault()).toEpochMilliseconds()

internal fun EventCreateFormState.dateSpan(): DateSpan? {
    if (!hasDates) return null
    val start = startEpochMillis.toLocalDay()
    return DateSpan(start, maxOf(start, endEpochMillis.toLocalDay()))
}

internal fun EventCreateFormState.withDates(span: DateSpan): EventCreateFormState {
    val start = span.start.toLocalMillis()
    val end = span.end.toLocalMillis()
    return copy(
        startEpochMillis = start,
        startLabel = PlatformDateFormatter.shortDateLabel(start),
        endEpochMillis = end,
        endLabel = PlatformDateFormatter.shortDateLabel(end),
        hasDates = true,
    )
}
