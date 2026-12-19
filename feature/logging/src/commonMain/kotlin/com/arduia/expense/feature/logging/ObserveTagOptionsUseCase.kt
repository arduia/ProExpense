package com.arduia.expense.feature.logging

import com.arduia.expense.data.DebtRepository
import com.arduia.expense.data.PlanRepository
import com.arduia.expense.domain.Debt
import com.arduia.expense.domain.DebtDirection
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanStatus
import com.arduia.expense.domain.PlanType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn

/** Live tag-link choices (events + debts) for the expense entry tag picker. */
class ObserveTagOptionsUseCase(
    private val planRepository: PlanRepository,
    private val debtRepository: DebtRepository,
) {
    operator fun invoke(): Flow<List<TagOption>> =
        combine(planRepository.observeAll(), debtRepository.observeAll()) { plans, debts ->
            // PC8: only Events and Trips take expenses; archived plans are not offered.
            plans.filter { it.type != PlanType.GROUP && !it.archived }.map { it.toTagOption() } +
                debts.map { it.toTagOption() }
        }

    private fun Plan.toTagOption() =
        TagOption(
            id = id.value,
            kind = TagOptionKind.EVENT,
            eventName = name,
            eventStartEpochMillis = startDate?.toEpochMillis(),
            eventEndEpochMillis = endDate?.toEpochMillis(),
            eventIsClosed = status == PlanStatus.CLOSED,
        )

    private fun String.toEpochMillis(): Long = LocalDate.parse(this).atStartOfDayIn(localZone()).toEpochMilliseconds()

    private fun localZone(): TimeZone = TimeZone.currentSystemDefault()

    private fun Debt.toTagOption() =
        TagOption(
            id = id.value,
            kind = TagOptionKind.DEBT,
            debtPersonName = personName,
            debtIsOwedToMe = direction == DebtDirection.OWED_TO_ME,
            debtAmountCents = money.amount.valueInCents,
        )
}
