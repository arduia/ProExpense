package com.arduia.expense.feature.plan

/** Who paid a shared expense: the fund (held by [GroupInput.fundHolder]) or one person. */
sealed interface Payer {
    data object Fund : Payer

    data class Person(
        val key: String,
    ) : Payer
}

data class GroupCost(
    val totalCents: Long,
    val paidBy: Payer,
    val shares: Map<String, Long>,
)

data class PairMoney(
    val fromKey: String,
    val toKey: String,
    val cents: Long,
)

data class GroupInput(
    val meKey: String,
    val fundHolder: String,
    val costs: List<GroupCost>,
    val fundEntries: List<PairMoney>,
    val settlements: List<PairMoney>,
)

data class GroupBalances(
    val myShareCents: Long,
    val groupTotalCents: Long,
    val fundInCents: Long,
    val fundPaidCents: Long,
    val owes: List<PairMoney>,
) {
    val fundLeftCents: Long get() = fundInCents - fundPaidCents
    val allSettled: Boolean get() = owes.isEmpty()
}

/** G3 — equal split with the remainder cents going to the first people, in order. */
fun splitEqual(
    totalCents: Long,
    keys: List<String>,
): Map<String, Long> {
    require(keys.isNotEmpty())
    val base = totalCents / keys.size
    val rem = (totalCents % keys.size).toInt()
    return keys.mapIndexed { i, k -> k to base + if (i < rem) 1 else 0 }.toMap()
}

/** G5–G7 — nets every money movement between two people; a settlement removes what a pair owed. */
fun computeGroupBalances(input: GroupInput): GroupBalances {
    val owed = mutableMapOf<Pair<String, String>, Long>()

    fun add(
        debtor: String,
        creditor: String,
        cents: Long,
    ) {
        if (debtor == creditor || cents == 0L) return
        val key = debtor to creditor
        owed[key] = (owed[key] ?: 0L) + cents
    }
    input.costs.forEach { c ->
        val payer = (c.paidBy as? Payer.Person)?.key ?: input.fundHolder
        c.shares.forEach { (who, cents) -> add(who, payer, cents) }
    }
    input.fundEntries.forEach { add(input.fundHolder, it.fromKey, it.cents) }
    input.settlements.forEach { add(it.toKey, it.fromKey, it.cents) }

    val people =
        owed.keys
            .flatMap { listOf(it.first, it.second) }
            .distinct()
            .sorted()
    val pairs = mutableListOf<PairMoney>()
    for (i in people.indices) {
        for (j in i + 1 until people.size) {
            val a = people[i]
            val b = people[j]
            val net = (owed[a to b] ?: 0L) - (owed[b to a] ?: 0L)
            if (net > 0) {
                pairs += PairMoney(a, b, net)
            } else if (net < 0) {
                pairs += PairMoney(b, a, -net)
            }
        }
    }
    return GroupBalances(
        myShareCents = input.costs.sumOf { it.shares[input.meKey] ?: 0L },
        groupTotalCents = input.costs.sumOf { it.totalCents },
        fundInCents = input.fundEntries.sumOf { it.cents },
        fundPaidCents = input.costs.filter { it.paidBy is Payer.Fund }.sumOf { it.totalCents },
        owes = pairs,
    )
}
