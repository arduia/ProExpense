package com.arduia.expense.feature.plan

import com.arduia.expense.data.PlanRepository
import com.arduia.expense.data.Result
import com.arduia.expense.data.SharedCostInput
import com.arduia.expense.data.SharedCostRepository
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.EventId
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.Participant
import com.arduia.expense.domain.ParticipantId
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanType
import com.arduia.expense.domain.SplitStrategy

const val MAX_EXPENSE_TITLE = 40

class GroupExpenseUseCases(
    private val plans: PlanRepository,
    private val sharedCosts: SharedCostRepository,
    private val now: () -> Long,
) {
    /** G3 — an equal split among everyone; [payerKey] is a person key, [FUND_KEY] or [ME_KEY]. */
    suspend fun addEqual(
        planId: PlanId,
        names: Map<String, String>,
        title: String,
        cents: Long,
        payerKey: String,
    ): GroupResult {
        val plan = (plans.getById(planId) as? Result.Success)?.data
        if (plan == null || plan.type != PlanType.GROUP || plan.isReadOnly) return GroupResult.NotEditable
        val cleaned = title.trim().take(MAX_EXPENSE_TITLE)
        if (cleaned.isEmpty() || cents <= 0 || cents > MAX_AMOUNT_CENTS) {
            return GroupResult.Invalid(GroupInputError.FUND_OUT_OF_RANGE)
        }
        val keys = names.keys.toList()
        val shares = splitEqual(cents, keys)
        val people = keys.map { Participant(ParticipantId(it), names.getValue(it)) }
        val participants = people + Participant(ParticipantId(FUND_KEY), "Fund")
        val money = shares.mapKeys { ParticipantId(it.key) }.mapValues { Money(Amount(it.value), plan.currency) }
        val strategy = SplitStrategy.CustomSplit(money + (ParticipantId(FUND_KEY) to Money(Amount(0), plan.currency)))
        val input =
            SharedCostInput(
                title = cleaned,
                total = Money(Amount(cents), plan.currency),
                participants = participants,
                splitStrategy = strategy,
                recordedAtEpochMillis = now(),
                payerId = ParticipantId(payerKey),
                eventId = EventId(planId.value),
            )
        return when (val r = sharedCosts.create(input)) {
            is Result.Success -> GroupResult.Done(planId)
            is Result.Error -> GroupResult.Failed(r.message)
        }
    }
}
