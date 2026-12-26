package com.arduia.expense.feature.loan.ui.people

import android.content.res.Resources
import com.arduia.expense.domain.LateMark
import com.arduia.expense.domain.LoanNudge
import com.arduia.expense.domain.PersonBalance
import com.arduia.expense.feature.loan.R
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

/** The words beside a friend's name while a loan waits to be paid back (REQ-HOME-4 R26); null when none does. */
internal fun lateLoanBadge(
    resources: Resources,
    balance: PersonBalance,
    nowMillis: Long,
    zone: TimeZone = TimeZone.currentSystemDefault(),
): String? {
    val today = localDay(nowMillis, zone)
    val dayStart = today.atStartOfDayIn(zone).toEpochMilliseconds()
    val dayEnd = today.plus(1, DateTimeUnit.DAY).atStartOfDayIn(zone).toEpochMilliseconds()
    return when (val mark = LoanNudge.markFor(balance, nowMillis, dayStart, dayEnd)) {
        null -> null
        LateMark.Overdue -> resources.getString(R.string.friends_late_overdue)
        LateMark.DueToday -> resources.getString(R.string.friends_late_due_today)
        is LateMark.Waiting -> {
            val days = localDay(mark.sinceEpochMillis, zone).daysUntil(today)
            resources.getQuantityString(R.plurals.friends_late_open_days, days, days)
        }
    }
}

private fun localDay(
    millis: Long,
    zone: TimeZone,
): LocalDate = Instant.fromEpochMilliseconds(millis).toLocalDateTime(zone).date
