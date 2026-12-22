package com.arduia.expense.feature.plan

import com.arduia.expense.data.PlanItemRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.ItemPriority
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanItem
import com.arduia.expense.domain.PlanStatus
import com.arduia.expense.domain.PlanType
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class FakeItems : PlanItemRepository {
    val state = MutableStateFlow<List<PlanItem>>(emptyList())

    override fun observe(planId: PlanId) = state.map { l -> l.filter { it.planId == planId }.sortedBy { it.position } }

    override fun observeAll() = state

    override suspend fun upsert(item: PlanItem): Result<Unit> {
        state.value = state.value.filter { it.id != item.id } + item
        return Result.Success(Unit)
    }

    override suspend fun delete(itemId: String): Result<Unit> {
        state.value = state.value.filter { it.id != itemId }
        return Result.Success(Unit)
    }

    val saved = mutableListOf<FinanceRecord>()
    var gate: CompletableDeferred<Result<Boolean>>? = null
    var confirmCalls = 0

    /** Answers when the test completes [gate], so "saving" exists; the tick shows up only with the write. */
    override suspend fun confirmBought(
        itemId: String,
        record: FinanceRecord?,
    ): Result<Boolean> {
        confirmCalls++
        val answer = gate?.await() ?: Result.Success(true)
        if (answer is Result.Success && answer.data) {
            record?.let { saved += it }
            state.value =
                state.value.map {
                    if (it.id == itemId) it.copy(bought = true, linkedRecordId = record?.id?.value) else it
                }
        }
        return answer
    }
}

// REQ-PLN-1 E1, E3–E6, E10; PC7, PC14
class PlanItemsTest {
    private val pid = PlanId("p1")
    private val plans = FakePlans(listOf(Plan(pid, "Wedding", PlanType.EVENT, CurrencyCode("USD"), 100_000L)))
    private val repo = FakeItems()
    private var n = 0
    private val useCases = PlanItemUseCases(plans, repo, newId = { "i${n++}" })

    // E1 — a new event starts with no items: nothing is added for the user.
    @Test
    fun aNewEventStartsWithNoItems() = assertTrue(repo.state.value.isEmpty())

    // E19, C34, C38 — an item keeps the category it was given; editing the rest leaves it alone.
    @Test
    fun anItemKeepsItsCategoryUntilItIsChanged() =
        runTest {
            val added = useCases.add(pid, emptyList(), "Flowers", null, ItemPriority.NICE_TO_HAVE, categoryId = "shopping")
            val item = assertIs<ItemSaveResult.Saved>(added).item
            assertEquals("shopping", item.categoryId)
            useCases.edit(item, "Roses", 20_000L, ItemPriority.NICE_TO_HAVE)
            assertEquals(
                "shopping",
                repo.state.value
                    .single()
                    .categoryId,
            )
            useCases.edit(repo.state.value.single(), "Roses", 20_000L, ItemPriority.NICE_TO_HAVE, categoryId = "food")
            assertEquals(
                "food",
                repo.state.value
                    .single()
                    .categoryId,
            )
        }

    // E3 — "Already bought" saves the tick with the item, on add and on edit.
    @Test
    fun alreadyBoughtIsSavedWithTheItem() =
        runTest {
            val added =
                (
                    useCases.add(
                        pid,
                        emptyList(),
                        "Rings",
                        84_000L,
                        ItemPriority.MUST_HAVE,
                        bought = true,
                    ) as ItemSaveResult.Saved
                ).item
            assertTrue(
                repo.state.value
                    .single()
                    .bought,
            )
            useCases.edit(added, "Rings", 84_000L, ItemPriority.MUST_HAVE, bought = false)
            assertTrue(
                !repo.state.value
                    .single()
                    .bought,
            )
            useCases.edit(repo.state.value.single(), "Wedding rings", 84_000L, ItemPriority.MUST_HAVE)
            assertTrue(
                !repo.state.value
                    .single()
                    .bought,
            )
        }

    @Test
    fun titleAndCostAreValidatedAndCapIs50() {
        assertEquals(ItemInputError.TITLE_EMPTY, validateItemInput("  ", null, 0, true))
        assertEquals(ItemInputError.TITLE_TOO_LONG, validateItemInput("x".repeat(41), null, 0, true))
        assertEquals(ItemInputError.COST_OUT_OF_RANGE, validateItemInput("a", MAX_AMOUNT_CENTS + 1, 0, true))
        assertEquals(ItemInputError.TOO_MANY_ITEMS, validateItemInput("a", null, 50, true))
        assertNull(validateItemInput("a", null, 50, false))
    }

    @Test
    fun tickingBoughtChangesNoSpendAndCostIsOnlyAnExpectation() =
        runTest {
            val saved =
                (
                    useCases.add(
                        pid,
                        emptyList(),
                        "Catering",
                        85_000L,
                        ItemPriority.MUST_HAVE,
                    ) as ItemSaveResult.Saved
                ).item
            useCases.setBought(saved, true)
            assertTrue(
                repo.state.value
                    .single()
                    .bought,
            )
            assertNull(
                repo.state.value
                    .single()
                    .linkedRecordId,
            )
        }

    @Test
    fun recordingLinksTheExpenseAndTicksTheItem() =
        runTest {
            val saved =
                (
                    useCases.add(
                        pid,
                        emptyList(),
                        "Catering",
                        85_000L,
                        ItemPriority.MUST_HAVE,
                    ) as ItemSaveResult.Saved
                ).item
            useCases.linkRecord(saved, "rec1")
            val item = repo.state.value.single()
            assertTrue(item.bought)
            assertEquals("rec1", item.linkedRecordId)
        }

