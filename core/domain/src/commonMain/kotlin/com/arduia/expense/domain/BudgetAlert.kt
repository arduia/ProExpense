package com.arduia.expense.domain

/** Home budget banner level (REQ-PRD-1 R21): nothing below 80%, a warning from 80%, "used up" from 100%. */
enum class BudgetAlert {
    NONE,
    WARNING,
    USED_UP,
    ;

    companion object {
        private const val WARNING_PERCENT = 80L
        private const val FULL_PERCENT = 100L

        fun from(
            spentCents: Long,
            budgetCents: Long?,
        ): BudgetAlert {
            if (budgetCents == null || budgetCents <= 0L) return NONE
            val percent = spentCents.coerceAtLeast(0L) * FULL_PERCENT / budgetCents
            return when {
                percent >= FULL_PERCENT -> USED_UP
                percent >= WARNING_PERCENT -> WARNING
                else -> NONE
            }
        }

        /** Whole percent used, for the banner text; 0 when no budget is set. */
        fun percentUsed(
            spentCents: Long,
            budgetCents: Long?,
        ): Int =
            if (budgetCents == null || budgetCents <= 0L) {
                0
            } else {
                (spentCents.coerceAtLeast(0L) * FULL_PERCENT / budgetCents).toInt()
            }
    }
}
