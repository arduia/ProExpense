package com.arduia.expense.feature.logging

import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.IncludedTax
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.TaxPercent
import com.arduia.expense.shared.CurrencyCatalog

/** What an entry shows about its tax, on the amount step and on Details alike (REQ-LOG-2 R7, R8, R10, R11). */
sealed interface EntryTax {
    /** Nothing about tax is drawn. */
    data object None : EntryTax

    /** A percent whose tax is still 0: no amount yet, or one too small. */
    data class Waiting(
        val percent: TaxPercent,
        val entered: Boolean,
    ) : EntryTax

    /** [tax] is included when the user takes the offer. */
    data class Offered(
        val tax: IncludedTax,
    ) : EntryTax

    data class Included(
        val tax: IncludedTax,
    ) : EntryTax

    /** An exact tax above the amount paid. */
    data class OverAmount(
        val tax: IncludedTax,
    ) : EntryTax
}

/**
 * [entered] is the tax the user has on this entry, [removed] the one the last tap took off, and [usualPercent]
 * the percent offered for the picked category, null when tax is not offered or the setting is not read yet.
 */
fun entryTaxOf(
    paid: Money,
    type: RecordType,
    entered: IncludedTax?,
    removed: IncludedTax?,
    usualPercent: TaxPercent?,
): EntryTax {
    val offer = removed ?: usualPercent?.let { IncludedTax(Amount.ZERO, it) }
    val tax = entered ?: offer
    if (type == RecordType.INCOME || tax == null) return EntryTax.None
    val fitted = tax.fitTo(paid)
    val percent = tax.percent
    return when {
        fitted == null && percent != null -> EntryTax.Waiting(percent, entered = entered != null)
        entered == null -> EntryTax.Offered(fitted ?: tax)
        fitted == null -> EntryTax.OverAmount(tax)
        else -> EntryTax.Included(fitted)
    }
}

/** The tax after the entry's currency changed: an exact figure stays, cut to the units the currency has. */
fun IncludedTax.inCurrency(currencyCode: String): IncludedTax? {
    if (percent != null || CurrencyCatalog.fractionDigitsFor(currencyCode) > 0) return this
    val whole = amount.valueInCents / CENTS_PER_UNIT * CENTS_PER_UNIT
    return IncludedTax(Amount(whole)).takeIf { whole > 0 }
}

internal fun IncludedTax?.isAbove(
    paid: Money,
    type: RecordType,
): Boolean = this != null && type == RecordType.EXPENSE && percent == null && !isWithin(paid.amount)

private const val CENTS_PER_UNIT = 100L
