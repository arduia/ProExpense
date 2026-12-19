package com.arduia.expense.feature.plan

import com.arduia.expense.data.PlanRepository
import com.arduia.expense.data.Result
import com.arduia.expense.data.SharedCostInput
import com.arduia.expense.data.SharedCostRepository
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.EventId
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.Participant
import com.arduia.expense.domain.ParticipantId
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanType
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.SplitStrategy

const val MAX_EXPENSE_TITLE = 40
private const val JOURNAL_SHARE_CATEGORY = "shopping"

class GroupExpenseUseCases(
    private val plans: PlanRepository,
    private val sharedCosts: SharedCostRepository,
    private val now: () -> Long,
    private val saveRecord: suspend (FinanceRecord) -> Result<Unit> = { Result.Success(Unit) },
) {
    /** G3 — an equal split among everyone; [payerKey] is a person key, [FUND_KEY] or [ME_KEY]. */
    suspend fun addEqual(
        planId: PlanId,
        names: Map<String, String>,
        title: String,
        cents: Long,
        payerKey: String,
    ): GroupResult = add(planId, names, title, cents, payerKey, null)

    /** G4 — [customShares] must add up to [cents] exactly; null splits equally. */
    suspend fun add(
        planId: PlanId,
        names: Map<String, String>,
        title: String,
        cents: Long,
        payerKey: String,
        customShares: Map<String, Long>?,
        saveMyShare: Boolean = false,
    ): GroupResult {
        val plan = (plans.getById(planId) as? Result.Success)?.data
        if (plan == null || plan.type != PlanType.GROUP || plan.isReadOnly) return GroupResult.NotEditable
        val cleaned = title.trim().take(MAX_EXPENSE_TITLE)
        if (cleaned.isEmpty() || cents <= 0 || cents > MAX_AMOUNT_CENTS) {
            return GroupResult.Invalid(GroupInputError.FUND_OUT_OF_RANGE)
        }
        val keys = names.keys.toList()
        if (customShares != null && customSplitLeftCents(cents, customShares, keys) != 0L) {
            return GroupResult.Invalid(GroupInputError.FUND_OUT_OF_RANGE)
        }
        val shares = customShares?.let { given -> keys.associateWith { given[it] ?: 0L } } ?: splitEqual(cents, keys)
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
            is Result.Success -> {
                val mine = shares[ME_KEY] ?: 0L
                if (saveMyShare && mine > 0) {
                    val money = Money(Amount(mine), plan.currency)
                    val record =
                        FinanceRecord(
                            id = RecordId(r.data.id.value + "-share"),
                            money = money,
                            homeCurrencyMoney = money,
                            categoryId = CategoryId(JOURNAL_SHARE_CATEGORY),
                            type = RecordType.EXPENSE,
                            note = cleaned,
                            recordedAtEpochMillis = now(),
                            link = RecordLink.ToSharedCost(r.data.id),
                        )
                    (saveRecord(record) as? Result.Error)?.let { return GroupResult.Failed(it.message) }
                }
                GroupResult.Done(planId)
            }
            is Result.Error -> GroupResult.Failed(r.message)
        }
    }
}

/** G4 — what is still to assign (positive) or over-assigned (negative) in a custom split. */
fun customSplitLeftCents(
    total: Long,
    shares: Map<String, Long>,
    keys: List<String>,
): Long = total - keys.sumOf { shares[it] ?: 0L }
