package com.arduia.expense.storage.repository

import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.keepingTaxOf
import com.arduia.expense.domain.toCode
import com.arduia.expense.domain.withUsableTax
import com.arduia.expense.storage.db.ProExpenseDatabase

/** The one way an expense is written. Call it inside a transaction: it also releases stale item links. */
internal fun ProExpenseDatabase.writeRecord(record: FinanceRecord) {
    val tax = record.withUsableTax().tax
    val sameCurrency = record.money.currency == record.homeCurrencyMoney.currency
    val toPlan = record.link as? RecordLink.ToPlan
    val planId = toPlan?.planId?.value
    val loanId = (record.link as? RecordLink.ToLoan)?.loanId?.value
    val splitId = (record.link as? RecordLink.ToSharedCost)?.sharedCostId?.value
    // An import can bring an expense before the category, plan, loan or split it belongs to.
    categoryQueries.expectCategory(record.categoryId.value)
    planId?.let(planQueries::expectPlan)
    if (loanId != null) {
        People(this).me()
        recordQueries.expectLoan(loanId)
    }
    splitId?.let(recordQueries::expectSplit)
    recordQueries.upsertRecord(
        id = record.id.value,
        type = record.type.toCode(),
        amount_cents = record.money.amount.valueInCents,
        currency_code = record.money.currency.code,
        home_amount_cents = if (sameCurrency) null else record.homeCurrencyMoney.amount.valueInCents,
        home_currency_code = if (sameCurrency) null else record.homeCurrencyMoney.currency.code,
        category_id = record.categoryId.value,
        plan_id = planId,
        plan_only = if (toPlan?.personal == false) 1L else 0L,
        loan_id = loanId,
        split_id = splitId,
        wallet_id = record.walletId?.value?.toLong(),
        tax_cents = tax?.amount?.valueInCents,
        tax_basis_points = tax?.percent?.basisPoints?.toLong(),
        recorded_at = record.recordedAtEpochMillis,
        note = record.note,
    )
    if (planId == null) {
        planQueries.releaseItemLinks(record.id.value)
    } else {
        planQueries.releaseItemLinksOutsidePlan(record.id.value, planId)
    }
}

/**
 * Writes a record rebuilt from its shared bill or loan. Those know nothing about a tax the user entered
 * on the expense, so it is carried over (REQ-LOG-2 R10).
 */
internal suspend fun FinanceRecordRepository.upsertKeepingTax(record: FinanceRecord): Result<Unit> {
    val previous = (getById(record.id) as? Result.Success)?.data
    return upsert(record.keepingTaxOf(previous))
}
