package com.arduia.expense.feature.plan

import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ItemConfirmState(
    val planId: String,
    val itemId: String,
    val title: String = "",
    val fixedCents: Long? = null,
    /** As stored with the item; [resolveItemCategory] says where the expense goes. */
    val categoryId: String? = null,
    val saveExpense: Boolean = true,
    val amountRaw: String = "",
    val needsRate: Boolean = false,
    val saving: Boolean = false,
    val failed: Boolean = false,
) {
    val typedCents: Long? get() = Amount.parseOrNull(amountRaw)?.valueInCents?.takeIf { it > 0 }
    val canConfirm: Boolean get() = !saving && (!saveExpense || fixedCents != null || typedCents != null)
}

/** What the plan page shows now; the popup follows it so the two never disagree. */
data class ItemConfirmPage(
    val planId: PlanId,
    val items: List<PlanItem>,
    val readOnly: Boolean,
    val needsRate: Boolean,
)

/**
 * REQ-PLN-1 E14–E17 — the confirm popup. Null means closed. After a save it stays in "saving" until the page
 * shows the tick, so it never closes over an unticked row.
 */
class ItemConfirmHolder(
    private val confirmItem: ConfirmItemBought,
    private val scope: CoroutineScope,
    restored: ItemConfirmState? = null,
) {
    private val _state = MutableStateFlow(restored)
    val state: StateFlow<ItemConfirmState?> = _state.asStateFlow()

    fun open(
        page: ItemConfirmPage,
        itemId: String,
    ) {
        val item = page.items.firstOrNull { it.id == itemId }
        if (item == null || item.bought || page.readOnly || _state.value != null) return
        _state.value = ItemConfirmState(page.planId.value, item.id).showing(item, page)
    }

    /** Keeps an open popup in step with the page; closes it once the item is ticked, gone or read-only. */
    fun onPage(page: ItemConfirmPage?) =
        _state.update { current ->
            val item = page?.items?.firstOrNull { it.id == current?.itemId }
            when {
                current == null -> null
                page == null || page.readOnly || item == null || item.bought -> null
                else -> current.showing(item, page)
            }
        }

    fun setSaveExpense(on: Boolean) = edit { it.copy(saveExpense = on, failed = false) }

    fun setAmount(raw: String) = edit { it.copy(amountRaw = raw, failed = false) }

    fun dismiss() = edit { null }

    fun confirm(
        homeCurrency: CurrencyCode,
        categoryFor: (String?) -> String,
        onNeedsRate: (ItemConfirmState) -> Unit,
    ) {
        val asked = _state.value?.takeIf { it.canConfirm } ?: return
        _state.value = asked.copy(saving = true, failed = false)
        scope.launch {
            val request =
                ItemConfirmRequest(
                    planId = PlanId(asked.planId),
                    itemId = asked.itemId,
                    saveExpense = asked.saveExpense,
                    typedCents = asked.typedCents,
                    homeCurrency = homeCurrency,
                    categoryFor = categoryFor,
                )
            when (confirmItem(request)) {
                ItemConfirmResult.Ticked -> Unit
                ItemConfirmResult.NotEditable -> _state.value = null
                ItemConfirmResult.NeedsRate -> {
                    _state.value = null
                    onNeedsRate(asked)
                }
                ItemConfirmResult.InvalidAmount,
                is ItemConfirmResult.Failed,
                -> _state.update { it?.copy(saving = false, failed = true) }
            }
        }
    }

    private fun edit(change: (ItemConfirmState) -> ItemConfirmState?) =
        _state.update { current -> if (current == null || current.saving) current else change(current) }

    private fun ItemConfirmState.showing(
        item: PlanItem,
        page: ItemConfirmPage,
    ) = copy(
        title = item.title,
        fixedCents = item.fixedCents(),
        categoryId = item.categoryId,
        needsRate = page.needsRate,
    )
}
