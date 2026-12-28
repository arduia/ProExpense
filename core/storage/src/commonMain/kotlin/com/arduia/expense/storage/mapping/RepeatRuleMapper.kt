package com.arduia.expense.storage.mapping

import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RepeatFrequency
import com.arduia.expense.domain.RepeatRule
import com.arduia.expense.domain.RepeatRuleId
import com.arduia.expense.storage.db.Repeat_rule as RepeatRuleRow

/** Null for a rhythm of a newer app: read as another one it would add entries on wrong days (REQ-SYNC-3 R33). */
internal fun RepeatRuleRow.toDomain(): RepeatRule? {
    return RepeatRule(
        id = RepeatRuleId(id),
        sourceRecordId = source_record_id?.let(::RecordId),
        money = Money(Amount(amount_cents), CurrencyCode(currency_code)),
        categoryId = CategoryId(category_id),
        note = note,
        frequency = frequency.toRepeatFrequencyFromCode() ?: return null,
        anchorDay = anchor_day.toInt(),
        anchorMonth = anchor_month?.toInt(),
        nextDueEpochDay = next_due_epoch_day,
        isActive = is_active != 0L,
        updatedAtEpochMillis = changed_at,
    )
}

internal fun Long.toRepeatFrequencyFromCode(): RepeatFrequency? =
    when (this) {
        1L -> RepeatFrequency.MONTHLY
        2L -> RepeatFrequency.YEARLY
        else -> null
    }

internal fun RepeatFrequency.toCode(): Long =
    when (this) {
        RepeatFrequency.MONTHLY -> 1L
        RepeatFrequency.YEARLY -> 2L
    }
