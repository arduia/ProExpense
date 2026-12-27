package com.arduia.expense.domain

/**
 * The ID of a new expense, made from where it came from, so the same source never gives a second entry
 * (REQ-SYNC-3 R16). The formulas must never change: an old and a new app would log one bill twice.
 */
object MakerSignature {
    /** [form] is random for each opened form; saving it again writes the same expense. */
    fun typed(form: String) = RecordId(ContentId.of("typed", form))

    fun bill(
        rule: RepeatRuleId,
        dueEpochDay: Long,
    ) = RecordId(ContentId.of("bill", rule.value, "$dueEpochDay"))

    fun planItem(itemId: String) = RecordId(ContentId.of("plan_item", itemId))
}
