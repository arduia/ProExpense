package com.arduia.expense.ui.home

import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Debt
import com.arduia.expense.domain.DebtDirection
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.RecordKind
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.kind
import com.arduia.expense.domain.linkedRowId
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.PlatformDateFormatter
import com.arduia.expense.ui.design.ProRowKind
import com.arduia.expense.ui.design.currencySymbol
import com.arduia.expense.ui.design.resolveCategoryLabel
import com.arduia.expense.ui.preview.HomeTransactionItem
import java.util.Calendar

/** R19: today's entries, newest first. Loans kept out of the totals are listed too. */
internal fun todayOf(
    personal: List<FinanceRecord>,
    debts: List<Debt>,
    homeCurrency: CurrencyCode,
    view: HomeView,
): HomeToday {
    val todayKey = PlatformDateFormatter.dayKey(view.now.timeInMillis)
    val records = personal.onDayOf(view.now)
    val loans =
        debts.filter {
            !it.recordAsTransaction && PlatformDateFormatter.dayKey(it.recordedAtEpochMillis) == todayKey
        }
    val rows =
        records.map { it.recordedAtEpochMillis to it.toTodayItem(view.categoryNames) } +
            loans.map { it.recordedAtEpochMillis to it.toTodayItem() }
    return HomeToday(
        totalLabel =
            AmountInput.formatMoney(
                records.filter { it.type == RecordType.EXPENSE }.homeCents(),
                currencySymbol(homeCurrency.code),
            ),
        rows = rows.sortedByDescending { it.first }.map { it.second },
    )
}

/** A loan or split carries no name here: its row only says what it is (R19). */
private fun FinanceRecord.toTodayItem(categoryNames: Map<String, String>): HomeTransactionItem {
    val time = PlatformDateFormatter.timeLabel(recordedAtEpochMillis)
    val rowKind =
        when (kind()) {
            RecordKind.EXPENSE -> ProRowKind.EXPENSE
            RecordKind.INCOME -> ProRowKind.INCOME
            RecordKind.SPLIT -> ProRowKind.SPLIT
            RecordKind.DEBT_LENT -> ProRowKind.DEBT_LENT
            RecordKind.DEBT_OWED -> ProRowKind.DEBT_OWED
        }
    val plain = rowKind == ProRowKind.EXPENSE || rowKind == ProRowKind.INCOME
    val category = resolveCategoryLabel(categoryId.value, categoryNames)
    val ownNote = note?.trim().orEmpty()
    val original = money.takeIf { it.currency != homeCurrencyMoney.currency }?.label()
    val detail = original ?: category.takeIf { ownNote.isNotEmpty() }
    return HomeTransactionItem(
        id = id.value,
        categoryId = categoryId.value,
        note = if (plain) ownNote.ifEmpty { category } else "",
        meta = if (plain) listOfNotNull(detail, time).joinToString(" · ") else time,
        amount = homeCurrencyMoney.label(),
        isIncome = type == RecordType.INCOME,
        rowKind = rowKind,
        linkedId = linkedRowId(),
        isPlanLinked = link is RecordLink.ToPlan,
    )
}

private fun Debt.toTodayItem(): HomeTransactionItem =
    HomeTransactionItem(
        id = id.value,
        categoryId = "",
        note = "",
        meta = PlatformDateFormatter.timeLabel(recordedAtEpochMillis),
        amount = money.label(),
        rowKind = if (direction == DebtDirection.OWED_TO_ME) ProRowKind.DEBT_LENT else ProRowKind.DEBT_OWED,
        linkedId = id.value,
    )

private fun Money.label(): String = AmountInput.formatMoney(amount.valueInCents, currencySymbol(currency.code))

internal fun List<FinanceRecord>.homeCents(): Long = sumOf { it.homeCurrencyMoney.amount.valueInCents }

internal fun List<FinanceRecord>.onDayOf(now: Calendar): List<FinanceRecord> {
    val key = PlatformDateFormatter.dayKey(now.timeInMillis)
    return filter { PlatformDateFormatter.dayKey(it.recordedAtEpochMillis) == key }
}
