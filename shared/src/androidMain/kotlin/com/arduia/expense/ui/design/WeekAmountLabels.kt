package com.arduia.expense.ui.design

private const val CENTS_PER_UNIT = 100L
private const val HALF_UNIT = 50L
private const val TENTHS = 10L
private const val LEGEND_MAX_LENGTH = 10
private const val THOUSAND = 1_000L
private const val MILLION = THOUSAND * THOUSAND
private const val BILLION = MILLION * THOUSAND
private val SHORT_SCALES = listOf(THOUSAND to "K", MILLION to "M", BILLION to "B")

/**
 * REQ-HOME-5 R3: a bar's amount, longest first — whole units to the nearest ("$36", "<$1" under one),
 * then a short form ("$13.7K") rounded down so it never overstates. Empty for no spend.
 */
fun weekBarLabels(
    cents: Long,
    symbol: String,
): List<String> =
    when {
        cents <= 0L -> emptyList()
        cents < CENTS_PER_UNIT -> listOf("<${symbol}1")
        else ->
            listOfNotNull(
                AmountInput.formatMoney((cents + HALF_UNIT) / CENTS_PER_UNIT * CENTS_PER_UNIT, symbol),
                shortAmount(cents, symbol),
            )
    }

/** REQ-HOME-5 R6: a category's amount in full, or short when it would not fit its cell. */
fun weekCellAmount(
    cents: Long,
    symbol: String,
): String {
    val full = AmountInput.formatMoney(cents, symbol)
    return if (full.length <= LEGEND_MAX_LENGTH) full else shortAmount(cents, symbol) ?: full
}

private fun shortAmount(
    cents: Long,
    symbol: String,
): String? {
    val whole = cents / CENTS_PER_UNIT
    val scale = SHORT_SCALES.lastOrNull { whole >= it.first }
    return scale?.let { (unit, suffix) ->
        val tenths = whole * TENTHS / unit
        val value = if (tenths % TENTHS == 0L) "${tenths / TENTHS}" else "${tenths / TENTHS}.${tenths % TENTHS}"
        symbol + value + suffix
    }
}
