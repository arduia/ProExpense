package com.arduia.expense.feature.reports

import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.RecordType
import kotlinx.coroutines.flow.map

/** A currency or category that can be left out, with how many entries it holds. */
data class CountedChoice(
    val key: String,
    val entries: Int,
)

/** Why a part cannot be ticked. */
enum class MissingPart {
    NoEntries,
    NothingSpent,
    OnlyThisMonth,
    NoBudget,
    OnlyInHomeCurrency,
    NoBills,
    NoOtherCurrency,
    NeverShared,
    NothingOpen,
    NoSharedBill,
    NoPlans,
    OnlyEntries,
}

/** What a report of these dates and currencies can hold; the page's own builder worked the figures out (C25). */
data class DownloadContent(
    val report: Report,
    val homeCurrency: String,
    /** Every currency of the entries in the dates, home first, then by number of entries. */
    val currencies: List<CountedChoice>,
    /** Every category of the entries in the ticked currencies, dearest first, money in last. */
    val categories: List<CountedChoice>,
    val missing: Map<ReportFilePart, MissingPart>,
) {
    /** The foreign currency totals could be in: the one ticked alone, else the one used most. */
    fun foreignFor(options: ReportOptions): String? {
        val on = kept(currencies, options.withoutCurrencies)
        val foreign = currencies.map { it.key }.filter { it != homeCurrency }
        return foreign.firstOrNull { it in on } ?: foreign.firstOrNull()
    }

    fun parts(options: ReportOptions): Set<ReportFilePart> =
        if (options.format == ReportFormat.Csv) {
            setOf(ReportFilePart.Entries).filterTo(LinkedHashSet()) { it !in missing }
        } else {
            ReportFilePart.entries.filterTo(LinkedHashSet()) { it in options.parts && it !in missing }
        }

    /** CSV holds entries only (C18); the ticks of the other parts wait for another format. */
    fun missingFor(options: ReportOptions): Map<ReportFilePart, MissingPart> =
        if (options.format == ReportFormat.Csv) {
            ReportFilePart.entries.filter { it != ReportFilePart.Entries }.associateWith { MissingPart.OnlyEntries } +
                missing.filterKeys { it == ReportFilePart.Entries }
        } else {
            missing
        }

    fun entries(options: ReportOptions): List<DayedRecord> {
        val on = kept(categories, options.withoutCategories)
        return report.entries.filter { it.record.fileCategoryKey() in on }
    }

    fun entryCount(options: ReportOptions): Int {
        val on = kept(categories, options.withoutCategories)
        return categories.sumOf { if (it.key in on) it.entries else 0 }
    }

    companion object {
        /** What stays in; when everything of these dates was left out before, nothing is left out now. */
        fun kept(
            choices: List<CountedChoice>,
            without: Set<String>,
        ): Set<String> {
            val all = choices.mapTo(LinkedHashSet()) { it.key }
            return (all - without).ifEmpty { all }
        }

        /** The last one stays ticked (R18). */
        fun toggle(
            choices: List<CountedChoice>,
            without: Set<String>,
            key: String,
        ): Set<String> {
            val on = kept(choices, without)
            return without.keeping(choices, if (key in on) on - key else on + key)
        }

        /** Ticks all; when all are ticked already, leaves only the first, so picking one is two taps. */
        fun toggleAll(
            choices: List<CountedChoice>,
            without: Set<String>,
        ): Set<String> {
            val all = choices.map { it.key }
            val on = kept(choices, without)
            return without.keeping(choices, if (on.size == all.size) all.take(1).toSet() else all.toSet())
        }

        private fun Set<String>.keeping(
            choices: List<CountedChoice>,
            next: Set<String>,
        ): Set<String> {
            if (next.isEmpty()) return this
            val all = choices.mapTo(HashSet()) { it.key }
            return this - all + (all - next)
        }
    }
}

/** Ticks or clears a whole group; parts without data are left as they are. */
fun ReportOptions.toggle(
    group: ReportPartGroup,
    missing: Map<ReportFilePart, MissingPart>,
): ReportOptions {
    val offered = ReportFilePart.of(group).filter { it !in missing }.toSet()
    return copy(parts = if (parts.containsAll(offered)) parts - offered else parts + offered)
}

fun ReportOptions.toggle(part: ReportFilePart): ReportOptions {
    val next = if (part in parts) parts - part else parts + part
    return copy(parts = next)
}

/** Money in is a group of its own kind, so it never shares a tick with a cost of the same category. */
fun DayedRecord.isMoneyIn(): Boolean = record.type == RecordType.INCOME

internal fun FinanceRecord.fileCategoryKey(): String {
    val isIncome = type == RecordType.INCOME
    return if (isIncome) REPORT_INCOME_KEY else reportCategoryKey()
}

/** Income is one tick in the list of categories; its own category names are shown on the entries. */
const val REPORT_INCOME_KEY = "@income"

