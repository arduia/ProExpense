package com.arduia.expense.feature.logging

import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.IncludedTax
import com.arduia.expense.domain.LoanId
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.RecordType
import com.arduia.expense.shared.CurrencyCatalog
import kotlin.math.roundToLong

/** Raw, platform-agnostic form values for creating or editing an expense record. */
data class SaveExpenseInput(
    val rawAmount: String,
    val currencyCode: String,
    val categoryId: String,
    val note: String,
    val recordedAtEpochMillis: Long,
    val linkTagId: String? = null,
    val linkTagKind: TagOptionKind? = null,
    val homeCurrencyCode: String = currencyCode,
    /** Manual "1 [currencyCode] = ? [homeCurrencyCode]" rate; ignored when currencies match. */
    val exchangeRateRaw: String = "1",
    val type: RecordType = RecordType.EXPENSE,
    /** Event links only: false saves an event-only expense (REQ-PLN-1 E12). */
    val includeInExpenseList: Boolean = true,
    /** The tax entered; a percent is worked out again from the amount that is saved (REQ-LOG-2 R11). */
    val tax: IncludedTax? = null,
    val recordId: RecordId? = null,
)

sealed class SaveExpenseOutcome {
    data class Saved(
        val record: FinanceRecord,
    ) : SaveExpenseOutcome()

    object InvalidAmount : SaveExpenseOutcome()

    object InvalidExchangeRate : SaveExpenseOutcome()

    /** An exact tax above the amount paid: the user corrects it, nothing is dropped (REQ-LOG-2 R11). */
    object InvalidTax : SaveExpenseOutcome()

    data class Failed(
        val message: String,
    ) : SaveExpenseOutcome()
}

private fun SaveExpenseInput.toLink(): RecordLink =
    when (linkTagKind) {
        TagOptionKind.EVENT -> RecordLink.ToPlan(PlanId(linkTagId.orEmpty()), personal = includeInExpenseList)
        TagOptionKind.LOAN -> RecordLink.ToLoan(LoanId(linkTagId.orEmpty()))
        null -> RecordLink.None
    }

/**
 * Converts [money] into the input's home currency using the manually entered rate. Returns null
 * when the rate is missing or non-positive — caller maps that to [SaveExpenseOutcome.InvalidExchangeRate].
 */
private fun SaveExpenseInput.toHomeCurrencyMoneyOrNull(money: Money): Money? {
    if (currencyCode == homeCurrencyCode) return money
    val rate = exchangeRateRaw.trim().toDoubleOrNull() ?: return null
    if (rate <= 0.0) return null
    val cents = homeCurrencyCents(money.amount.valueInCents, rate, homeCurrencyCode) ?: return null
    return Money(Amount(cents), CurrencyCode(homeCurrencyCode))
}

/**
 * Converted home amount in cents for a manual [rate] — the value Details shows as "≈" and the
 * value saved, rounded half-up to the home currency's minor unit (REQ-LOG-1 R10). Null when the
 * result would exceed the amount cap, so the entry is rejected rather than saved at a capped value.
 */
fun homeCurrencyCents(
    amountCents: Long,
    rate: Double,
    homeCurrencyCode: String,
): Long? {
    val cents = (amountCents * rate).roundToLong()
    val step = if (CurrencyCatalog.fractionDigitsFor(homeCurrencyCode) > 0) 1L else CENTS_PER_UNIT
    val rounded = (cents + step / 2) / step * step
    return rounded.takeIf { it in 0L..Amount.MAX_VALUE_IN_CENTS }
}

private const val CENTS_PER_UNIT = 100L

/** Validates and creates a new expense record (design plan §AddExpenseViewModel). */
class LogExpenseUseCase(
    private val loggingRepository: LoggingRepository,
) {
    suspend operator fun invoke(input: SaveExpenseInput): SaveExpenseOutcome {
        val amount = Amount.parseOrNull(input.rawAmount) ?: return SaveExpenseOutcome.InvalidAmount
        val money = Money(amount, CurrencyCode(input.currencyCode))
        val homeCurrencyMoney =
            input.toHomeCurrencyMoneyOrNull(money)
                ?: return SaveExpenseOutcome.InvalidExchangeRate
        if (input.tax.isAbove(money, input.type)) return SaveExpenseOutcome.InvalidTax
        val recordInput =
            LogRecordInput(
                money = money,
                homeCurrencyMoney = homeCurrencyMoney,
                categoryId = CategoryId(input.categoryId),
                type = input.type,
                note = input.note.ifBlank { null },
                recordedAtEpochMillis = input.recordedAtEpochMillis,
                link = input.toLink(),
                tax = input.tax.takeIf { input.type == RecordType.EXPENSE }?.fitTo(money),
                id = input.recordId,
            )
        return when (val result = loggingRepository.createRecord(recordInput)) {
            is Result.Success -> SaveExpenseOutcome.Saved(result.data)
            is Result.Error -> SaveExpenseOutcome.Failed(result.message)
        }
    }
}

/** Validates and applies edits to an existing expense record. */
class UpdateExpenseUseCase(
    private val financeRecordRepository: FinanceRecordRepository,
) {
    suspend operator fun invoke(
        existing: FinanceRecord,
        input: SaveExpenseInput,
    ): SaveExpenseOutcome {
        val amount = Amount.parseOrNull(input.rawAmount) ?: return SaveExpenseOutcome.InvalidAmount
        val money = Money(amount, CurrencyCode(input.currencyCode))
        val homeCurrencyMoney =
            input.toHomeCurrencyMoneyOrNull(money)
                ?: return SaveExpenseOutcome.InvalidExchangeRate
        if (input.tax.isAbove(money, input.type)) return SaveExpenseOutcome.InvalidTax
        // Preserves a pre-existing shared-cost link when the user leaves the tag untouched, since
        // the tag picker only surfaces events and loans.
        val link =
            if (input.linkTagKind == null && existing.link is RecordLink.ToSharedCost) {
                existing.link
            } else {
                input.toLink()
            }
        val updated =
            existing.copy(
                money = money,
                homeCurrencyMoney = homeCurrencyMoney,
                categoryId = CategoryId(input.categoryId),
                type = input.type,
                note = input.note.ifBlank { null },
                recordedAtEpochMillis = input.recordedAtEpochMillis,
                link = link,
                tax = input.tax.takeIf { input.type == RecordType.EXPENSE }?.fitTo(money),
            )
        return when (val result = financeRecordRepository.upsert(updated)) {
            is Result.Success -> SaveExpenseOutcome.Saved(updated)
            is Result.Error -> SaveExpenseOutcome.Failed(result.message)
        }
    }
}

/** Loads an existing record for the edit flow. */
class LoadExpenseForEditUseCase(
    private val financeRecordRepository: FinanceRecordRepository,
) {
    suspend operator fun invoke(recordId: String): FinanceRecord? {
        val result =
            financeRecordRepository.getById(
                com.arduia.expense.domain
                    .RecordId(recordId),
            )
        return (result as? Result.Success)?.data
    }
}
