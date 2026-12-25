package com.arduia.expense.feature.logging

import com.arduia.expense.data.LoanRepository
import com.arduia.expense.data.PlanRepository
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn

/** Live tag-link choices (events + loans) for the expense entry tag picker. */
class ObserveTagOptionsUseCase(
    private val planRepository: PlanRepository,
    private val loanRepository: LoanRepository,
) {
    operator fun invoke(): Flow<List<TagOption>> =
        combine(planRepository.observeAll(), loanRepository.observeAll()) { plans, loans ->
            // REQ-PLN-4 S8: every plan type takes linked expenses, groups included; archived plans are not offered.
            plans.filter { !it.archived }.map { it.toTagOption() } +
                loans.map { it.toTagOption() }
        }

    private fun Plan.toTagOption() =
        TagOption(
            id = id.value,
            kind = TagOptionKind.EVENT,
            eventName = name,
            eventStartEpochMillis = startDate?.toEpochMillis(),
            eventEndEpochMillis = endDate?.toEpochMillis(),
            eventIsClosed = status == PlanStatus.CLOSED,
            planType = type,
        )

    private fun String.toEpochMillis(): Long = LocalDate.parse(this).atStartOfDayIn(localZone()).toEpochMilliseconds()

    private fun localZone(): TimeZone = TimeZone.currentSystemDefault()

    private fun Loan.toTagOption() =
        TagOption(
            id = id.value,
            kind = TagOptionKind.LOAN,
            loanPersonName = personName,
            loanIsOwedToMe = direction == LoanDirection.OWED_TO_ME,
            loanAmountCents = money.amount.valueInCents,
        )
}
