package com.arduia.expense.domain

enum class RepeatFrequency {
    MONTHLY,
    YEARLY,
}

/**
 * A bill that comes back every month or year (REQ-PRD-1 R4). Its fields are copied from the entry it
 * was set on, so the Due card can prefill a new entry; nothing is logged until the user taps Log.
 */
data class RepeatRule(
    val id: RepeatRuleId,
    val sourceRecordId: RecordId?,
    val money: Money,
    val categoryId: CategoryId,
    val note: String?,
    val frequency: RepeatFrequency,
    val anchorDay: Int,
    val anchorMonth: Int?,
    val nextDueEpochDay: Long,
    val isActive: Boolean = true,
    val updatedAtEpochMillis: Long = 0L,
) {
    init {
        require(anchorDay in 1..MAX_DAY) { "anchorDay must be 1..$MAX_DAY" }
        if (frequency == RepeatFrequency.YEARLY) {
            require(anchorMonth != null && anchorMonth in 1..MONTHS) { "Yearly rule needs anchorMonth 1..$MONTHS" }
        }
        note?.let {
            require(it.length <= FinanceRecord.MAX_NOTE_LENGTH) { "Note too long" }
        }
    }

    private companion object {
        const val MAX_DAY = 31
        const val MONTHS = 12
    }
}

/** One due bill on the Home Due card: the rule's current due date, overdue when before today. */
data class DueItem(
    val rule: RepeatRule,
    val dueEpochDay: Long,
    val overdue: Boolean,
)

object DueItems {
    /** Active rules due by the end of [todayEpochDay], oldest first (R5); one item per rule (TD Q2). */
    fun from(
        rules: List<RepeatRule>,
        todayEpochDay: Long,
    ): List<DueItem> =
        rules
            .asSequence()
            .filter { it.isActive && it.nextDueEpochDay <= todayEpochDay }
            .sortedWith(compareBy<RepeatRule> { it.nextDueEpochDay }.thenBy { it.id.value })
            .map { DueItem(it, it.nextDueEpochDay, overdue = it.nextDueEpochDay < todayEpochDay) }
            .toList()
}
