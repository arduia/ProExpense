package com.arduia.expense.feature.logging

import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.IncludedTax
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.TaxPercent

/** What is typed in the tax sheet of an expense; the two ways of entering a tax keep their own figure. */
data class TaxDraft(
    val isPercent: Boolean,
    val percentRaw: String = "",
    val amountRaw: String = "",
    val useAsUsual: Boolean = false,
) {
    val percent: TaxPercent? get() = TaxPercent.parseOrNull(percentRaw)

    val isPercentOver: Boolean get() = isPercent && (percentRaw.toDoubleOrNull() ?: 0.0) > WHOLE_PERCENT

    /** The tax to include in [paid]; null while the figure cannot be used. */
    fun taxOf(paid: Money): IncludedTax? =
        if (isPercent) {
            percent?.let { IncludedTax(Amount.ZERO, it).fitTo(paid) }
        } else {
            typedAmount()?.let { IncludedTax(it).fitTo(paid) }
        }

    fun isOver(paid: Money): Boolean = !isPercent && (typedAmount() ?: Amount.ZERO) > paid.amount

    /** The percent typed when it could replace [usual] on the next expenses (REQ-LOG-2 R9). */
    fun newUsualPercent(usual: TaxPercent?): TaxPercent? = percent?.takeIf { isPercent && usual != null && it != usual }

    private fun typedAmount(): Amount? = Amount.parseOrNull(amountRaw)

    companion object {
        private const val WHOLE_PERCENT = 100.0

        /** Starts from the tax on the entry, the one just taken off, or the usual percent. */
        fun startingFrom(
            entered: IncludedTax?,
            usual: TaxPercent?,
        ): TaxDraft {
            val percent = entered?.percent ?: usual.takeIf { entered == null }
            return TaxDraft(
                isPercent = entered == null || entered.percent != null,
                percentRaw = percent?.toString().orEmpty(),
                amountRaw = if (entered != null && entered.percent == null) entered.amount.toRawInput() else "",
            )
        }
    }
}

private const val CENTS = 100

private fun Amount.toRawInput(): String {
    val fraction = (valueInCents % CENTS).toInt()
    val whole = (valueInCents / CENTS).toString()
    return if (fraction == 0) whole else "$whole." + fraction.toString().padStart(2, '0')
}
