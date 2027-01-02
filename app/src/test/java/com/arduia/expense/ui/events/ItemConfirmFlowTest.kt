package com.arduia.expense.ui.events

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import com.arduia.expense.data.ConnectRepository
import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.FriendRepository
import com.arduia.expense.data.PlanGroupRepository
import com.arduia.expense.data.PlanItemRepository
import com.arduia.expense.data.PlanRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanItem
import com.arduia.expense.domain.PlanStatus
import com.arduia.expense.domain.PlanType
import com.arduia.expense.feature.plan.PlansFeatureUi
import com.arduia.expense.feature.plan.di.planModule
import com.arduia.expense.feature.plan.ui.events.eventItemRowTag
import com.arduia.expense.feature.plan.ui.events.previewItemCategories
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.FakeConnections
import com.arduia.expense.testing.NoFriendsRepository
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.koin.compose.KoinApplication
import org.koin.core.module.Module
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// REQ-PLN-1 E14–E19 — the real event page over fake storage: from the checkbox to the ticked row.
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class ItemConfirmFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val pid = PlanId("p1")
    private val usd = CurrencyCode("USD")
    private val plans = MutableStateFlow(listOf(Plan(pid, "Wedding", PlanType.EVENT, usd, 200_000L)))
    private val records = MutableStateFlow(emptyList<FinanceRecord>())
    private val store = ItemStore()
    private var entry: List<String?>? = null
    private var left = false

    /** Writes only when the test completes [gate], and the record and the tick arrive as two emissions. */
    private inner class ItemStore : PlanItemRepository {
        val items =
            MutableStateFlow(
                listOf(
                    PlanItem("cake", pid, "Cake", expectedCents = 15_000L, categoryId = "food"),
                    PlanItem("band", pid, "Band", position = 1, categoryId = "deleted"),
                ),
            )
        var gate: CompletableDeferred<Result<Boolean>>? = null
        var calls = 0

        override fun observe(planId: PlanId) = items.map { all -> all.filter { it.planId == planId } }

        override fun observeAll() = items

        override suspend fun upsert(item: PlanItem): Result<Unit> {
            items.value = items.value.map { if (it.id == item.id) item else it }
            return Result.Success(Unit)
        }

        override suspend fun delete(itemId: String): Result<Unit> = Result.Success(Unit)

        override suspend fun confirmBought(
            itemId: String,
            record: FinanceRecord?,
        ): Result<Boolean> {
            calls++
            val answer = gate?.await() ?: Result.Success(true)
            if (answer is Result.Success) {
                record?.let { records.value += it }
                items.value =
                    items.value.map {
                        if (it.id == itemId) it.copy(bought = true, linkedRecordId = record?.id?.value) else it
                    }
            }
            return answer
        }
    }

    private fun storage(): Module {
        val planRepo =
            mockk<PlanRepository>(relaxed = true) {
                every { observeAll() } returns plans
                every { observeRates(any()) } returns flowOf(emptyList())
                every { observeAllRates() } returns flowOf(emptyList())
                every { observeTripCategoryPlans(any()) } returns flowOf(emptyMap())
                coEvery { getRates(any()) } returns Result.Success(emptyList())
                coEvery { getById(any()) } answers { Result.Success(plans.value.first()) }
            }
        val group =
            mockk<PlanGroupRepository> {
                every { observePeople(any()) } returns flowOf(emptyList())
                every { observeFund(any()) } returns flowOf(emptyList())
                every { observeFundPayments(any()) } returns flowOf(emptyList())
            }
        val recordRepo = mockk<FinanceRecordRepository> { every { observeAll() } returns records }
        return module {
            single<PlanRepository> { planRepo }
            single<PlanItemRepository> { store }
            single<PlanGroupRepository> { group }
            single<FinanceRecordRepository> { recordRepo }
            single<FriendRepository> { NoFriendsRepository() }
            single<ConnectRepository> { FakeConnections() }
        }
    }

    private val screen: @Composable () -> Unit = {
        KoinApplication(application = { modules(planModule, storage()) }) {
            ProExpenseTheme {
                PlansFeatureUi.PlansTab(
                    plans = plans.collectAsState().value,
                    onTabSelected = {},
                    onAddClick = {},
                    records = records.collectAsState().value,
                    initialSelectedPlanId = pid.value,
                    onLeavePlan = { left = true },
                    itemCategories = previewItemCategories,
                    onRecordItem = { request, title, costRaw, category ->
                        entry = listOf(request.itemId, title, costRaw, category)
                    },
                )
            }
        }
    }

    private fun show() {
        rule.setContent(screen)
        rule.waitForIdle()
    }

    private fun checkbox(title: String): SemanticsNodeInteraction {
        val index = if (title == "Cake") 0 else 1
        return rule.onAllNodesWithContentDescription("Not bought yet")[index]
    }

    private fun openPopup(title: String = "Cake") {
        checkbox(title).performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Bought $title?").assertExists()
    }

    private val isSwitch = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch)

    private fun switch() = rule.onNode(isSwitch)

    private fun confirm() = rule.onNodeWithText("Confirm")

    private fun item(id: String) = store.items.value.first { it.id == id }

    private fun tapOutside() {
        rule.onNode(isRoot()).performTouchInput { click(Offset(8f, 8f)) }
        rule.waitForIdle()
    }

    // C24, C26 — asks first, and nothing is ticked or saved by the tap or by leaving.
    @Test
    fun theCheckboxAsksFirstAndCancelBackAndOutsideWriteNothing() {
        show()
        openPopup()
        switch().assertIsOn()
        rule.onNodeWithText("Adds it to this event and your Journal, dated today").assertExists()
        rule.onNodeWithText("Cancel").performClick()
        rule.waitForIdle()
        rule.onAllNodesWithText("Bought Cake?").assertCountEquals(0)

        openPopup()
        tapOutside()
        rule.onAllNodesWithText("Bought Cake?").assertCountEquals(0)

        openPopup()
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        rule.onAllNodesWithText("Bought Cake?").assertCountEquals(0)
        assertEquals("back closes the popup, not the page", false, left)

        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        assertEquals("the next back leaves the page", true, left)
        assertEquals(0, store.calls)
        rule.onAllNodesWithContentDescription("Bought").assertCountEquals(0)
    }

    // C24, C29 — every frame from Confirm to the settled page: no unticked page without the popup.
    @Test
    fun confirmKeepsThePopupUntilTheRowIsTicked() {
        show()
        openPopup()
        val gate = CompletableDeferred<Result<Boolean>>()
        store.gate = gate
        confirm().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Cancel").assertIsNotEnabled()
        switch().assertIsNotEnabled()
        tapOutside()
        rule.onNodeWithText("Bought Cake?").assertExists()
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        rule.onNodeWithText("Bought Cake?").assertExists()
        assertEquals(false, left)
        rule.onAllNodesWithContentDescription("Bought").assertCountEquals(0)

        rule.mainClock.autoAdvance = false
        rule.runOnUiThread { gate.complete(Result.Success(true)) }
        var ticked = false
        repeat(FRAMES) {
            rule.mainClock.advanceTimeByFrame()
            val popup = rule.onAllNodesWithText("Bought Cake?").fetchSemanticsNodes().isNotEmpty()
            val tick = rule.onAllNodesWithContentDescription("Bought").fetchSemanticsNodes().isNotEmpty()
            assertTrue("frame $it: popup closed over an unticked row", popup || tick)
            assertTrue("frame $it: the tick went away again", tick || !ticked)
            ticked = tick
        }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertTrue(ticked)
        assertEquals(1, store.calls)
        rule.onAllNodesWithText("Bought Cake?").assertCountEquals(0)
        assertEquals(
            15_000L,
            records.value
                .single()
                .money.amount.valueInCents,
        )
    }

    // C25, C31 — ticking alone saves nothing; the locked row still offers Record, in the item's category.
    @Test
    fun aTickWithoutAnExpenseOffersRecordAndItsCheckboxIsFinal() {
        show()
        openPopup()
        switch().performClick()
        switch().assertIsOff()
        rule.onNodeWithText("Only ticks the item. Spent stays the same").assertExists()
        rule.onAllNodesWithText("Amount").assertCountEquals(0)
        confirm().performClick()
        rule.waitForIdle()
        assertEquals(true, item("cake").bought)
        assertTrue(records.value.isEmpty())

        rule.onNodeWithContentDescription("Bought", useUnmergedTree = true).performScrollTo().performClick()
        rule.waitForIdle()
        rule.onAllNodesWithText("Bought Cake?").assertCountEquals(0)
        rule.onAllNodesWithText("Edit item").assertCountEquals(0)
        rule.onAllNodesWithText("Record").assertCountEquals(2)
        rule
            .onAllNodesWithText("Record")
            .onFirst()
            .performScrollTo()
            .performClick()
        assertEquals(listOf("cake", "Cake", "150", "food"), entry)
    }

    // C27, C36 — no cost: the amount is typed, and a deleted category falls back to the default.
    @Test
    fun anItemWithoutACostWaitsForAnAmount() {
        show()
        openPopup("Band")
        confirm().assertIsNotEnabled()
        rule.onNodeWithText("To change it, edit the item").assertExists()
        rule.onNodeWithText("Food").assertExists()
        rule.onNode(hasSetTextAction()).performTextInput("180")
        confirm().assertIsEnabled().performClick()
        rule.waitForIdle()
        val saved = records.value.single()
        assertEquals(18_000L, saved.money.amount.valueInCents)
        assertEquals("food", saved.categoryId.value)
    }

    // C28 — a set cost is shown, never typed over.
    @Test
    fun aSetCostHasNoAmountField() {
        show()
        openPopup()
        rule.onAllNodes(hasSetTextAction()).assertCountEquals(0)
        rule.onNodeWithText("To change these, edit the item").assertExists()
    }

    // C30 — failing keeps the popup and says so; nothing is ticked.
    @Test
    fun aFailedSaveSaysSoAndKeepsThePopup() {
        show()
        openPopup()
        store.gate = CompletableDeferred(Result.Error("full"))
        confirm().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Couldn’t save. The item is not ticked yet. Try again.").assertExists()
        confirm().assertIsEnabled()
        assertEquals(false, item("cake").bought)
    }

    // C33 — a missing rate hands over to the expense entry, filled in; the item waits for that save.
    @Test
    fun aMissingRateOpensTheFilledInEntry() {
        plans.value = plans.value.map { it.copy(currency = CurrencyCode("THB")) }
        show()
        openPopup()
        rule.onNodeWithText("Next, add the exchange rate and save").assertExists()
        confirm().performClick()
        rule.waitForIdle()
        assertEquals(listOf("cake", "Cake", "150", "food"), entry)
        assertEquals(false, item("cake").bought)
        rule.onAllNodesWithText("Bought Cake?").assertCountEquals(0)
    }

    // C32
    @Test
    fun aClosedEventOpensNoPopup() {
        plans.value = plans.value.map { it.copy(status = PlanStatus.CLOSED) }
        show()
        checkbox("Cake").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onAllNodesWithText("Bought Cake?").assertCountEquals(0)
        rule.onAllNodesWithText("Record").assertCountEquals(0)
    }

    // C28, C34 — the row opens Edit item, where the category and the amount are changed.
    @Test
    fun theRowOpensTheFormAndTheChosenCategoryIsSaved() {
        show()
        rule.onNodeWithTag(eventItemRowTag("cake")).performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Edit item").assertExists()
        rule.onNode(hasText("Shopping")).performScrollTo().performClick()
        rule.onNodeWithText("Save item").performClick()
        rule.waitForIdle()
        assertEquals("shopping", item("cake").categoryId)
        openPopup()
        rule.onNodeWithText("Shopping").assertExists()
    }

    @Test
    fun anOpenPopupSurvivesARotation() {
        val tester = StateRestorationTester(rule)
        tester.setContent { screen() }
        openPopup("Band")
        rule.onNode(hasSetTextAction()).performTextInput("180")
        tester.emulateSavedInstanceStateRestore()
        rule.waitForIdle()
        rule.onNodeWithText("Bought Band?").assertExists()
        confirm().assertIsEnabled()
    }

    @Test
    fun theTwoButtonsAreTheSameSize() {
        show()
        openPopup()
        val cancel = rule.onNodeWithText("Cancel").getUnclippedBoundsInRoot()
        val confirm = confirm().getUnclippedBoundsInRoot()
        assertEquals((cancel.bottom - cancel.top).value, (confirm.bottom - confirm.top).value, 0.5f)
        assertEquals((cancel.right - cancel.left).value, (confirm.right - confirm.left).value, 0.5f)
    }

    private companion object {
        const val FRAMES = 60
    }
}