/** Works out what the file can hold for [period]; nothing here depends on the ticks of parts or categories. */
fun ReportInputs.downloadContent(
    period: ReportPeriod,
    options: ReportOptions,
): DownloadContent {
    val home = sources.homeCurrency
    val currencies =
        personal
            .within(period.span)
            .groupingBy { it.record.money.currency.code }
            .eachCount()
            .map { (code, entries) -> CountedChoice(code, entries) }
            .sortedWith(compareBy({ it.key != home }, { -it.entries }, { it.key }))
    val on = DownloadContent.kept(currencies, options.withoutCurrencies)
    val without = currencies.map { it.key }.toSet() - on
    val alone = on.singleOrNull()?.takeIf { it != home && !options.totalsInHome }
    val report = reportWithout(without, alone, period)
    return DownloadContent(
        report = report,
        homeCurrency = home,
        currencies = currencies,
        categories = categoryChoices(report),
        missing = missingParts(this, report, home),
    )
}

private fun ReportInputs.reportWithout(
    without: Set<String>,
    alone: String?,
    period: ReportPeriod,
): Report {
    val whole = ReportBuilder.build(this, period)
    val rest = sources.without(without)
    return when {
        alone != null -> {
            val inHome = ReportBuilder.build(with(rest), period)
            ReportBuilder.build(with(rest.countedIn(alone)), period).withPeopleOf(whole, without).withPlansOf(inHome)
        }
        without.isEmpty() -> whole
        else -> ReportBuilder.build(with(rest), period).withPeopleOf(whole, without).withBudgetOf(whole)
    }
}

/** The budget is about everything spent, whichever currencies the report shows. */
private fun Report.withBudgetOf(whole: Report): Report = copy(money = money.copy(budget = whole.money.budget))

private fun ReportSources.without(currencies: Set<String>): ReportSources =
    copy(
        records = records.filter { it.money.currency.code !in currencies },
        repeatRules = repeatRules.filter { it.money.currency.code !in currencies },
    )

/** The entries of one currency with its own amounts as the total. */
private fun ReportSources.countedIn(currency: String): ReportSources =
    copy(
        records = records.filter { it.money.currency.code == currency }.map { it.copy(homeCurrencyMoney = it.money) },
        budget = null,
        homeCurrency = currency,
    )

/** What a plan cost in all, and its limit, stay in the plan's own currency. */
private fun Report.withPlansOf(inHome: Report): Report {
    val costs = plans.plans.associate { it.planId to it.homeCents }
    return copy(
        plans =
            inHome.plans.copy(
                totalCents = plans.totalCents,
                plans = inHome.plans.plans.map { it.copy(homeCents = costs[it.planId] ?: 0L) },
            ),
    )
}

private fun Report.withPeopleOf(
    whole: Report,
    without: Set<String>,
): Report =
    copy(
        people =
            whole.people.copy(
                open = whole.people.open.filter { it.currency !in without },
                people = whole.people.people.filter { it.currency !in without },
                marks = whole.people.marks.filter { it.currency !in without },
                shared = whole.people.shared.filter { it.currency !in without },
            ),
    )

private fun categoryChoices(report: Report): List<CountedChoice> {
    val incomes = report.entries.count { it.isMoneyIn() }
    return report.spending.categories.map { CountedChoice(it.key, it.entries) } +
        listOf(CountedChoice(REPORT_INCOME_KEY, incomes)).filter { incomes > 0 }
}

private fun missingParts(
    inputs: ReportInputs,
    report: Report,
    homeCurrency: String,
): Map<ReportFilePart, MissingPart> {
    val hasSpent = report.entries.any { !it.isMoneyIn() }
    val people = report.people
    val period = report.period
    val isThisMonth = period.kind == ReportPeriodKind.Month && inputs.today in period.start..period.end
    val noBudget =
        when {
            !isThisMonth -> MissingPart.OnlyThisMonth
            inputs.sources.budget == null -> MissingPart.NoBudget
            report.homeCurrency != homeCurrency -> MissingPart.OnlyInHomeCurrency
            else -> MissingPart.NoBudget
        }
    val reasons =
        listOf(
            Triple(ReportFilePart.Summary, report.entries.isNotEmpty(), MissingPart.NoEntries),
            Triple(ReportFilePart.Categories, hasSpent, MissingPart.NothingSpent),
            Triple(ReportFilePart.Biggest, hasSpent, MissingPart.NothingSpent),
            Triple(ReportFilePart.Entries, report.entries.isNotEmpty(), MissingPart.NoEntries),
            Triple(ReportFilePart.Income, report.entries.isNotEmpty(), MissingPart.NoEntries),
            Triple(ReportFilePart.Budget, report.money.budget != null, noBudget),
            Triple(ReportFilePart.Bills, report.money.bills.isNotEmpty(), MissingPart.NoBills),
            Triple(ReportFilePart.OtherCurrencies, report.money.foreign.isNotEmpty(), MissingPart.NoOtherCurrency),
            Triple(
                ReportFilePart.Debts,
                people.people.isNotEmpty(),
                if (people.everUsed) MissingPart.NothingOpen else MissingPart.NeverShared,
            ),
            Triple(
                ReportFilePart.SharedBills,
                people.shared.isNotEmpty(),
                if (people.everUsed) MissingPart.NoSharedBill else MissingPart.NeverShared,
            ),
            Triple(ReportFilePart.Plans, report.plans.plans.isNotEmpty(), MissingPart.NoPlans),
            Triple(ReportFilePart.Year, report.year.totalCents > 0, MissingPart.NothingSpent),
        )
    return reasons.filter { (_, isThere, _) -> !isThere }.associate { (part, _, reason) -> part to reason }
}
