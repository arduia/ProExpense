package com.arduia.expense.domain

import com.arduia.expense.shared.CurrencyCatalog
import kotlin.jvm.JvmInline

/** A tax percent in hundredths of a percent (8.25% = 825), above 0 and at most 100% (REQ-LOG-2 R5). */
@JvmInline
value class TaxPercent(
    val basisPoints: Int,
) {
    init {
        require(basisPoints in 1..MAX_BASIS_POINTS) { "Tax percent must be above 0 and at most 100" }
    }

    /** "8", "8.5" or "8.25": no trailing zeros, always a dot. */
    override fun toString(): String {
        val fraction = basisPoints % HUNDREDTHS
        val whole = (basisPoints / HUNDREDTHS).toString()
        return if (fraction == 0) whole else "$whole." + fraction.toString().padStart(2, '0').trimEnd('0')
    }

    companion object {
        const val MAX_BASIS_POINTS = 10_000
        private const val HUNDREDTHS = 100
        private const val MAX_WHOLE_DIGITS = 3
        private const val MAX_FRACTION_DIGITS = 2

        /** Null for anything that is not a number above 0 and at most 100 with up to two decimals. */
        fun parseOrNull(raw: String): TaxPercent? {
            val parts = raw.trim().split('.')
            val whole = parts.first()
            val fraction = parts.getOrElse(1) { "" }
            val digitsOnly = parts.size <= 2 && (whole + fraction).all { it in '0'..'9' }
            val fits = whole.length in 1..MAX_WHOLE_DIGITS && fraction.length <= MAX_FRACTION_DIGITS
            if (!digitsOnly || !fits) return null
            return ofOrNull(whole.toLong() * HUNDREDTHS + fraction.padEnd(MAX_FRACTION_DIGITS, '0').toLong())
        }

        fun ofOrNull(basisPoints: Long?): TaxPercent? {
            val valid = basisPoints?.takeIf { it in 1..MAX_BASIS_POINTS } ?: return null
            return TaxPercent(valid.toInt())
        }
    }
}

/**
 * The tax inside an amount paid, in the currency paid. [percent] is null when the tax was entered as an
 * exact amount.
 */
data class IncludedTax(
    val amount: Amount,
    val percent: TaxPercent? = null,
) {
    /** This tax for another amount: a percent is calculated again, an exact tax stays while it still fits. */
    fun fitTo(money: Money): IncludedTax? =
        if (percent != null) TaxCalculator.included(money, percent) else takeIf { it.isWithin(money.amount) }

    fun isWithin(paid: Amount): Boolean = amount > Amount.ZERO && amount <= paid
}

object TaxCalculator {
    private const val WHOLE_PERCENT = 10_000L
    private const val CENTS_PER_UNIT = 100L

    /**
     * The part of [paid] that is tax, rounded half up to the currency's smallest unit; null when it rounds
     * to 0. Whole numbers only, so nothing drifts (REQ-LOG-2 R5, R6).
     */
    fun included(
        paid: Money,
        percent: TaxPercent,
    ): IncludedTax? {
        val unit = if (CurrencyCatalog.fractionDigitsFor(paid.currency.code) == 0) CENTS_PER_UNIT else 1L
        val numerator = paid.amount.valueInCents * percent.basisPoints
        val denominator = (WHOLE_PERCENT + percent.basisPoints) * unit
        val cents = (2 * numerator + denominator) / (2 * denominator) * unit
        return IncludedTax(Amount(cents), percent).takeIf { it.isWithin(paid.amount) }
    }
}

/** The record with a tax it can carry: income has none, and a tax above the amount is not one. */
fun FinanceRecord.withUsableTax(): FinanceRecord {
    val usable = type == RecordType.EXPENSE && tax?.isWithin(money.amount) == true
    return if (tax == null || usable) this else copy(tax = null)
}

/** For a record written anew from another source, which knows nothing about a tax entered here (R10, R14). */
fun FinanceRecord.keepingTaxOf(previous: FinanceRecord?): FinanceRecord {
    val kept = previous?.tax?.takeIf { it.percent != null || previous.money.currency == money.currency }
    return copy(tax = kept?.fitTo(money)).withUsableTax()
}
