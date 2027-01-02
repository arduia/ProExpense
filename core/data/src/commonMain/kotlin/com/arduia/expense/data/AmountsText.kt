package com.arduia.expense.data

/** [DataAmounts] as one line of text: what was added to an account, or was there when it was left. */
object AmountsText {
    private const val TRIPS = "trips"
    private const val GROUPS = "groups"
    private const val PAYBACKS = "paybacks"
    private const val FRIENDS = "friends"
    private const val CATEGORIES = "categories"
    private const val FIRST = "first"
    private const val LAST = "last"

    fun write(amounts: DataAmounts): String {
        val counts =
            amounts.kinds.map { (kind, count) -> kind.name to count } +
                listOf(
                    TRIPS to amounts.trips,
                    GROUPS to amounts.groups,
                    PAYBACKS to amounts.paybacks,
                    FRIENDS to amounts.friends,
                    CATEGORIES to amounts.categories,
                )
        val times = listOf(FIRST to amounts.firstExpenseAt, LAST to amounts.lastExpenseAt)
        return (counts.filter { it.second != 0 } + times.filter { it.second != null })
            .joinToString(",") { (name, value) -> "$name=$value" }
    }

    /** What a later version may have written besides is left out. */
    fun read(text: String): DataAmounts {
        val values =
            text
                .split(",")
                .mapNotNull { part ->
                    part.substringAfter("=").toLongOrNull()?.let { part.substringBefore("=") to it }
                }.toMap()

        fun count(name: String) = (values[name] ?: 0L).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
        return DataAmounts(
            kinds = DataKind.entries.associateWith { count(it.name) }.filterValues { it > 0 },
            trips = count(TRIPS),
            groups = count(GROUPS),
            paybacks = count(PAYBACKS),
            firstExpenseAt = values[FIRST],
            lastExpenseAt = values[LAST],
            friends = count(FRIENDS),
            categories = count(CATEGORIES),
        )
    }
}

/** What came after [before]. Something that was removed since does not count against it. */
fun DataAmounts.since(before: DataAmounts): DataAmounts {
    fun left(amount: (DataAmounts) -> Int) = (amount(this) - amount(before)).coerceAtLeast(0)
    return DataAmounts(
        kinds = DataKind.entries.associateWith { kind -> left { it[kind] } }.filterValues { it > 0 },
        trips = left { it.trips },
        groups = left { it.groups },
        paybacks = left { it.paybacks },
        firstExpenseAt = firstExpenseAt,
        lastExpenseAt = lastExpenseAt,
        friends = left { it.friends },
        categories = left { it.categories },
    )
}
