package com.arduia.expense.feature.plan

import com.arduia.expense.data.PlanItemRepository
import com.arduia.expense.data.PlanRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.ItemPriority
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanItem
import kotlinx.coroutines.flow.Flow

const val MAX_PLAN_ITEMS = 50
const val MAX_ITEM_TITLE = 40

enum class ItemInputError { TITLE_EMPTY, TITLE_TOO_LONG, COST_OUT_OF_RANGE, TOO_MANY_ITEMS }

sealed interface ItemSaveResult {
    data class Saved(
        val item: PlanItem,
    ) : ItemSaveResult

    data class Invalid(
        val error: ItemInputError,
    ) : ItemSaveResult

    data object NotEditable : ItemSaveResult

    data class Failed(
        val message: String,
    ) : ItemSaveResult
}

data class ItemsOverview(
    val mustHavePlannedCents: Long,
    val niceToHavePlannedCents: Long,
    val mustHaveOverLimitCents: Long,
    val niceToHaveOverLimitCents: Long,
    val allMustHavesBought: Boolean,
)

/** E4/E6 — notes only, nothing is blocked; costs are expectations, never Spent. */
fun summarizeItems(
    items: List<PlanItem>,
    limitCents: Long?,
): ItemsOverview {
    val must = items.filter { it.priority == ItemPriority.MUST_HAVE }
    val nice = items.filter { it.priority == ItemPriority.NICE_TO_HAVE }
    val mustSum = must.sumOf { it.expectedCents ?: 0L }
    val niceSum = nice.sumOf { it.expectedCents ?: 0L }
    val mustOver = limitCents?.let { (mustSum - it).coerceAtLeast(0) } ?: 0L
    val niceOver = if (limitCents != null && mustOver == 0L) (mustSum + niceSum - limitCents).coerceAtLeast(0) else 0L
    return ItemsOverview(mustSum, niceSum, mustOver, niceOver, must.isNotEmpty() && must.all { it.bought })
}

fun validateItemInput(
    title: String,
    expectedCents: Long?,
    currentCount: Int,
    isNew: Boolean,
): ItemInputError? =
    when {
        title.trim().isEmpty() -> ItemInputError.TITLE_EMPTY
        title.trim().length > MAX_ITEM_TITLE -> ItemInputError.TITLE_TOO_LONG
        expectedCents != null && expectedCents !in 0..MAX_AMOUNT_CENTS -> ItemInputError.COST_OUT_OF_RANGE
        isNew && currentCount >= MAX_PLAN_ITEMS -> ItemInputError.TOO_MANY_ITEMS
        else -> null
    }

class PlanItemUseCases(
    private val plans: PlanRepository,
    private val items: PlanItemRepository,
    private val newId: () -> String,
) {
    fun observeAll(): Flow<List<PlanItem>> = items.observeAll()

    private suspend fun editable(planId: PlanId): Boolean =
        ((plans.getById(planId) as? Result.Success)?.data)?.let { !it.isReadOnly } ?: false

    suspend fun add(
        planId: PlanId,
        current: List<PlanItem>,
        title: String,
        expectedCents: Long?,
        priority: ItemPriority,
        bought: Boolean = false,
        categoryId: String? = null,
    ): ItemSaveResult {
        if (!editable(planId)) return ItemSaveResult.NotEditable
        validateItemInput(title, expectedCents, current.size, isNew = true)?.let { return ItemSaveResult.Invalid(it) }
        val item =
            PlanItem(
                newId(),
                planId,
                title.trim(),
                priority,
                expectedCents,
                bought = bought,
                position =
                    (current.maxOfOrNull { it.position } ?: -1) + 1,
                categoryId = categoryId,
            )
        return persist(item)
    }

    suspend fun edit(
        item: PlanItem,
        title: String,
        expectedCents: Long?,
        priority: ItemPriority,
        bought: Boolean = item.bought,
        categoryId: String? = item.categoryId,
    ): ItemSaveResult {
        if (!editable(item.planId)) return ItemSaveResult.NotEditable
        validateItemInput(title, expectedCents, 0, isNew = false)?.let { return ItemSaveResult.Invalid(it) }
        val updated =
            item.copy(
                title = title.trim(),
                expectedCents = expectedCents,
                priority = priority,
                bought = bought,
                categoryId = categoryId,
            )
        return persist(updated)
    }

    /** E5 — a tick records nothing and never changes Spent. */
    suspend fun setBought(
        item: PlanItem,
        bought: Boolean,
    ): ItemSaveResult = if (!editable(item.planId)) ItemSaveResult.NotEditable else persist(item.copy(bought = bought))

    suspend fun linkRecord(
        item: PlanItem,
        recordId: String,
    ): ItemSaveResult =
        if (!editable(item.planId)) {
            ItemSaveResult.NotEditable
        } else {
            persist(item.copy(linkedRecordId = recordId, bought = true))
        }

    suspend fun delete(item: PlanItem): ItemSaveResult {
        if (!editable(item.planId)) return ItemSaveResult.NotEditable
        return when (val r = items.delete(item.id)) {
            is Result.Success -> ItemSaveResult.Saved(item)
            is Result.Error -> ItemSaveResult.Failed(r.message)
        }
    }

    /**
     * PC14 — drag to sort: the group's items take the group's own positions in [orderedIds] order,
     * so the other priority group keeps its places. Unknown ids are ignored.
     */
    suspend fun reorder(
        all: List<PlanItem>,
        orderedIds: List<String>,
    ): ItemSaveResult {
        val first = all.firstOrNull { it.id == orderedIds.firstOrNull() }
        return when {
            first == null -> ItemSaveResult.Failed("unknown item")
            !editable(first.planId) -> ItemSaveResult.NotEditable
            else -> {
                val group = all.filter { it.planId == first.planId && it.priority == first.priority }
                saveOrder(group, orderedIds, first)
            }
        }
    }

    private suspend fun saveOrder(
        groupItems: List<PlanItem>,
        orderedIds: List<String>,
        first: PlanItem,
    ): ItemSaveResult {
        val group = groupItems.sortedBy { it.position }
        val byId = group.associateBy { it.id }
        val ordered = orderedIds.distinct().mapNotNull { byId[it] }
        val positions = group.map { it.position }
        var result: ItemSaveResult = ItemSaveResult.Saved(first)
        (ordered + group.filter { it.id !in orderedIds }).forEachIndexed { index, item ->
            if (item.position != positions[index]) {
                val saved = persist(item.copy(position = positions[index]))
                if (saved is ItemSaveResult.Failed) result = saved
            }
        }
        return result
    }

    private suspend fun persist(item: PlanItem): ItemSaveResult =
        when (val r = items.upsert(item)) {
            is Result.Success -> ItemSaveResult.Saved(item)
            is Result.Error -> ItemSaveResult.Failed(r.message)
        }
}
