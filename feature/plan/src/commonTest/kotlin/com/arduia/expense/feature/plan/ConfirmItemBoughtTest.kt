package com.arduia.expense.feature.plan

import com.arduia.expense.data.Result
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.MakerSignature
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanItem
import com.arduia.expense.domain.PlanRate
import com.arduia.expense.domain.PlanStatus
import com.arduia.expense.domain.PlanType
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.RecordType
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val thb = CurrencyCode("THB")

// REQ-PLN-1 E14–E19 · C24, C25, C27, C28, C30, C32–C36
class ConfirmItemBoughtTest {
    private val pid = PlanId("p1")
    private val wedding = Plan(pid, "Wedding", PlanType.EVENT, usd, 200_000L)
    private val plans = FakePlans(listOf(wedding))
    private val items = FakeItems()
    private val confirm = ConfirmItemBought(plans, items, now = { 42L })
    private val cake = PlanItem("i1", pid, "Cake", expectedCents = 15_000L, categoryId = "shopping")

    private fun seed(item: PlanItem = cake) {
        items.state.value = listOf(item)
    }

    private fun request(
        saveExpense: Boolean = true,
        typedCents: Long? = null,
        home: CurrencyCode = usd,
    ) = ItemConfirmRequest(pid, "i1", saveExpense, typedCents, home) {
        resolveItemCategory(it, listOf("food", "shopping"), "food")
    }

    private fun item() = items.state.value.single()

    @Test
    fun switchOnSavesTheItemsCostAsAnExpenseAndTicksIt() =
        runTest {
            seed()
            assertEquals(ItemConfirmResult.Ticked, confirm(request(typedCents = 99L)))
            val record = items.saved.single()
            assertEquals(15_000L, record.money.amount.valueInCents)
            assertEquals(record.money, record.homeCurrencyMoney)
            assertEquals("Cake", record.note)
            assertEquals("shopping", record.categoryId.value)
            assertEquals(RecordType.EXPENSE, record.type)
            assertEquals(42L, record.recordedAtEpochMillis)
            assertEquals(RecordLink.ToPlan(pid), record.link)
            assertEquals(cake.copy(bought = true, linkedRecordId = MakerSignature.planItem(cake.id).value), item())
        }

    @Test
    fun switchOffTicksTheItemAndSavesNoExpense() =
        runTest {
            seed()
            assertEquals(ItemConfirmResult.Ticked, confirm(request(saveExpense = false)))
            assertTrue(items.saved.isEmpty())
            assertEquals(cake.copy(bought = true), item())
        }

    @Test
    fun aCostChangedBeforeConfirmIsTheOneSaved() =
        runTest {
            seed(cake.copy(expectedCents = 16_500L))
            confirm(request())
            assertEquals(
                16_500L,
                items.saved
                    .single()
                    .money.amount.valueInCents,
            )
        }

    @Test
    fun anItemWithoutACostUsesTheTypedAmountWithinTheLimit() =
        runTest {
            seed(cake.copy(expectedCents = 0L))
            listOf(null, 0L, MAX_AMOUNT_CENTS + 1).forEach {
                assertEquals(ItemConfirmResult.InvalidAmount, confirm(request(typedCents = it)))
            }
            assertEquals(0, items.confirmCalls)
            assertEquals(ItemConfirmResult.Ticked, confirm(request(typedCents = MAX_AMOUNT_CENTS)))
            assertEquals(
                MAX_AMOUNT_CENTS,
                items.saved
                    .single()
                    .money.amount.valueInCents,
            )
        }

    @Test
    fun aFailedSaveReportsItAndLeavesTheItemUnticked() =
        runTest {
            seed()
            items.gate = CompletableDeferred(Result.Error("full"))
            assertIs<ItemConfirmResult.Failed>(confirm(request()))
            assertEquals(cake, item())
        }

    @Test
    fun closedPlansAndMissingItemsAreNotEditable() =
        runTest {
            assertEquals(ItemConfirmResult.NotEditable, confirm(request()))
            seed()
            plans.state.value = listOf(wedding.copy(status = PlanStatus.CLOSED))
            assertEquals(ItemConfirmResult.NotEditable, confirm(request()))
            assertEquals(0, items.confirmCalls)
        }

    @Test
    fun anItemAlreadyBoughtSavesNothingMore() =
        runTest {
            seed(cake.copy(bought = true))
            assertEquals(ItemConfirmResult.Ticked, confirm(request()))
            assertEquals(0, items.confirmCalls)
        }

    @Test
    fun anotherCurrencyWithoutARateNeedsOneOnlyWhenAnExpenseIsSaved() =
        runTest {
            seed()
            plans.state.value = listOf(wedding.copy(currency = thb))
            assertEquals(ItemConfirmResult.NeedsRate, confirm(request()))
            assertEquals(cake, item())
            assertEquals(ItemConfirmResult.Ticked, confirm(request(saveExpense = false)))
        }

    @Test
    fun thePlansOwnRateGivesTheHomeAmount() =
        runTest {
            seed()
            plans.state.value = listOf(wedding.copy(currency = thb))
            plans.rates.value = listOf(PlanRate(pid, usd, 35_000_000L))
            assertEquals(ItemConfirmResult.Ticked, confirm(request()))
            val record = items.saved.single()
            assertEquals(thb, record.money.currency)
            assertEquals(usd, record.homeCurrencyMoney.currency)
            assertEquals(429L, record.homeCurrencyMoney.amount.valueInCents)
        }

    @Test
    fun homeMoneyRoundsHalfUpToTheMinorUnitAndStopsAtTheLimit() {
        val jpy = CurrencyCode("JPY")
        assertEquals(1L, planToHomeCents(1L, thb, usd, mapOf("USD" to 2_000_000L)))
        assertEquals(100L, planToHomeCents(100L, usd, jpy, mapOf("JPY" to 2_000_000L)))
        assertEquals(15_600L, planToHomeCents(100L, usd, jpy, mapOf("JPY" to 6_410L)))
        assertNull(planToHomeCents(MAX_AMOUNT_CENTS, usd, thb, mapOf("THB" to 500_000L)))
        assertNull(planToHomeCents(1L, usd, thb, emptyMap()))
    }

    @Test
    fun aMissingDeletedOrIncomeCategoryFallsBackToTheDefault() {
        val expense = listOf("food", "shopping")
        assertEquals("shopping", resolveItemCategory("shopping", expense, "food"))
        assertEquals("food", resolveItemCategory(null, expense, "food"))
        assertEquals("food", resolveItemCategory("deleted", expense, "food"))
        assertEquals("food", resolveItemCategory(null, expense, "salary"))
        assertEquals("food", resolveItemCategory(null, emptyList(), "food"))
    }
}
