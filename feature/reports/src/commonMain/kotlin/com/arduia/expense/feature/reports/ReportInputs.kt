package com.arduia.expense.feature.reports

import com.arduia.expense.domain.Debt
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.PersonAlias
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanRate
import com.arduia.expense.domain.RepeatRule
import com.arduia.expense.domain.Settlement
import com.arduia.expense.domain.SharedCost
import com.arduia.expense.domain.personalSpending
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** Everything the app has saved that a report can be made of. */
data class ReportSources(
    val records: List<FinanceRecord> = emptyList(),
    val people: ReportPeopleSources = ReportPeopleSources(),
    val plans: List<Plan> = emptyList(),
    val rates: List<PlanRate> = emptyList(),
    val repeatRules: List<RepeatRule> = emptyList(),
    val budget: Money? = null,
    val homeCurrency: String = "USD",
)

data class ReportPeopleSources(
    val debts: List<Debt> = emptyList(),
    /** Archived ones too: the user's part of a settled bill is still their part. */
    val sharedCosts: List<SharedCost> = emptyList(),
    val settlements: List<Settlement> = emptyList(),
    val aliases: List<PersonAlias> = emptyList(),
)

/** The sources with every moment turned into a calendar day once, so another period costs no new conversions. */
class ReportInputs(
    val sources: ReportSources,
    val today: LocalDate,
    private val zone: TimeZone,
) {
    /** Newest first. */
    val all: List<DayedRecord> =
        sources.records
            .sortedByDescending { it.recordedAtEpochMillis }
            .map { DayedRecord(dayOf(it.recordedAtEpochMillis), it) }

    /** The entries every total on Home, Journal and Reports is made of. */
    val personal: List<DayedRecord> =
        sources.records
            .personalSpending()
            .mapTo(HashSet()) { it.id }
            .let { ids -> all.filter { it.record.id in ids } }

    /** The first day anything was saved on; null when nothing was. */
    val firstDay: LocalDate? =
        listOfNotNull(
            all.lastOrNull()?.day,
            sources.people.debts
                .minOfOrNull { it.recordedAtEpochMillis }
                ?.let(::dayOf),
            sources.people.sharedCosts
                .minOfOrNull { it.recordedAtEpochMillis }
                ?.let(::dayOf),
            sources.plans.mapNotNull { it.startDate?.let(LocalDate::parse) }.minOrNull(),
        ).minOrNull()?.let { minOf(it, today) }

    /** Nothing was ever saved that a report could be made of. */
    val isBlank: Boolean =
        with(sources) { records.isEmpty() && plans.isEmpty() && people.debts.isEmpty() && people.sharedCosts.isEmpty() }

    /** The newest entry that is not in the future, where "nothing here" can lead (C28). */
    val latestEntryDay: LocalDate? = personal.firstOrNull { it.day <= today }?.day

    /** The same day and place with other sources. */
    internal fun with(sources: ReportSources): ReportInputs = ReportInputs(sources, today, zone)

    fun dayOf(epochMillis: Long): LocalDate = Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(zone).date
}
