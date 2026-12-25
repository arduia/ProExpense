package com.arduia.expense.domain

data class LedgerPersonLine(
    val personKey: String,
    val personName: String,
    val direction: LoanDirection,
    val currency: CurrencyCode,
    val openCents: Long,
    val oldestAtEpochMillis: Long,
    /** Title of the oldest open item: a loan's note or a split's name. */
    val oldestTitle: String,
)

/** A sum may be larger than one entry can hold, so it is plain cents. */
data class LedgerTotal(
    val currency: CurrencyCode,
    val cents: Long,
)

/**
 * The Loan or Split sheet over Home (REQ-HOME-4 R25): totals per currency, never added together, and
 * one line per person and direction with the oldest open item first.
 */
data class LedgerSummary(
    val owedToYou: List<LedgerTotal>,
    val youOwe: List<LedgerTotal>,
    val lines: List<LedgerPersonLine>,
    /** Loans or shared bills behind [lines]; a bill several people owe on counts once. */
    val openEntries: Int,
) {
    val isEmpty: Boolean get() = lines.isEmpty()

    companion object {
        fun of(
            ledger: PersonLedger,
            source: LedgerSource,
            homeCurrency: CurrencyCode,
        ): LedgerSummary {
            val lines =
                ledger
                    .people()
                    .flatMap { person ->
                        person.openItems.filter { it.source == source }.groupBy { it.direction }.map { (way, items) ->
                            LedgerPersonLine(
                                personKey = person.personKey,
                                personName = person.displayName,
                                direction = way,
                                currency = person.currency,
                                openCents = items.sumOf { it.openAmount.amount.valueInCents },
                                oldestAtEpochMillis = items.first().atEpochMillis,
                                oldestTitle = items.first().title,
                            )
                        }
                    }.sortedBy { it.oldestAtEpochMillis }
            return LedgerSummary(
                owedToYou = lines.totals(LoanDirection.OWED_TO_ME, homeCurrency),
                youOwe = lines.totals(LoanDirection.I_OWE, homeCurrency),
                lines = lines,
                openEntries =
                    ledger
                        .people()
                        .flatMap { it.openItems }
                        .filter { it.source == source }
                        .distinctBy { it.sourceId }
                        .size,
            )
        }

        private fun List<LedgerPersonLine>.totals(
            way: LoanDirection,
            homeCurrency: CurrencyCode,
        ): List<LedgerTotal> =
            filter { it.direction == way }
                .groupBy { it.currency }
                .map { (currency, rows) -> LedgerTotal(currency, rows.sumOf { it.openCents }) }
                .sortedWith(compareBy<LedgerTotal> { it.currency != homeCurrency }.thenBy { it.currency.code })
    }
}
