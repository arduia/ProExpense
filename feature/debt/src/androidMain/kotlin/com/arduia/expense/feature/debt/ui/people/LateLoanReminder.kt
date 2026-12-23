package com.arduia.expense.feature.debt.ui.people

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.domain.LateLoan
import com.arduia.expense.domain.LoanNudge
import com.arduia.expense.domain.PersonLedger
import com.arduia.expense.feature.debt.R
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.ProAlertBanner
import com.arduia.expense.ui.design.ProAlertTone
import com.arduia.expense.ui.design.currencySymbol
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

/** The oldest loan that should have been paid back by now, above the Friends totals (REQ-HOME-4 R26). */
@Immutable
data class LateLoanUi(
    val personKey: String,
    val currencyCode: String,
    val message: String,
)

@Composable
internal fun LateLoanReminder(
    loan: LateLoanUi,
    onRemind: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ProAlertBanner(
        message = loan.message,
        tone = ProAlertTone.Warning,
        modifier = modifier.testTag("friends_late_loan"),
        actionLabel = stringResource(R.string.friends_late_remind),
        onAction = onRemind,
    )
}

/** Null when no loan is late. Other late loans are only counted, in a second line. */
internal fun lateLoanUi(
    resources: Resources,
    ledger: PersonLedger,
    nowMillis: Long,
    zone: TimeZone = TimeZone.currentSystemDefault(),
): LateLoanUi? {
    val today = localDay(nowMillis, zone)
    val dayEnd = today.plus(1, DateTimeUnit.DAY).atStartOfDayIn(zone).toEpochMilliseconds()
    return LoanNudge.of(ledger, nowMillis, dayEnd)?.let { late ->
        val more =
            late.others.takeIf { it > 0 }?.let {
                resources.getQuantityString(R.plurals.friends_late_more, it, it)
            }
        LateLoanUi(
            personKey = late.first.personKey,
            currencyCode = late.first.currency.code,
            message = listOfNotNull(late.first.message(resources, today, zone), more).joinToString("\n"),
        )
    }
}

private fun LateLoan.message(
    resources: Resources,
    today: LocalDate,
    zone: TimeZone,
): String {
    val money = AmountInput.formatMoney(amount.amount.valueInCents, currencySymbol(currency.code))
    val dueAt = dueAtEpochMillis
    return when {
        dueAt == null -> {
            val days = localDay(atEpochMillis, zone).daysUntil(today)
            resources.getQuantityString(R.plurals.friends_late_days, days, personName, money, days)
        }
        localDay(dueAt, zone) == today -> resources.getString(R.string.friends_late_due_today, personName, money)
        else -> resources.getString(R.string.friends_late_overdue, personName, money)
    }
}

private fun localDay(
    millis: Long,
    zone: TimeZone,
): LocalDate = Instant.fromEpochMilliseconds(millis).toLocalDateTime(zone).date

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun LateLoanReminderPreview() {
    ProExpenseTheme { LateLoanReminder(previewLateLoan, onRemind = {}) }
}
