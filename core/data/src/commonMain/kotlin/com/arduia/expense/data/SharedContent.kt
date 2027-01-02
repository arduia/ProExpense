package com.arduia.expense.data

enum class SharedKind { SPLIT, GROUP }

/** Somebody in a shared cost: a name and a drawn avatar, nothing else that is saved about a friend (REQ-PRD-6 R7). */
data class SharedPerson(
    /** Stays the same in every later state of this cost. */
    val line: Long,
    val name: String,
    val avatarIndex: Int? = null,
    /** Lets a friend whose account is known find their own line; means nothing in another cost. */
    val tag: String? = null,
    /** What they put into the fund of a group. */
    val putInCents: Long = 0,
)

/** One person's part of a bill. */
data class SharedShare(
    val line: Long,
    val cents: Long,
    val paidCents: Long = 0,
) {
    val openCents: Long get() = (cents - paidCents).coerceAtLeast(0)
}

data class SharedBill(
    val title: String,
    val atEpochMillis: Long,
    val cents: Long,
    val currencyCode: String,
    /** Who paid it; null for an expense of a group, which has no shares either. */
    val payer: Long? = null,
    val shares: List<SharedShare> = emptyList(),
    val isFromFund: Boolean = false,
)

/** What is still open in the bills that did not fit. */
data class SharedDebt(
    val from: Long,
    val to: Long,
    val cents: Long,
    val currencyCode: String,
)

data class SharedFund(
    /** Null when nobody of the group holds it. */
    val holder: Long?,
    val putInCents: Long,
    val paidOutCents: Long,
)

/** A split or a group as friends see it, the same in a code and in a live file (REQ-PRD-6 R5, R7, R8). */
data class SharedContent(
    /** The same for every state of one cost, so that a newer one replaces the older. */
    val costTag: String,
    val kind: SharedKind,
    val title: String,
    val currencyCode: String,
    val atEpochMillis: Long,
    /** The first one is who shares it. */
    val people: List<SharedPerson>,
    val bills: List<SharedBill>,
    val spentCents: Long,
    val fund: SharedFund? = null,
    /** Older bills that did not fit, and what is open in them. */
    val leftOut: Int = 0,
    val leftOutDebts: List<SharedDebt> = emptyList(),
) {
    /** Everything that is open between two people, by currency; a payer does not owe themselves. */
    fun debts(): List<SharedDebt> =
        (bills.flatMap { it.debts() } + leftOutDebts)
            .groupBy { Triple(it.from, it.to, it.currencyCode) }
            .map { (key, same) -> SharedDebt(key.first, key.second, same.sumOf { it.cents }, key.third) }
            .filter { it.cents > 0 }

    private fun SharedBill.debts(): List<SharedDebt> {
        val to = payer ?: return emptyList()
        return shares.filter { it.line != to }.map { SharedDebt(it.line, to, it.openCents, currencyCode) }
    }

    /**
     * The fullest state that [fits]: the oldest bills of a group are summed up first, then names are shortened.
     * Balances are never changed. Null when not even that fits.
     */
    fun fitting(fits: (SharedContent) -> Boolean): SharedContent? {
        if (fits(this)) return this
        val candidates =
            (bills.size - 1 downTo 0)
                .asSequence()
                .takeIf { kind == SharedKind.GROUP }
                .orEmpty()
                .map(::newest)
        val smallest = if (kind == SharedKind.GROUP) newest(0) else this
        return candidates.firstOrNull(fits)
            ?: SHORT_NAMES.asSequence().map { smallest.withNamesOf(it) }.firstOrNull(fits)
    }

    private fun newest(count: Int): SharedContent {
        val sorted = bills.sortedByDescending { it.atEpochMillis }
        val rest = copy(bills = sorted.drop(count))
        return copy(
            bills = sorted.take(count),
            leftOut = leftOut + rest.bills.size,
            leftOutDebts = rest.debts(),
        )
    }

    private fun withNamesOf(length: Int) =
        copy(people = people.map { it.copy(name = CardNames.clean(it.name.take(length)).ifEmpty { "?" }) })

    private companion object {
        val SHORT_NAMES = listOf(20, 12, 6, 3)
    }
}
