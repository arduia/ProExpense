package com.arduia.expense.feature.plan

import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.byCurrency
import com.arduia.expense.feature.plan.ui.events.ItemCategories
import com.arduia.expense.feature.plan.ui.events.ItemConfirmUi
import com.arduia.expense.shared.CurrencyCatalog
import com.arduia.expense.ui.design.AmountInput
import kotlinx.coroutines.CoroutineScope
import org.koin.compose.koinInject

@Composable
internal fun rememberItemConfirmHolder(scope: CoroutineScope): ItemConfirmHolder {
    val confirmItem: ConfirmItemBought = koinInject()
    return rememberSaveable(saver = itemConfirmSaver(confirmItem, scope)) { ItemConfirmHolder(confirmItem, scope) }
}

/** Keeps an open popup over a rotation. A save cut off by it is asked for again unless the item is ticked by then. */
internal fun itemConfirmSaver(
    confirmItem: ConfirmItemBought,
    scope: CoroutineScope,
): Saver<ItemConfirmHolder, Any> =
    listSaver(
        save = { holder ->
            holder.state.value
                ?.let {
                    listOf(
                        it.planId,
                        it.itemId,
                        it.title,
                        it.fixedCents,
                        it.categoryId,
                        it.saveExpense,
                        it.amountRaw,
                        it.needsRate,
                    )
                }.orEmpty()
        },
        restore = { v ->
            val restored =
                v.takeIf { it.isNotEmpty() }?.let {
                    ItemConfirmState(
                        planId = v[0] as String,
                        itemId = v[1] as String,
                        title = v[2] as String,
                        fixedCents = v[3] as Long?,
                        categoryId = v[4] as String?,
                        saveExpense = v[5] as Boolean,
                        amountRaw = v[6] as String,
                        needsRate = v[7] as Boolean,
                    )
                }
            ItemConfirmHolder(confirmItem, scope, restored)
        },
    )

internal fun PlanDetail.confirmPage(homeCurrency: CurrencyCode): ItemConfirmPage =
    ItemConfirmPage(
        planId = plan.id,
        items = items,
        readOnly = plan.isReadOnly,
        needsRate = needsHomeRate(plan.currency, homeCurrency, rates.byCurrency()),
    )

internal fun ItemConfirmState.toUi(
    currencyCode: String,
    categories: ItemCategories,
): ItemConfirmUi {
    val category = categories.resolve(categoryId)
    return ItemConfirmUi(
        title = title,
        amountLabel = fixedCents?.let { AmountInput.formatMoney(it, CurrencyCatalog.symbolFor(currencyCode)) },
        categoryId = category,
        categoryName = categories.nameOf(category),
        saveExpense = saveExpense,
        amountRaw = amountRaw,
        currencyCode = currencyCode,
        needsRate = needsRate,
        saving = saving,
        failed = failed,
        canConfirm = canConfirm,
    )
}
