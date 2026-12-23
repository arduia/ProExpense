package com.arduia.expense.domain

private const val CENTS_PER_UNIT = 100L

/** Unpaid repeating bills up to the end of the month (REQ-HOME-4 R10, R14). */
data class BillsToPay(
    val totalCents: Long,
    /** Bills due this month in another currency: listed for the user, never part of [totalCents]. */
    val otherCurrencyBills: Int,
) {
    companion object {
        /** Every unpaid due date up to and including [monthEndEpochDay] counts, late ones included. */
        fun of(
            rules: List<RepeatRule>,
            monthEndEpochDay: Long,
            homeCurrency: CurrencyCode,
        ): BillsToPay {
            val due = rules.filter { it.isActive && it.nextDueEpochDay <= monthEndEpochDay }
            val (home, other) = due.partition { it.money.currency == homeCurrency }
            return BillsToPay(
                totalCents = home.sumOf { it.money.amount.valueInCents * it.dueDatesUntil(monthEndEpochDay) },
                otherCurrencyBills = other.size,
            )
        }

        private fun RepeatRule.dueDatesUntil(lastEpochDay: Long): Int =
            generateSequence(nextDueEpochDay) {
                RepeatSchedule.nextAfter(frequency, anchorDay, anchorMonth, it)
            }.takeWhile { it <= lastEpochDay }.count()
    }
}

/** What Home says about the month's budget (REQ-HOME-4 R11, R12). Exactly one applies. */
sealed interface SafeToSpend {
    data class Over(
        val overCents: Long,
    ) : SafeToSpend

    /** Bills are more than what is left of the budget. */
    data class BillsShort(
        val shortCents: Long,
    ) : SafeToSpend

    data class LastDay(
        val leftCents: Long,
    ) : SafeToSpend

    /** [perDayCents] is rounded down to a whole currency unit. */
    data class PerDay(
        val perDayCents: Long,
        val leftCents: Long,
        val daysLeft: Int,
    ) : SafeToSpend

    companion object {
        fun of(
            budgetCents: Long,
            spentCents: Long,
            billsCents: Long,
            daysAfterToday: Int,
        ): SafeToSpend {
            require(budgetCents > 0) { "budget must be positive" }
            val left = budgetCents - spentCents - billsCents
            return when {
                spentCents > budgetCents -> Over(spentCents - budgetCents)
                left < 0 -> BillsShort(-left)
                daysAfterToday <= 0 -> LastDay(left)
                else -> PerDay(left / daysAfterToday / CENTS_PER_UNIT * CENTS_PER_UNIT, left, daysAfterToday)
            }
        }
    }
}

/** The median day with spending, to compare today with when there is no budget (REQ-HOME-4 R15). */
object UsualDay {
    const val WINDOW_DAYS = 28
    private const val MIN_DAYS = 7

    /** [dayTotalsCents]: one total per day of the window before today. Null under seven days with spending. */
    fun of(dayTotalsCents: Collection<Long>): Long? {
        val spent = dayTotalsCents.filter { it > 0 }.sorted()
        if (spent.size < MIN_DAYS) return null
        val middle = spent.size / 2
        return if (spent.size % 2 == 1) spent[middle] else (spent[middle - 1] + spent[middle]) / 2
    }
}
