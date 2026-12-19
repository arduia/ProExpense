package com.arduia.expense.feature.plan

import com.arduia.expense.data.PlanGroupRepository
import com.arduia.expense.data.SharedCostRepository
import com.arduia.expense.domain.EventId
import com.arduia.expense.domain.FundEntry
import com.arduia.expense.domain.PairSettlement
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanPerson
import com.arduia.expense.domain.SharedCost
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf

/** The fund is a zero-share participant so a shared cost can say "paid from the fund" (D5). */
const val FUND_KEY = "fund"

data class GroupSnapshot(
    val planId: PlanId,
    val people: List<PlanPerson>,
    val fund: List<FundEntry>,
    val settlements: List<PairSettlement>,
    val costs: List<SharedCost>,
) {
    val fundHolder: String get() = people.firstOrNull { it.holdsFund }?.personKey ?: ME_KEY
    val balances: GroupBalances by lazy { computeGroupBalances(toInput()) }

    /** G9 — a friend in an expense, with money put in, or in an open amount stays. */
    fun isInUse(key: String): Boolean =
        costs.any { c ->
            c.participants.any { it.id.value == key } &&
                c.shares().any { (id, m) -> id.value == key && m.amount.valueInCents > 0 }
        } ||
            fund.any { it.personKey == key } ||
            balances.owes.any { it.fromKey == key || it.toKey == key }

    private fun toInput(): GroupInput =
        GroupInput(
            meKey = ME_KEY,
            fundHolder = fundHolder,
            costs = costs.map { it.toGroupCost() },
            fundEntries = fund.map { PairMoney(it.personKey, fundHolder, it.cents) },
            settlements = settlements.map { PairMoney(it.fromPersonKey, it.toPersonKey, it.cents) },
        )
}

private fun SharedCost.toGroupCost(): GroupCost {
    val payer = payerId?.value
    val real = shares().filterKeys { it.value != FUND_KEY }
    return GroupCost(
        totalCents = total.amount.valueInCents,
        paidBy =
            when (payer) {
                null, ME_KEY -> Payer.Person(ME_KEY)
                FUND_KEY -> Payer.Fund
                else -> Payer.Person(payer)
            },
        shares = real.map { (id, m) -> id.value to m.amount.valueInCents }.toMap(),
    )
}

class GroupObserver(
    private val group: PlanGroupRepository,
    private val sharedCosts: SharedCostRepository,
) {
    fun observe(planIds: List<PlanId>): Flow<Map<PlanId, GroupSnapshot>> {
        if (planIds.isEmpty()) return flowOf(emptyMap())
        val perPlan =
            planIds.map { id ->
                combine(group.observePeople(id), group.observeFund(id), group.observePairSettlements(id)) { p, f, s ->
                    Triple(p, f, s)
                }
            }
        return combine(combine(perPlan) { it.toList() }, sharedCosts.observeAll()) { rows, costs ->
            planIds.indices.associate { i ->
                val id = planIds[i]
                val (people, fund, settlements) = rows[i]
                id to GroupSnapshot(id, people, fund, settlements, costs.filter { it.eventId == EventId(id.value) })
            }
        }
    }
}
