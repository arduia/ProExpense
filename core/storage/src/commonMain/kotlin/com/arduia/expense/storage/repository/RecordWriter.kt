package com.arduia.expense.storage.repository

import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.RecordIntegrityVerifier
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.toCode
import com.arduia.expense.shared.currentEpochMillis
import com.arduia.expense.storage.db.FinanceRecordQueries
import com.arduia.expense.storage.mapping.tagId
import com.arduia.expense.storage.mapping.tagType

/** The one way an expense is written. Call it inside a transaction: it also releases stale item links. */
internal fun FinanceRecordQueries.writeRecord(
    record: FinanceRecord,
    integrityVerifier: RecordIntegrityVerifier,
    updatedAt: Long = currentEpochMillis(),
) {
    // Always (re)stamp so the persisted checksum matches the persisted content.
    val checksum = integrityVerifier.checksumFor(record)
    val sameCurrency = record.money.currency == record.homeCurrencyMoney.currency
    insertRecord(
        id = record.id.value,
        amount_cents = record.money.amount.valueInCents,
        currency_code = record.money.currency.code,
        home_amount_cents = if (sameCurrency) null else record.homeCurrencyMoney.amount.valueInCents,
        category_id = record.categoryId.value,
        type = record.type.toCode(),
        note = record.note,
        recorded_at = record.recordedAtEpochMillis,
        updated_at = updatedAt,
        tag_type = record.link.tagType(),
        tag_id = record.link.tagId(),
        integrity_algo = checksum.algorithm,
        integrity_hash = checksum.value,
        home_currency_code = if (sameCurrency) null else record.homeCurrencyMoney.currency.code,
        wallet_id = record.walletId?.value?.toLong(),
    )
    val planId = (record.link as? RecordLink.ToPlan)?.planId?.value
    if (planId == null) {
        releaseItemLinks(record.id.value)
    } else {
        releaseItemLinksOutsidePlan(record.id.value, planId)
    }
}