    @Test
    fun plannedNotesAndAllMustHavesBought() {
        val items =
            listOf(
                PlanItem("a", pid, "A", ItemPriority.MUST_HAVE, 70_000L, bought = true),
                PlanItem("b", pid, "B", ItemPriority.MUST_HAVE, 20_000L, bought = true),
                PlanItem("c", pid, "C", ItemPriority.NICE_TO_HAVE, 30_000L),
            )
        val o = summarizeItems(items, 100_000L)
        assertEquals(0L, o.mustHaveOverLimitCents)
        assertEquals(20_000L, o.niceToHaveOverLimitCents)
        assertTrue(o.allMustHavesBought)
        assertEquals(
            10_000L,
            summarizeItems(
                items + PlanItem("d", pid, "D", ItemPriority.MUST_HAVE, 20_000L),
                100_000L,
            ).mustHaveOverLimitCents,
        )
        assertTrue(!summarizeItems(emptyList(), 100_000L).allMustHavesBought)
    }

    @Test
    fun reorderingPutsTheGroupInTheDroppedOrder() =
        runTest {
            listOf("Venue", "Food", "Drinks").forEach { title ->
                useCases.add(pid, repo.state.value, title, null, ItemPriority.MUST_HAVE)
            }
            val ids = repo.state.value.associate { it.title to it.id }
            useCases.reorder(
                repo.state.value,
                listOf(ids.getValue("Drinks"), ids.getValue("Venue"), ids.getValue("Food")),
            )
            assertEquals(listOf("Drinks", "Venue", "Food"), titlesOf(ItemPriority.MUST_HAVE))
        }

    @Test
    fun reorderingOneGroupKeepsTheOtherGroupsPlaces() =
        runTest {
            useCases.add(pid, repo.state.value, "Venue", null, ItemPriority.MUST_HAVE)
            useCases.add(pid, repo.state.value, "Flowers", null, ItemPriority.NICE_TO_HAVE)
            useCases.add(pid, repo.state.value, "Food", null, ItemPriority.MUST_HAVE)
            useCases.add(pid, repo.state.value, "Music", null, ItemPriority.NICE_TO_HAVE)
            val niceBefore =
                repo.state.value
                    .filter { it.priority == ItemPriority.NICE_TO_HAVE }
                    .map { it.id to it.position }
            val ids = repo.state.value.associate { it.title to it.id }
            useCases.reorder(repo.state.value, listOf(ids.getValue("Food"), ids.getValue("Venue")))
            assertEquals(listOf("Food", "Venue"), titlesOf(ItemPriority.MUST_HAVE))
            assertEquals(
                niceBefore.toSet(),
                repo.state.value
                    .filter { it.priority == ItemPriority.NICE_TO_HAVE }
                    .map { it.id to it.position }
                    .toSet(),
            )
        }

    @Test
    fun closedPlanRefusesReordering() =
        runTest {
            useCases.add(pid, repo.state.value, "Venue", null, ItemPriority.MUST_HAVE)
            useCases.add(pid, repo.state.value, "Food", null, ItemPriority.MUST_HAVE)
            plans.upsert(
                plans.state.value
                    .single()
                    .copy(status = PlanStatus.CLOSED),
            )
            val ids = repo.state.value.associate { it.title to it.id }
            val result = useCases.reorder(repo.state.value, listOf(ids.getValue("Food"), ids.getValue("Venue")))
            assertIs<ItemSaveResult.NotEditable>(result)
            assertEquals(listOf("Venue", "Food"), titlesOf(ItemPriority.MUST_HAVE))
        }

    private fun titlesOf(priority: ItemPriority): List<String> =
        repo.state.value
            .filter { it.priority == priority }
            .sortedBy { it.position }
            .map { it.title }

    @Test
    fun closedPlanRefusesItemChanges() =
        runTest {
            plans.upsert(
                plans.state.value
                    .single()
                    .copy(status = PlanStatus.CLOSED),
            )
            assertIs<ItemSaveResult.NotEditable>(useCases.add(pid, emptyList(), "X", null, ItemPriority.MUST_HAVE))
        }

    // PC5: the item list never flashes empty while an item is added, ticked or deleted.
    @Test
    fun editingItemsNeverEmitsAnEmptyListInBetween() =
        runTest {
            val seen = mutableListOf<List<PlanItem>>()
            val job = launch(UnconfinedTestDispatcher(testScheduler)) { repo.observe(pid).toList(seen) }
            val first =
                (
                    useCases.add(
                        pid,
                        emptyList(),
                        "Venue",
                        80_000L,
                        ItemPriority.MUST_HAVE,
                    ) as ItemSaveResult.Saved
                ).item
            val second =
                (
                    useCases.add(
                        pid,
                        listOf(first),
                        "Flowers",
                        null,
                        ItemPriority.NICE_TO_HAVE,
                    ) as ItemSaveResult.Saved
                ).item
            useCases.setBought(first, true)
            useCases.delete(second)
            job.cancel()

            val afterFirstItem = seen.dropWhile { it.isEmpty() }
            assertTrue(afterFirstItem.isNotEmpty() && afterFirstItem.none { it.isEmpty() })
        }
}
