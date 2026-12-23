package com.arduia.expense.domain

import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToLong

/** The rate an entry was recorded with, read back from its two stored amounts (REQ-HIS-3 R4, R17). */
class ExchangeRate private constructor(
    private val originalCents: Long,
    private val homeCents: Long,
) {
    private val value = homeCents.toDouble() / originalCents

    /** For reading: four significant digits, such as "1.08" or "0.000061". */
    fun toDisplayString(): String = value.toPlainString(DISPLAY_DIGITS)

    /** For the entry form: the shortest rate that gives the stored home amount again. */
    fun toInputString(): String =
        (DISPLAY_DIGITS..MAX_DIGITS)
            .asSequence()
            .map { value.toPlainString(it) }
            .firstOrNull { (originalCents * it.toDouble()).roundToLong() == homeCents }
            ?: value.toPlainString(MAX_DIGITS)

    companion object {
        private const val DISPLAY_DIGITS = 4
        private const val MAX_DIGITS = 15

        /** Null when there is no rate to speak of: one currency, or nothing on either side. */
        fun between(
            original: Money,
            home: Money,
        ): ExchangeRate? {
            val hasRate =
                original.currency != home.currency &&
                    original.amount.valueInCents > 0L &&
                    home.amount.valueInCents > 0L
            return if (hasRate) ExchangeRate(original.amount.valueInCents, home.amount.valueInCents) else null
        }
    }
}

private const val DECIMAL_BASE = 10.0

/** Plain decimal text with [digits] significant digits and no trailing zeros; never an exponent. */
private fun Double.toPlainString(digits: Int): String {
    val decimals = digits - 1 - floor(log10(this)).toInt()
    if (decimals <= 0) {
        val unit = DECIMAL_BASE.pow(-decimals)
        return ((this / unit).roundToLong() * unit.roundToLong()).toString()
    }
    val scaled = (this * DECIMAL_BASE.pow(decimals)).roundToLong().toString().padStart(decimals + 1, '0')
    val fraction = scaled.takeLast(decimals).trimEnd('0')
    val whole = scaled.dropLast(decimals)
    return if (fraction.isEmpty()) whole else "$whole.$fraction"
}
