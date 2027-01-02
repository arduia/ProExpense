package com.arduia.expense.feature.reports

import com.arduia.expense.domain.Money
import com.arduia.expense.domain.PersonAlias
import com.arduia.expense.domain.PersonBalance
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.domain.PersonLedger

internal fun peoplePart(
    inputs: ReportInputs,
    period: ReportPeriod,
): PeoplePart {
    val sources = inputs.sources.people
    val aliases = PersonAlias.canonicalMap(sources.aliases)
    val balances =
        PersonLedger
            .build(sources.sharedCosts, sources.loans, sources.settlements, aliases)
            .people()
            .filter { it.openItems.isNotEmpty() }
    return PeoplePart(
        open = openTotals(balances, inputs.sources.homeCurrency),
        people = openPeople(balances, inputs).sortedBy { it.since },
        marks = personMarks(inputs, period, aliases),
        shared = sharedParts(inputs, period),
        everUsed = sources.loans.isNotEmpty() || sources.sharedCosts.isNotEmpty(),
    )
}

private val Money.cents: Long get() = amount.valueInCents

private fun openTotals(
    balances: List<PersonBalance>,
    homeCurrency: String,
): List<OpenTotal> =
    balances
        .groupBy { it.currency.code }
        .map { (code, rows) ->
            OpenTotal(
                code,
                owedToYouCents = rows.sumOf { person -> if (person.isOwedToYou) person.net.cents else 0L },
                youOweCents = rows.sumOf { person -> if (person.isOwedToYou) 0L else person.net.cents },
            )
        }.sortedWith(compareBy({ it.currency != homeCurrency }, { it.currency }))

private fun openPeople(
    balances: List<PersonBalance>,
    inputs: ReportInputs,
): List<OpenPerson> {
    val (friends, others) = balances.partition { it.isFriend }
    val fromSplits =
        others
            .groupBy { it.currency.code to it.isOwedToYou }
            .map { (side, rows) ->
                val cents = rows.sumOf { it.net.cents }
                OpenPerson(
                    personKey = "",
                    name = "",
                    currency = side.first,
                    netCents = if (side.second) cents else -cents,
                    since = inputs.dayOf(rows.minOf { it.openItems.first().atEpochMillis }),
                    isFromSplits = true,
                )
            }
    return friends.map { it.toOpenPerson(inputs) } + fromSplits
}

private fun PersonBalance.toOpenPerson(inputs: ReportInputs) =
    OpenPerson(
        personKey = personKey,
        name = displayName,
        currency = currency.code,
        netCents = if (isOwedToYou) net.cents else -net.cents,
        since = inputs.dayOf(openItems.first().atEpochMillis),
    )

private fun personMarks(
    inputs: ReportInputs,
    period: ReportPeriod,
    aliases: Map<String, String>,
): List<PersonMark> {
    val sources = inputs.sources.people
    val loans =
        sources.loans.map {
            val key = PersonKey.of(it.personName)
            PersonMark(
                day = inputs.dayOf(it.recordedAtEpochMillis),
                kind = it.direction.mark(),
                id = it.id.value,
                title = it.personName.trim(),
                cents = it.money.cents,
                currency = it.money.currency.code,
                personKey = aliases[key] ?: key,
            )
        }
    val bills =
        sources.sharedCosts.map {
            PersonMark(
                day = inputs.dayOf(it.recordedAtEpochMillis),
                kind = PersonMarkKind.Shared,
                id = it.id.value,
                title = it.title,
                cents = it.total.cents,
                currency = it.total.currency.code,
                personKey = null,
            )
        }
    return (loans + bills)
        .filter { it.day in period.start..period.end }
        .sortedWith(compareByDescending<PersonMark> { it.day }.thenBy { it.kind }.thenBy { it.id })
}

/** The user is always the first participant of a shared bill. */
private fun sharedParts(
    inputs: ReportInputs,
    period: ReportPeriod,
): List<SharedPart> =
    inputs.sources.people.sharedCosts
        .filter { inputs.dayOf(it.recordedAtEpochMillis) in period.start..period.end }
        .groupBy { it.total.currency.code }
        .map { (code, bills) ->
            SharedPart(
                currency = code,
                ownCents = bills.sumOf { bill -> bill.shares()[bill.participants.first().id]?.cents ?: 0L },
                totalCents = bills.sumOf { it.total.cents },
                bills = bills.size,
            )
        }.sortedWith(compareBy({ it.currency != inputs.sources.homeCurrency }, { it.currency }))
