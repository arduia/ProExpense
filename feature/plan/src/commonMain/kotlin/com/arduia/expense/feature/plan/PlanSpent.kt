package com.arduia.expense.feature.plan

import com.arduia.expense.domain.FinanceRecord

/** One expense linked to a plan, with the home-currency amount when a manual rate was entered. */
data class SpentLine(
    val amountCents: Long,
    val currency: String,
    val homeAmountCents: Long? = null,
    val homeCurrency: String? = null,
)

data class SpentTotal(
    val cents: Long,
    val withoutRate: Int,
)

/**
 * PC2 — converts each line into the plan currency. Same currency counts as entered; a plan in the
 * home currency uses the home amount; any other pair has no rate and is left out and counted.
 */
fun sumSpent(
    planCurrency: String,
    lines: List<SpentLine>,
): SpentTotal {
    var total = 0L
    var missing = 0
    lines.forEach { l ->
        when {
            l.currency == planCurrency -> total += l.amountCents
            l.homeAmountCents != null && l.homeCurrency == planCurrency -> total += l.homeAmountCents
            else -> missing++
        }
    }
    return SpentTotal(total, missing)
}

fun FinanceRecord.toSpentLine(): SpentLine =
    SpentLine(
        money.amount.valueInCents,
        money.currency.code,
        homeCurrencyMoney.amount.valueInCents,
        homeCurrencyMoney.currency.code,
    )
