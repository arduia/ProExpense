package com.arduia.expense.feature.plan

import com.arduia.expense.data.Result
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanItem
import com.arduia.expense.domain.PlanType
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

// REQ-PLN-1 E14–E17 state matrix · C24–C30, C32, C33: every state between the tap and the settled page.
class ItemConfirmHolderTest {
    private val pid = PlanId("p1")
    private val plans = FakePlans(listOf(Plan(pid, "Wedding", PlanType.EVENT, usd, 200_000L)))
    private val items = FakeItems()
    private val cake = PlanItem("i1", pid, "Cake", expectedCents = 15_000L)
    private val jobs = mutableListOf<Job>()
    private var sentToEntry: ItemConfirmState? = null

    private fun page(needsRate: Boolean = false) = ItemConfirmPage(pid, items.state.value, false, needsRate)

    private fun TestScope.holder(item: PlanItem = cake): ItemConfirmHolder {
        items.state.value = listOf(item)
        val confirm = ConfirmItemBought(plans, items, newRecordId = { "r1" }, now = { 42L })
        val scope = CoroutineScope(coroutineContext + UnconfinedTestDispatcher(testScheduler))
        return ItemConfirmHolder(confirm, scope)
    }

    private fun ItemConfirmHolder.confirm() = confirm(usd, { it ?: "food" }) { sentToEntry = it }

    /** The popup and the row's tick, recorded together the way the page shows them. */
    private fun TestScope.record(holder: ItemConfirmHolder): List<Pair<ItemConfirmState?, Boolean>> {
        val seen = mutableListOf<Pair<ItemConfirmState?, Boolean>>()
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        jobs +=
            launch(dispatcher) {
                combine(holder.state, items.state) { s, list -> s to list.single().bought }.toList(seen)
            }
        return seen
    }

    private fun finish() = jobs.forEach { it.cancel() }

    @Test
    fun tappingTheCheckboxOpensThePopupWithTheSwitchOnAndTicksNothing() =
        runTest {
            val holder = holder()
            val seen = record(holder)
            holder.open(page(), "i1")
            val state = assertNotNull(holder.state.value)
            assertTrue(state.saveExpense && state.canConfirm)
            assertEquals(15_000L, state.fixedCents)
            assertTrue(seen.none { it.second })
            finish()
        }

    @Test
    fun confirmStaysSavingUntilThePageShowsTheTickThenCloses() =
        runTest {
            val holder = holder()
            val seen = record(holder)
            holder.open(page(), "i1")
            items.gate = CompletableDeferred()
            holder.confirm()
            holder.confirm()
            holder.dismiss()
            holder.setSaveExpense(false)
            assertTrue(assertNotNull(holder.state.value).let { it.saving && it.saveExpense })
            assertTrue(seen.none { it.second })

            checkNotNull(items.gate).complete(Result.Success(true))
            assertTrue(assertNotNull(holder.state.value).saving)
            holder.onPage(page())

            assertNull(holder.state.value)
            assertEquals(1, items.confirmCalls)
            assertEquals(1, items.saved.size)
            val opened = seen.dropWhile { it.first == null }
            assertTrue(opened.none { it.first == null && !it.second }, "closed over an unticked row")
            assertTrue(opened.none { it.first?.saving == false && it.second }, "ticked before the save")
            finish()
        }

    @Test
    fun aFailedSaveKeepsThePopupAndTheEntryAndConfirmTriesAgain() =
        runTest {
            val holder = holder(cake.copy(expectedCents = null))
            val seen = record(holder)
            holder.open(page(), "i1")
            holder.setAmount("180")
            items.gate = CompletableDeferred(Result.Error("full"))
            holder.confirm()
            val failed = assertNotNull(holder.state.value)
            assertTrue(failed.failed && !failed.saving)
            assertEquals("180", failed.amountRaw)
            assertTrue(seen.dropWhile { it.first == null }.none { it.first == null || it.second })

            items.gate = null
            holder.confirm()
            holder.onPage(page())
            assertNull(holder.state.value)
            assertEquals(
                18_000L,
                items.saved
                    .single()
                    .money.amount.valueInCents,
            )
            finish()
        }

    @Test
    fun switchingOffAndOnKeepsTheTypedAmount() =
        runTest {
            val holder = holder(cake.copy(expectedCents = 0L))
            holder.open(page(), "i1")
            assertFalse(assertNotNull(holder.state.value).canConfirm)
            holder.setAmount("0")
            assertFalse(assertNotNull(holder.state.value).canConfirm)
            holder.setAmount("180")
            holder.setSaveExpense(false)
            assertTrue(assertNotNull(holder.state.value).canConfirm)
            holder.setSaveExpense(true)
            assertEquals("180", assertNotNull(holder.state.value).amountRaw)
        }

    @Test
    fun cancelWritesNothing() =
        runTest {
            val holder = holder()
            holder.open(page(), "i1")
            holder.dismiss()
            assertNull(holder.state.value)
            assertEquals(0, items.confirmCalls)
            assertEquals(cake, items.state.value.single())
        }

    @Test
    fun aMissingRateHandsTheEntryOverAndTicksNothing() =
        runTest {
            val holder = holder()
            plans.state.value = plans.state.value.map { it.copy(currency = CurrencyCode("THB")) }
            holder.open(page(needsRate = true), "i1")
            assertTrue(assertNotNull(holder.state.value).needsRate)
            holder.confirm()
            assertNull(holder.state.value)
            assertEquals("Cake", sentToEntry?.title)
            assertEquals(cake, items.state.value.single())
        }

    @Test
    fun boughtItemsAndClosedPlansOpenNoPopup() =
        runTest {
            val holder = holder(cake.copy(bought = true))
            holder.open(page(), "i1")
            assertNull(holder.state.value)
            items.state.value = listOf(cake)
            holder.open(page().copy(readOnly = true), "i1")
            assertNull(holder.state.value)
        }

    @Test
    fun aPlanClosedOrAnItemRemovedMeanwhileClosesThePopup() =
        runTest {
            val holder = holder()
            holder.open(page(), "i1")
            holder.onPage(page().copy(readOnly = true))
            assertNull(holder.state.value)
            holder.open(page(), "i1")
            holder.onPage(page().copy(items = emptyList()))
            assertNull(holder.state.value)
        }
}
