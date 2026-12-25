package com.arduia.expense.ui.home

import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.DebtDirection
import com.arduia.expense.domain.LedgerPersonLine
import com.arduia.expense.domain.LedgerSummary
import com.arduia.expense.domain.LedgerTotal
import kotlinx.datetime.daysUntil
import java.util.Calendar

/** Whole calendar days, never negative. */
internal fun daysBetween(
    fromMillis: Long,
    toMillis: Long,
): Int = localDate(fromMillis).daysUntil(localDate(toMillis)).coerceAtLeast(0)

private fun localDate(millis: Long) = Calendar.getInstance().apply { timeInMillis = millis }.toLocalDate()

/** Wed, May 25 2022, 10:00 in the phone's own time zone: the day the mockups show. */
private val previewNow =
    Calendar.getInstance().apply { set(2022, Calendar.MAY, 25, 10, 0, 0) }

private fun daysAgo(days: Int): Long {
    val day = previewNow.clone() as Calendar
    day.add(Calendar.DAY_OF_YEAR, -days)
    return day.timeInMillis
}

private fun line(
    name: String,
    cents: Long,
    days: Int,
    currency: String = "USD",
    way: DebtDirection = DebtDirection.OWED_TO_ME,
) = LedgerPersonLine(name.lowercase(), name, way, CurrencyCode(currency), cents, daysAgo(days), oldestTitle = "")

private fun total(
    cents: Long,
    currency: String = "USD",
) = LedgerTotal(CurrencyCode(currency), cents)

private fun sheet(summary: LedgerSummary) = MoneySheetState(summary, previewNow.timeInMillis)

val previewDebtSheet =
    sheet(
        LedgerSummary(listOf(total(4_500)), emptyList(), listOf(line("Dewi", 3_000, 32), line("Budi", 1_500, 6)), 2),
    )
val previewDebtSheetBothWays =
    sheet(
        LedgerSummary(
            owedToYou = listOf(total(12_000, "EUR"), total(4_000)),
            youOwe = listOf(total(3_500, "EUR")),
            lines =
                listOf(
                    line("Lucia", 8_000, 41, "EUR"),
                    line("Marc", 4_000, 12, "EUR"),
                    line("Tom", 3_500, 9, "EUR", DebtDirection.I_OWE),
                    line("Ines", 4_000, 3),
                ),
            openEntries = 4,
        ),
    )
private val nothingOpen = LedgerSummary(emptyList(), emptyList(), emptyList(), 0)
val previewDebtSheetEmpty = sheet(nothingOpen)
