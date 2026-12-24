package com.arduia.expense.feature.plan

import com.arduia.expense.data.PlanItemRepository
import com.arduia.expense.data.PlanRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanItem
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.byCurrency
import com.arduia.expense.shared.CurrencyCatalog
import kotlinx.coroutines.flow.first

private const val RATE_ONE = 1_000_000L
private const val WHOLE_UNIT = 100L

data class ItemConfirmRequest(
    val planId: PlanId,
    val itemId: String,
    val saveExpense: Boolean,
    /** Used only while the item has no cost of its own (REQ-PLN-1 E15). */
    val typedCents: Long?,
    val homeCurrency: CurrencyCode,
    /** The category an item's expense goes to, given the one stored with the item (E19). */
    val categoryFor: (String?) -> String,
)

sealed class ItemConfirmResult {
    data object Ticked : ItemConfirmResult()

    data object NeedsRate : ItemConfirmResult()

    data object InvalidAmount : ItemConfirmResult()

    data object NotEditable : ItemConfirmResult()

    data class Failed(
        val message: String,
    ) : ItemConfirmResult()
}

/** REQ-PLN-1 E14–E17 — ticks an item for good and, when asked, saves the expense that paid for it. */
class ConfirmItemBought(
    private val plans: PlanRepository,
    private val items: PlanItemRepository,
    private val newRecordId: () -> String,
    private val now: () -> Long,
) {
    suspend operator fun invoke(request: ItemConfirmRequest): ItemConfirmResult {
        val plan = (plans.getById(request.planId) as? Result.Success)?.data
        val item = items.observe(request.planId).first().firstOrNull { it.id == request.itemId }
        return when {
            plan == null || plan.isReadOnly || item == null -> ItemConfirmResult.NotEditable
            item.bought -> ItemConfirmResult.Ticked
            request.saveExpense -> saveExpense(plan, item, request)
            else -> write(item, null)
        }
    }

    private suspend fun saveExpense(
        plan: Plan,
        item: PlanItem,
        request: ItemConfirmRequest,
    ): ItemConfirmResult {
        val cents = item.fixedCents() ?: request.typedCents ?: 0L
        if (cents !in 1..MAX_AMOUNT_CENTS) return ItemConfirmResult.InvalidAmount
        val rates = (plans.getRates(plan.id) as? Result.Success)?.data.orEmpty().byCurrency()
        if (needsHomeRate(plan.currency, request.homeCurrency, rates)) return ItemConfirmResult.NeedsRate
        val home =
            planToHomeCents(cents, plan.currency, request.homeCurrency, rates)
                ?: return ItemConfirmResult.InvalidAmount
        return write(
            item,
            FinanceRecord(
                id = RecordId(newRecordId()),
                money = Money(Amount(cents), plan.currency),
                homeCurrencyMoney = Money(Amount(home), request.homeCurrency),
                categoryId = CategoryId(request.categoryFor(item.categoryId)),
                type = RecordType.EXPENSE,
                note = item.title,
                recordedAtEpochMillis = now(),
                link = RecordLink.ToPlan(plan.id),
            ),
        )
    }

    private suspend fun write(
        item: PlanItem,
        record: FinanceRecord?,
    ): ItemConfirmResult =
        when (val result = items.confirmBought(item.id, record)) {
            is Result.Success -> ItemConfirmResult.Ticked
            is Result.Error -> ItemConfirmResult.Failed(result.message)
        }
}

/** The amount an expense for this item always has; null while the person still has to type it. */
fun PlanItem.fixedCents(): Long? = expectedCents?.takeIf { it > 0 }

fun needsHomeRate(
    planCurrency: CurrencyCode,
    homeCurrency: CurrencyCode,
    rates: Map<String, Long>,
): Boolean = planCurrency != homeCurrency && (rates[homeCurrency.code] ?: 0L) <= 0L

/**
 * A plan rate says "1 home = rate plan", so home money is the plan amount divided by it, rounded half up
 * to the home currency's minor unit. Null without a rate or above the largest amount the app holds.
 */
fun planToHomeCents(
    planCents: Long,
    planCurrency: CurrencyCode,
    homeCurrency: CurrencyCode,
    rates: Map<String, Long>,
): Long? {
    if (planCurrency == homeCurrency) return planCents
    val rate = rates[homeCurrency.code]?.takeIf { it > 0 } ?: return null
    val step = if (CurrencyCatalog.fractionDigitsFor(homeCurrency.code) > 0) 1L else WHOLE_UNIT
    val divisor = rate * step
    val home = (planCents * RATE_ONE + divisor / 2) / divisor * step
    return home.takeIf { it <= MAX_AMOUNT_CENTS }
}

/** REQ-PLN-1 E19 — the item's category while it is still an expense category, else the default one. */
fun resolveItemCategory(
    stored: String?,
    expenseCategoryIds: List<String>,
    defaultCategoryId: String,
): String =
    when {
        // Not loaded yet: keep what the item says rather than moving it to the default.
        stored != null && (expenseCategoryIds.isEmpty() || stored in expenseCategoryIds) -> stored
        defaultCategoryId in expenseCategoryIds -> defaultCategoryId
        else -> expenseCategoryIds.firstOrNull() ?: defaultCategoryId
    }
