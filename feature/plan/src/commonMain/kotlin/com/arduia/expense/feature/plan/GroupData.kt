package com.arduia.expense.feature.plan

import com.arduia.expense.data.PlanGroupRepository
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.FundEntry
import com.arduia.expense.domain.FundPayment
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanConverter
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanPerson
import com.arduia.expense.domain.sumSpent
import com.arduia.expense.domain.toSpentLine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf

/** A group's people, money put in and the linked expenses paid from that money (REQ-PLN-4 S5, S8). */
data class GroupSnapshot(
    val planId: PlanId,
    val people: List<PlanPerson>,
    val fund: List<FundEntry>,
    val payments: List<FundPayment> = emptyList(),
) {
    val fundHolder: String get() = people.firstOrNull { it.holdsFund }?.personKey ?: ME_KEY
    val putInCents: Long get() = fund.sumOf { it.cents }

    fun putInBy(key: String): Long = fund.filter { it.personKey == key }.sumOf { it.cents }

    /** A friend with money put in stays in the group. */
    fun isInUse(key: String): Boolean = fund.any { it.personKey == key }

    /** Only marks on records still linked to this plan count; a record moved away or deleted drops out. */
    fun paidRecordIds(linked: List<FinanceRecord>): Set<String> {
        val marked = payments.map { it.recordId }.toSet()
        return linked.map { it.id.value }.filter { it in marked }.toSet()
    }
}

/** S5 — Spent is every linked expense in full; the fund left is what was put in minus what it paid. */
data class GroupMoney(
    val spentCents: Long,
    val withoutRate: Int,
    val putInCents: Long,
    val paidFromFundCents: Long,
) {
    val fundLeftCents: Long get() = putInCents - paidFromFundCents
}

fun groupMoney(
    plan: Plan,
    snapshot: GroupSnapshot,
    linked: List<FinanceRecord>,
    rates: Map<String, Long> = emptyMap(),
): GroupMoney {
    val spent = sumSpent(plan.currency.code, linked.map { it.toSpentLine() }, rates)
    val paidIds = snapshot.paidRecordIds(linked)
    val paidLines = linked.filter { it.id.value in paidIds }.map { it.toSpentLine() }
    val paid = sumSpent(plan.currency.code, paidLines, rates)
    return GroupMoney(spent.cents, spent.withoutRate, snapshot.putInCents, paid.cents)
}

/** REQ-PLN-5 R17 — one line of the shared fund: money put in, or an expense the fund paid. */
sealed interface FundRow {
    val atEpochMillis: Long

    data class PutIn(
        val entry: FundEntry,
    ) : FundRow {
        override val atEpochMillis: Long get() = entry.createdAtEpochMillis
    }

    /** [cents] is null when the expense has no rate into the plan currency. */
    data class PaidOut(
        val record: FinanceRecord,
        val cents: Long?,
    ) : FundRow {
        override val atEpochMillis: Long get() = record.recordedAtEpochMillis
    }
}

fun fundHistory(
    plan: Plan,
    snapshot: GroupSnapshot,
    linked: List<FinanceRecord>,
    rates: Map<String, Long> = emptyMap(),
): List<FundRow> {
    val converter = PlanConverter(plan.currency.code, rates)
    val paidIds = snapshot.paidRecordIds(linked)
    val paid =
        linked.filter { it.id.value in paidIds }.map {
            FundRow.PaidOut(
                it,
                converter.toPlanCents(it.toSpentLine()),
            )
        }
    return (snapshot.fund.map { FundRow.PutIn(it) } + paid).sortedByDescending { it.atEpochMillis }
}

class GroupObserver(
    private val group: PlanGroupRepository,
) {
    fun observe(planIds: List<PlanId>): Flow<Map<PlanId, GroupSnapshot>> {
        if (planIds.isEmpty()) return flowOf(emptyMap())
        val perPlan =
            planIds.map { id ->
                combine(group.observePeople(id), group.observeFund(id), group.observeFundPayments(id)) { p, f, s ->
                    GroupSnapshot(id, p, f, s)
                }
            }
        return combine(perPlan) { rows -> rows.associateBy { it.planId } }
    }
}
