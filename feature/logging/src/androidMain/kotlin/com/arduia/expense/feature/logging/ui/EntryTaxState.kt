package com.arduia.expense.feature.logging.ui

import com.arduia.expense.data.TaxSettings
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.IncludedTax
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.TaxPercent
import com.arduia.expense.feature.logging.EntryTax
import com.arduia.expense.feature.logging.entryTaxOf
import com.arduia.expense.feature.logging.inCurrency
import com.arduia.expense.feature.logging.ui.preview.ExpenseEntryState
import com.arduia.expense.shared.CurrencyCatalog
import com.arduia.expense.ui.design.AmountInput

internal fun ExpenseEntryState.paid(): Money {
    val amount = Amount.parseOrNull(rawAmount) ?: Amount.ZERO
    return Money(amount, CurrencyCode(currencyCode))
}

private fun ExpenseEntryState.offeredPercent(settings: TaxSettings?): TaxPercent? =
    settings?.takeIf { it.offersTax(selectedCategoryId) }?.usualPercent

fun ExpenseEntryState.entryTax(settings: TaxSettings?): EntryTax {
    val offered = offeredPercent(settings)
    return entryTaxOf(paid(), type, tax, removedTax, offered)
}

/** One tap includes the tax on offer, the next takes it off, and a third brings the same one back. */
internal fun ExpenseEntryState.withTaxToggled(settings: TaxSettings?): ExpenseEntryState {
    val current = tax
    if (current != null) return copy(tax = null, removedTax = current)
    val offered = removedTax ?: offeredPercent(settings)?.let { IncludedTax(Amount.ZERO, it) }
    return copy(tax = offered, removedTax = null)
}

/** A tax that was tapped off is only kept in reach while the picked category offers one (REQ-LOG-2 R7). */
internal fun ExpenseEntryState.withoutUnofferedTax(settings: TaxSettings?): ExpenseEntryState =
    if (offeredPercent(settings) == null) copy(removedTax = null) else this

internal fun ExpenseEntryState.withCurrency(code: String): ExpenseEntryState =
    copy(
        currencyCode = code,
        rawAmount = AmountInput.clampFraction(rawAmount, CurrencyCatalog.fractionDigitsFor(code)),
        exchangeRateRaw = if (code == homeCurrencyCode) "1" else "",
        tax = tax?.inCurrency(code),
        removedTax = removedTax?.inCurrency(code),
    )
