package com.arduia.expense.feature.reports.words

import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.RecordType
import com.arduia.expense.feature.reports.CurrencyTotal
import com.arduia.expense.feature.reports.DayedRecord
import com.arduia.expense.feature.reports.DueBill
import com.arduia.expense.feature.reports.PersonMark
import com.arduia.expense.feature.reports.PersonMarkKind
import com.arduia.expense.feature.reports.R
import com.arduia.expense.feature.reports.Report
import com.arduia.expense.feature.reports.ReportFigure
import com.arduia.expense.feature.reports.ReportLine
import com.arduia.expense.feature.reports.amount
import com.arduia.expense.feature.reports.reportCategoryKey
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.ProRowKind
import com.arduia.expense.ui.design.currencySymbol
import kotlin.math.abs

/** One entry, bill or loan as the app's own entry row. */
data class ReportLineWords(
    val id: String,
    val title: String,
    val detail: String,
    val amount: String,
    val categoryId: String,
    val kind: ProRowKind,
    /** Null when there is nothing left to open, like a bill whose entry was deleted. */
    val target: ReportTarget?,
)

fun ReportWords.lineTitle(figure: ReportFigure): String =
    when (figure) {
        ReportFigure.Spending -> text(R.string.reports_all_spending)
        ReportFigure.Categories -> text(R.string.reports_categories_title)
        is ReportFigure.Category -> category(figure.key)
        ReportFigure.MoneyIn -> text(R.string.reports_money_in)
        ReportFigure.Bills -> text(R.string.reports_repeating_bills)
        ReportFigure.Foreign -> text(R.string.reports_other_currencies)
    }

/** [withOriginal] adds the amount as it was paid, on the list of other currencies. */
fun ReportWords.line(
    line: ReportLine,
    report: Report,
    withOriginal: Boolean = false,
): ReportLineWords {
    val total = line.amount(homeCurrency)
    val amount = cents(total)
    return when (line) {
        is ReportLine.Entry -> entryLine(line.entry, report, amount, withOriginal)
        is ReportLine.Bill -> billLine(line.bill, amount)
        is ReportLine.Person -> personLine(line.mark, amount)
    }
}

/** Entry rows always show cents, like the Journal: "$96.00". */
fun ReportWords.cents(total: CurrencyTotal): String = cents(total.cents, currencySymbol(total.currency))

internal fun ReportWords.cents(
    cents: Long,
    symbol: String = "",
): String = AmountInput.formatMoney(cents, symbol).let { if (cents % CENTS == 0L) "$it.00" else it }

/** On paper amounts always show cents: "$1,247.00", "−$312.00". */
internal fun ReportWords.amount(
    cents: Long,
    currency: String,
): String = (if (cents < 0) MINUS else "") + cents(abs(cents), currencySymbol(currency))

private fun ReportWords.entryLine(
    entry: DayedRecord,
    report: Report,
    amount: String,
    withOriginal: Boolean,
): ReportLineWords {
    val record = entry.record
    val category = category(record.reportCategoryKey())
    val plan = (record.link as? RecordLink.ToPlan)?.let { link -> report.plans.plans.firstOrNull { it.planId == link.planId.value } }
    val original =
        with(record.money) { original(CurrencyTotal(currency.code, this.amount.valueInCents)) }.takeIf { withOriginal }
    return ReportLineWords(
        id = record.id.value,
        title = record.note?.takeIf(String::isNotBlank) ?: category,
        detail = listOfNotNull(category, plan?.name, original).joinToString(" · "),
        amount = amount,
        categoryId = record.categoryId.value,
        kind = if (record.type == RecordType.INCOME) ProRowKind.INCOME else ProRowKind.EXPENSE,
        target = ReportTarget.Entry(record.id.value),
    )
}

private fun ReportWords.billLine(
    bill: DueBill,
    amount: String,
): ReportLineWords {
    val category = category(bill.rule.categoryId.value)
    return ReportLineWords(
        id = "${bill.rule.id.value}@${bill.day}",
        title = bill.rule.note?.takeIf(String::isNotBlank) ?: category,
        detail = "${text(R.string.reports_repeating_bill)} · $category",
        amount = amount,
        categoryId = bill.rule.categoryId.value,
        kind = ProRowKind.EXPENSE,
        target = bill.rule.sourceRecordId?.let { ReportTarget.Entry(it.value) },
    )
}

private fun ReportWords.personLine(
    mark: PersonMark,
    amount: String,
): ReportLineWords {
    val (kind, name) =
        when (mark.kind) {
            PersonMarkKind.Lent -> ProRowKind.LOAN_LENT to R.string.reports_you_lent
            PersonMarkKind.Borrowed -> ProRowKind.LOAN_OWED to R.string.reports_you_borrowed
            PersonMarkKind.Shared -> ProRowKind.SPLIT to R.string.reports_shared_bill
        }
    return ReportLineWords(
        id = mark.id,
        title = mark.title.ifBlank { text(name) },
        detail = text(name),
        amount = amount,
        categoryId = "",
        kind = kind,
        target = mark.personKey?.let { ReportTarget.Person(it) } ?: ReportTarget.SharedBills,
    )
}
