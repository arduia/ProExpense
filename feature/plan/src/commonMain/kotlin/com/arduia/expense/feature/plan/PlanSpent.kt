package com.arduia.expense.feature.plan

import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.PlanRate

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

/** PC2 — every counted line in the plan currency, rounded line by line so the parts add up to the total. */
fun sumSpent(
    planCurrency: String,
    lines: List<SpentLine>,
    rates: Map<String, Long> = emptyMap(),
): SpentTotal {
    val converter = PlanConverter(planCurrency, rates)
    val converted = lines.map { converter.toPlanCents(it) }
    return SpentTotal(converted.sumOf { it ?: 0L }, converted.count { it == null })
}

fun FinanceRecord.toSpentLine(): SpentLine =
    SpentLine(
        money.amount.valueInCents,
        money.currency.code,
        homeCurrencyMoney.amount.valueInCents,
        homeCurrencyMoney.currency.code,
    )

fun List<PlanRate>.byCurrency(): Map<String, Long> = associate { it.currency.code to it.rateMicros }
