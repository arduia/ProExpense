package com.arduia.expense.storage.mapping

import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.IncludedTax
import com.arduia.expense.domain.LoanId
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordKindFilter
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.SharedCostId
import com.arduia.expense.domain.TaxPercent
import com.arduia.expense.domain.WalletId
import com.arduia.expense.domain.withUsableTax
import com.arduia.expense.storage.db.Record_row as FinanceRecordRow

/**
 * Row tag columns encode the polymorphic [RecordLink]. Kept as constants so read and write stay in
 * sync — a typo here would silently orphan links. A loan is stored as "DEBT", its name in databases,
 * backups and Drive copies made before it was called a loan.
 */
internal object RecordLinkTag {
    const val PLAN = "PLAN"
    const val PLAN_ONLY = "PLAN_ONLY"
    const val LOAN = "DEBT"
    const val SHARED_COST = "SHARED_COST"
}

internal fun FinanceRecordRow.toDomain(): FinanceRecord =
    FinanceRecord(
        id = RecordId(id),
        money = Money(Amount(amount_cents), CurrencyCode(currency_code)),
        homeCurrencyMoney =
            Money(
                Amount(home_amount_cents ?: amount_cents),
                CurrencyCode(home_currency_code ?: currency_code),
            ),
        categoryId = CategoryId(category_id),
        type = type.toRecordTypeFromCode(),
        note = note,
        recordedAtEpochMillis = recorded_at,
        link = toRecordLink(tag_type, tag_id),
        walletId = wallet_id?.let { WalletId(it.toInt()) },
        tax = toIncludedTax(tax_cents, tax_basis_points),
    ).withUsableTax()

/** An unusable tax reads as none: the expense matters more than its tax. */
internal fun toIncludedTax(
    cents: Long?,
    basisPoints: Long?,
): IncludedTax? =
    cents
        ?.takeIf { it in 1..Amount.MAX_VALUE_IN_CENTS }
        ?.let { IncludedTax(Amount(it), TaxPercent.ofOrNull(basisPoints)) }

internal fun toRecordLink(
    tagType: String?,
    tagId: String?,
): RecordLink =
    when (tagType) {
        null -> RecordLink.None
        RecordLinkTag.PLAN -> RecordLink.ToPlan(PlanId(requireTagId(tagId, tagType)))
        RecordLinkTag.PLAN_ONLY -> RecordLink.ToPlan(PlanId(requireTagId(tagId, tagType)), personal = false)
        RecordLinkTag.LOAN -> RecordLink.ToLoan(LoanId(requireTagId(tagId, tagType)))
        RecordLinkTag.SHARED_COST -> RecordLink.ToSharedCost(SharedCostId(requireTagId(tagId, tagType)))
        else -> error("Unknown tag_type: $tagType")
    }

/** The kind as `Record.sq` compares it. */
internal fun RecordKindFilter.storedKind(): String = if (this == RecordKindFilter.LOAN) RecordLinkTag.LOAN else name

private fun requireTagId(
    tagId: String?,
    tagType: String,
): String = requireNotNull(tagId) { "tag_id must be present when tag_type is $tagType" }

/**
 * Enum codec for RecordType — explicit stable codes (EXPENSE=0, INCOME=1).
 * Never use Kotlin .ordinal as that changes when enum members are reordered.
 */
internal fun Long.toRecordTypeFromCode(): RecordType =
    when (this) {
        0L -> RecordType.EXPENSE
        1L -> RecordType.INCOME
        // Of a newer app: neither spending nor income, so it is left out until this app knows it (REQ-SYNC-3 R33).
        else -> error("Unknown RecordType code: $this")
    }

internal fun RecordType.toCode(): Long =
    when (this) {
        RecordType.EXPENSE -> 0L
        RecordType.INCOME -> 1L
    }
