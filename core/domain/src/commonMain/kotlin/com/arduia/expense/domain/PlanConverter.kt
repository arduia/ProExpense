package com.arduia.expense.domain

private const val MICROS = 1_000_000L
private const val RATE_DECIMALS = 6
private const val MAX_RATE = 1_000_000L

/**
 * REQ-PLN-5 R10 — the only way from an expense to plan money: its own amount in the plan currency,
 * its recorded home amount when that is the plan currency, else the plan's rate. Null means "No rate".
 */
class PlanConverter(
    private val planCurrency: String,
    private val rates: Map<String, Long> = emptyMap(),
) {
    fun toPlanCents(line: SpentLine): Long? {
        val home = line.homeAmountCents
        return when {
            line.currency == planCurrency -> line.amountCents
            home != null && line.homeCurrency == planCurrency -> home
            else ->
                rates[line.currency]?.let { applyRate(line.amountCents, it) }
                    ?: home?.let { amount -> rates[line.homeCurrency]?.let { applyRate(amount, it) } }
        }
    }
}

/** Rounded half up to a cent and capped at the largest amount the app holds. */
fun applyRate(
    cents: Long,
    rateMicros: Long,
): Long {
    val whole = rateMicros / MICROS
    if (whole > 0 && cents > Amount.MAX_VALUE_IN_CENTS / whole) return Amount.MAX_VALUE_IN_CENTS
    val converted = cents * whole + (cents * (rateMicros % MICROS) + MICROS / 2) / MICROS
    return converted.coerceAtMost(Amount.MAX_VALUE_IN_CENTS)
}

/** More than zero, at most six decimals; anything else is not a rate. */
fun parseRate(raw: String): Long? {
    val text = raw.trim().replace(",", "")
    val parts = text.split('.')
    val wellFormed =
        parts.size <= 2 &&
            text.any { it.isDigit() } &&
            parts.all { part -> part.all { it.isDigit() } } &&
            (parts.getOrNull(1)?.length ?: 0) <= RATE_DECIMALS
    if (!wellFormed) return null
    val whole = parts[0].ifEmpty { "0" }.toLongOrNull()?.takeIf { it <= MAX_RATE } ?: return null
    val fraction =
        parts
            .getOrNull(1)
            .orEmpty()
            .padEnd(RATE_DECIMALS, '0')
            .toLong()
    return (whole * MICROS + fraction).takeIf { it > 0 && it <= MAX_RATE * MICROS }
}

fun formatRate(rateMicros: Long): String {
    val fraction = (rateMicros % MICROS).toString().padStart(RATE_DECIMALS, '0').trimEnd('0')
    val whole = (rateMicros / MICROS).toString()
    return if (fraction.isEmpty()) whole else "$whole.$fraction"
}
