package com.arduia.expense.feature.plan

import com.arduia.expense.data.PlanGroupRepository
import com.arduia.expense.data.PlanRepository
import com.arduia.expense.data.Result
import com.arduia.expense.data.SettlementRepository
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FundEntry
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.PairSettlement
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanPerson
import com.arduia.expense.domain.PlanType
import com.arduia.expense.domain.Settlement
import com.arduia.expense.domain.SettlementDirection

const val ME_KEY = "me"
const val MAX_GROUP_PEOPLE = 10

enum class GroupInputError {
    NEED_A_FRIEND,
    TOO_MANY_PEOPLE,
    DUPLICATE_FRIEND,
    FUND_OUT_OF_RANGE,
    FRIEND_IN_USE,
    NOT_A_GROUP,
}

sealed interface GroupResult {
    data class Done(
        val planId: PlanId,
        val ref: String? = null,
    ) : GroupResult

    data class Invalid(
        val error: GroupInputError,
        val detail: PlanInputError? = null,
    ) : GroupResult

    data object NotEditable : GroupResult

    data class Failed(
        val message: String,
    ) : GroupResult
}

/** G12 — what the close confirmation has to say; null parts mean nothing to warn about. */
data class CloseWarning(
    val stillOwed: List<PairMoney>,
    val fundLeftCents: Long,
) {
    val needsConfirm: Boolean get() = stillOwed.isNotEmpty() || fundLeftCents > 0
}

fun closeWarning(balances: GroupBalances): CloseWarning = CloseWarning(balances.owes, balances.fundLeftCents.coerceAtLeast(0))

