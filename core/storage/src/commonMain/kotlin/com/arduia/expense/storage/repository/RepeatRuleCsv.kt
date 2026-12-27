package com.arduia.expense.storage.repository

import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RepeatFrequency
import com.arduia.expense.domain.RepeatRule
import com.arduia.expense.domain.RepeatRuleId

/** `repeat_rules.csv` in a backup. */
internal object RepeatRuleCsv {
    private val columns =
        listOf(
            "id",
            "source_record_id",
            "amount_cents",
            "currency_code",
            "category_id",
            "note",
            "frequency",
            "anchor_day",
            "anchor_month",
            "next_due_epoch_day",
            "active",
        )

    fun toCsv(rules: List<RepeatRule>): String =
        csvOf(
            columns,
            rules.map {
                listOf(
                    it.id.value,
                    it.sourceRecordId?.value,
                    it.money.amount.valueInCents,
                    it.money.currency.code,
                    it.categoryId.value,
                    it.note,
                    it.frequency.name,
                    it.anchorDay,
                    it.anchorMonth,
                    it.nextDueEpochDay,
                    it.isActive,
                )
            },
        )

    fun parse(content: String): ParsedRows<RepeatRule> =
        parseRows(content) { row ->
            RepeatRule(
                id = RepeatRuleId(row.getValue("id")),
                sourceRecordId = row["source_record_id"]?.ifEmpty { null }?.let(::RecordId),
                money =
                    Money(Amount(row.getValue("amount_cents").toLong()), CurrencyCode(row.getValue("currency_code"))),
                categoryId = CategoryId(row.getValue("category_id")),
                note = row["note"]?.ifEmpty { null },
                frequency = RepeatFrequency.valueOf(row.getValue("frequency")),
                anchorDay = row.getValue("anchor_day").toInt(),
                anchorMonth = row["anchor_month"]?.toIntOrNull(),
                nextDueEpochDay = row.getValue("next_due_epoch_day").toLong(),
                isActive = row["active"].toBoolean(),
            )
        }
}
