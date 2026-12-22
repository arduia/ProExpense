package com.arduia.expense.ui.design

import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/** A start day and an end day, both included. */
data class DateSpan(
    val start: LocalDate,
    val end: LocalDate,
) {
    init {
        require(start <= end) { "A date span cannot end before it starts" }
    }

    val days: Int get() = start.daysUntil(end) + 1

    val isOneDay: Boolean get() = start == end
}

enum class DateRangeField { Start, End }

/**
 * What the range picker holds while it is open (REQ-UI-4 R2–R4). [active] is the field the next
 * tapped day changes. A null [end] means "same day", so a selection is always complete.
 */
data class DateRangeSelection(
    val start: LocalDate,
    val end: LocalDate?,
    val active: DateRangeField,
) {
    val span: DateSpan get() = DateSpan(start, end ?: start)

    fun highlight(field: DateRangeField): DateRangeSelection = copy(active = field)

    fun tap(day: LocalDate): DateRangeSelection =
        if (active == DateRangeField.Start || day < start) {
            val keptEnd = end?.takeIf { active == DateRangeField.Start && it > day }
            DateRangeSelection(start = day, end = keptEnd, active = DateRangeField.End)
        } else {
            copy(end = day.takeIf { it > start })
        }

    companion object {
        fun of(span: DateSpan): DateRangeSelection =
            DateRangeSelection(
                start = span.start,
                end = span.end.takeIf { !span.isOneDay },
                active = DateRangeField.Start,
            )

        /** REQ-UI-4 R2: with no dates yet, today is already the start. */
        fun opening(
            initial: DateSpan?,
            today: LocalDate,
        ): DateRangeSelection = of(initial ?: DateSpan(today, today))
    }
}