class GroupUseCases(
    private val plans: PlanRepository,
    private val group: PlanGroupRepository,
    private val settlements: SettlementRepository,
    private val planUseCases: PlanUseCases,
    private val newId: () -> String,
    private val now: () -> Long,
) {
    /** G1 — You plus 1–9 friends; [startingFund] is each friend's key → cents put in (0 allowed). */
    suspend fun create(
        name: String,
        currency: CurrencyCode,
        friendKeys: List<String>,
        startingFund: Map<String, Long>,
        fundHolderKey: String = ME_KEY,
        limitCents: Long? = null,
        startDate: String? = null,
        endDate: String? = null,
    ): GroupResult {
        val friends = friendKeys.map { it.trim() }.filter { it.isNotEmpty() }
        if (friends.isEmpty()) return GroupResult.Invalid(GroupInputError.NEED_A_FRIEND)
        if (friends.distinctBy { it.lowercase() }.size != friends.size) {
            return GroupResult.Invalid(GroupInputError.DUPLICATE_FRIEND)
        }
        if (friends.size + 1 > MAX_GROUP_PEOPLE) return GroupResult.Invalid(GroupInputError.TOO_MANY_PEOPLE)
        if (startingFund.values.any { it !in 0..MAX_AMOUNT_CENTS }) {
            return GroupResult.Invalid(GroupInputError.FUND_OUT_OF_RANGE)
        }
        return when (val r = planUseCases.create(PlanType.GROUP, name, currency, limitCents, startDate, endDate)) {
            is PlanSaveResult.Invalid -> GroupResult.Invalid(GroupInputError.NEED_A_FRIEND, r.error)
            is PlanSaveResult.Failed -> GroupResult.Failed(r.message)
            PlanSaveResult.NotEditable -> GroupResult.NotEditable
            is PlanSaveResult.Saved -> {
                val people = (listOf(ME_KEY) + friends).map { PlanPerson(r.id, it, holdsFund = it == fundHolderKey) }
                (group.setPeople(r.id, people) as? Result.Error)?.let { return GroupResult.Failed(it.message) }
                startingFund.filterValues { it > 0 }.forEach { (key, cents) -> addFund(r.id, key, cents) }
                GroupResult.Done(r.id)
            }
        }
    }

    /** G2 — money put in is a transfer, never spending. A friend's fund-in is also a People settlement with You. */
    suspend fun addFund(
        planId: PlanId,
        personKey: String,
        cents: Long,
    ): GroupResult {
        val plan = (plans.getById(planId) as? Result.Success)?.data
        if (plan == null || plan.type != PlanType.GROUP || plan.isReadOnly) return GroupResult.NotEditable
        if (cents <= 0 || cents > MAX_AMOUNT_CENTS) return GroupResult.Invalid(GroupInputError.FUND_OUT_OF_RANGE)
        val settlementId =
            if (personKey !=
                ME_KEY
            ) {
                newId().also { recordWithMe(it, personKey, cents, plan.currency, theyPaidMe = true, note = plan.name) }
            } else {
                null
            }
        val entry = FundEntry(newId(), planId, personKey, cents, settlementId, now())
        return when (val r = group.addFundEntry(entry)) {
            is Result.Success -> GroupResult.Done(planId)
            is Result.Error -> GroupResult.Failed(r.message)
        }
    }

    /** G9 — adds a friend (existing or new name), optionally with money put in. */
    suspend fun addFriend(
        planId: PlanId,
        current: List<PlanPerson>,
        friendKey: String,
        fundCents: Long = 0,
    ): GroupResult {
        val plan = (plans.getById(planId) as? Result.Success)?.data
        if (plan == null || plan.type != PlanType.GROUP || plan.isReadOnly) return GroupResult.NotEditable
        val key = friendKey.trim()
        if (key.isEmpty()) return GroupResult.Invalid(GroupInputError.NEED_A_FRIEND)
        if (current.any { it.personKey.equals(key, ignoreCase = true) }) {
            return GroupResult.Invalid(GroupInputError.DUPLICATE_FRIEND)
        }
        if (current.size >= MAX_GROUP_PEOPLE) return GroupResult.Invalid(GroupInputError.TOO_MANY_PEOPLE)
        val saved = group.setPeople(planId, current + PlanPerson(planId, key))
        if (saved is Result.Error) return GroupResult.Failed(saved.message)
        if (fundCents > 0) addFund(planId, key, fundCents)
        return GroupResult.Done(planId)
    }

    /** G9 — a friend in an expense, with money in or an open amount stays; the caller decides [inUse] from real data. */
    suspend fun removeFriend(
        planId: PlanId,
        current: List<PlanPerson>,
        friendKey: String,
        inUse: Boolean,
    ): GroupResult {
        val plan = (plans.getById(planId) as? Result.Success)?.data
        if (plan == null || plan.isReadOnly) return GroupResult.NotEditable
        if (inUse || friendKey == ME_KEY) return GroupResult.Invalid(GroupInputError.FRIEND_IN_USE)
        return when (val r = group.setPeople(planId, current.filter { it.personKey != friendKey })) {
            is Result.Success -> GroupResult.Done(planId)
            is Result.Error -> GroupResult.Failed(r.message)
        }
    }

    /** G7 — a part or full payment between a pair; You↔friend also lands in People as a settlement. */
    suspend fun settle(
        planId: PlanId,
        pair: PairMoney,
        cents: Long = pair.cents,
    ): GroupResult {
        val plan = (plans.getById(planId) as? Result.Success)?.data ?: return GroupResult.NotEditable
        if (cents <= 0 || cents > pair.cents) return GroupResult.Invalid(GroupInputError.FUND_OUT_OF_RANGE)
        val other =
            if (pair.fromKey == ME_KEY) {
                pair.toKey
            } else if (pair.toKey == ME_KEY) {
                pair.fromKey
            } else {
                null
            }
        if (other != null) {
            recordWithMe(newId(), other, cents, plan.currency, theyPaidMe = pair.toKey == ME_KEY, note = plan.name)
        }
        val row = PairSettlement(newId(), planId, pair.fromKey, pair.toKey, cents, now())
        return when (val r = group.addPairSettlement(row)) {
            is Result.Success -> GroupResult.Done(planId, row.id)
            is Result.Error -> GroupResult.Failed(r.message)
        }
    }

    suspend fun undoSettle(
        planId: PlanId,
        settlementId: String,
    ): GroupResult =
        when (val r = group.deletePairSettlement(settlementId)) {
            is Result.Success -> GroupResult.Done(planId)
            is Result.Error -> GroupResult.Failed(r.message)
        }

    private suspend fun recordWithMe(
        id: String,
        friendKey: String,
        cents: Long,
        currency: CurrencyCode,
        theyPaidMe: Boolean,
        note: String,
    ) {
        settlements.record(
            Settlement(
                id = id,
                personKey = friendKey,
                money = Money(Amount(cents), currency),
                direction = if (theyPaidMe) SettlementDirection.THEY_PAID_ME else SettlementDirection.I_PAID_THEM,
                recordedAtEpochMillis = now(),
                note = note,
            ),
        )
    }
}
