package com.arduia.expense.domain

import kotlin.math.roundToInt

private const val CENTS_PER_UNIT = 100L
private const val PERCENT = 100

/** Month budget status for Home (US-HOME-5). All amounts are home-currency cents. */
data class MonthPace(
    val percentUsed: Int,
    val ringFraction: Float,
    val leftCents: Long,
    val overCents: Long,
    val isOverBudget: Boolean,
    /** Null when over budget: no safe pace is shown then. */
    val safePerDayCents: Long?,
)

sealed interface DayPace {
    data object None : DayPace

    data object OnPace : DayPace

    data class Over(
        val overCents: Long,
    ) : DayPace
}

object SpendPace {
    fun month(
        budgetCents: Long,
        spentCents: Long,
        daysRemainingAfterToday: Int,
    ): MonthPace {
        require(budgetCents > 0) { "budget must be positive" }
        val over = spentCents > budgetCents
        val left = (budgetCents - spentCents).coerceAtLeast(0)
        val safe =
            when {
                over -> null
                daysRemainingAfterToday <= 0 -> left
                else -> left / daysRemainingAfterToday / CENTS_PER_UNIT * CENTS_PER_UNIT
            }
        return MonthPace(
            percentUsed = sharePercent(spentCents, budgetCents),
            ringFraction = (spentCents.toFloat() / budgetCents).coerceIn(0f, 1f),
            leftCents = left,
            overCents = (spentCents - budgetCents).coerceAtLeast(0),
            isOverBudget = over,
            safePerDayCents = safe,
        )
    }

    fun day(
        dayTotalCents: Long,
        safePerDayCents: Long?,
    ): DayPace =
        when {
            safePerDayCents == null -> DayPace.None
            dayTotalCents > safePerDayCents -> DayPace.Over(dayTotalCents - safePerDayCents)
            else -> DayPace.OnPace
        }

    fun sharePercent(
        partCents: Long,
        totalCents: Long,
    ): Int = if (totalCents <= 0) 0 else (partCents.toDouble() * PERCENT / totalCents).roundToInt()
}
