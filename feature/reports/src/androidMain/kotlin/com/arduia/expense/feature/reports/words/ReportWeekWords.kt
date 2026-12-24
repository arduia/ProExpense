package com.arduia.expense.feature.reports.words

import com.arduia.expense.feature.reports.Report
import com.arduia.expense.ui.design.ProWeekBar
import com.arduia.expense.ui.design.currencySymbol
import com.arduia.expense.ui.design.weekBarLabels

internal fun ReportWords.weekBars(
    report: Report,
    firstDayOfWeek: Int,
): List<ProWeekBar> {
    val letters = dates.weekdays(firstDayOfWeek)
    val spent = report.spending.perTile
    val most = spent.values.maxOrNull() ?: 0
    return report.period.days().mapIndexed { index, day ->
        val cents = spent[day] ?: 0
        ProWeekBar(
            letter = letters[index],
            amountLabels = weekBarLabels(cents, currencySymbol(homeCurrency)),
            fraction = if (most > 0) cents.toFloat() / most else 0f,
            isFuture = day > report.today,
            description = "${dates.day(day)}, ${money(cents)}",
        )
    }
}
