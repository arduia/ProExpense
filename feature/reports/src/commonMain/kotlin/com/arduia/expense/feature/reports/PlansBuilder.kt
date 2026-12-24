package com.arduia.expense.feature.reports

import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanType
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.byCurrency
import com.arduia.expense.domain.sumSpent
import com.arduia.expense.domain.toSpentLine
import kotlinx.datetime.LocalDate

/** Trips and events; a group cost is other people's money too, so it is not a cost of the user's own (R13). */
internal fun plansPart(
    inputs: ReportInputs,
    period: ReportPeriod,
): PlansPart {
    val plans = inputs.sources.plans.filter { it.type != PlanType.GROUP }
    val linked =
        inputs.all
            .filter { it.record.type == RecordType.EXPENSE }
            .groupBy { (it.record.link as? RecordLink.ToPlan)?.planId }
    val rates = inputs.sources.rates.groupBy { it.planId }
    val costs =
        plans.mapNotNull { plan ->
            val rows = linked[plan.id].orEmpty()
            planCost(plan, rows, period) {
                sumSpent(
                    plan.currency.code,
                    rows.map { it.record.toSpentLine() },
                    rates[plan.id].orEmpty().byCurrency(),
                ).cents
            }
        }
    val shown = costs.map { it.planId }.toSet()
    return PlansPart(
        totalCents = costs.sumOf { it.homeCents },
        plans = costs.sortedWith(compareBy({ it.days.firstOrNull() ?: it.dates?.start }, { it.planId })),
        entries =
            inputs.all
                .within(period.span)
                .filter { it.record.type == RecordType.EXPENSE }
                .filter { (it.record.link as? RecordLink.ToPlan)?.planId?.value in shown },
        everUsed = plans.isNotEmpty(),
    )
}

/** Null when the plan neither runs nor costs anything in the period. */
private fun planCost(
    plan: Plan,
    rows: List<DayedRecord>,
    period: ReportPeriod,
    spentCents: () -> Long,
): PlanCost? {
    val inside = rows.within(period.span)
    val start = plan.startDate?.let(LocalDate::parse)
    val end = plan.endDate?.let(LocalDate::parse)
    val dates = if (start != null && end != null && start <= end) start..end else null
    val overlaps = dates != null && dates.start <= period.end && dates.endInclusive >= period.start
    if (inside.isEmpty() && !overlaps) return null
    return PlanCost(
        planId = plan.id.value,
        name = plan.name,
        type = plan.type,
        dates = dates,
        homeCents = inside.sumOf { it.homeCents },
        currency = plan.currency.code,
        spentCents = spentCents(),
        limitCents = plan.limitCents,
        isWhollyInside = inside.size == rows.size,
        days =
            if (dates != null) {
                period.days().filter { it in dates }
            } else {
                inside.map { it.day }.distinct().sorted()
            },
    )
}
