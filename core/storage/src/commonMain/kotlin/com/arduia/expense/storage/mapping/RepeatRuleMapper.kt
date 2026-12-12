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

internal fun RepeatRuleRow.toDomain(): RepeatRule =
    RepeatRule(
        id = RepeatRuleId(id),
        sourceRecordId = source_record_id?.let(::RecordId),
        money = Money(Amount(amount_cents), CurrencyCode(currency_code)),
        categoryId = CategoryId(category_id),
        note = note,
        frequency = frequency.toRepeatFrequencyFromCode(),
        anchorDay = anchor_day.toInt(),
        anchorMonth = anchor_month?.toInt(),
        nextDueEpochDay = next_due_epoch_day,
        isActive = is_active != 0L,
        updatedAtEpochMillis = updated_at,
    )

internal fun Long.toRepeatFrequencyFromCode(): RepeatFrequency =
    when (this) {
        1L -> RepeatFrequency.MONTHLY
        2L -> RepeatFrequency.YEARLY
        else -> error("Unknown RepeatFrequency code: $this")
    }

internal fun RepeatFrequency.toCode(): Long =
    when (this) {
        RepeatFrequency.MONTHLY -> 1L
        RepeatFrequency.YEARLY -> 2L
    }
