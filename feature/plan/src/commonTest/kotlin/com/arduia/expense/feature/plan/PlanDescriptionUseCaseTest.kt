package com.arduia.expense.feature.plan

import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanType
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// REQ-PLN-6 R1, R3, R4, R8 — a description on every plan type, through create, edit and close.
class PlanDescriptionUseCaseTest {
    private var n = 0
    private val ids = { "id${n++}" }
    private val plans = FakePlans()
    private val useCases = PlanUseCases(plans, ids)
    private val usd = CurrencyCode("USD")
    private val text = "Hall 2\nGate 20B"

    private fun saved(): Plan = plans.state.value.single()

    private suspend fun event(description: String? = text) = useCases.create(PlanType.EVENT, "Wedding", usd, 100L, null, null, description)

    private suspend fun edit(description: String?) =
        useCases.edit(PlanId("id0"), "Wedding day", 200L, null, null, description = description)

    // C1, C2
    @Test
    fun everyPlanTypeIsCreatedWithItsDescription() =
        runTest {
            event("  $text\n")
            useCases.create(PlanType.TRIP, "Bali", usd, null, null, null, text)
            GroupUseCases(plans, FakeGroup(), useCases, ids, now = { 1L })
                .create("Penang", usd, listOf("su"), emptyMap(), description = text)

            assertEquals(
                PlanType.entries.toSet(),
                plans.state.value
                    .map { it.type }
                    .toSet(),
            )
            assertEquals(
                setOf<String?>(text),
                plans.state.value
                    .map { it.description }
                    .toSet(),
            )
        }

    // C3, C4
    @Test
    fun anEmptyOrBlankDescriptionNeverBlocksSavingAndIsNone() =
        runTest {
            event(" \n ")
            assertNull(saved().description)
        }

    // C8
    @Test
    fun anEditChangesOrClearsTheDescription() =
        runTest {
            event()
            edit("Hall 3")
            assertEquals("Hall 3", saved().description)
            edit("")
            assertNull(saved().description)
        }

    @Test
    fun anEditThatDoesNotMentionTheDescriptionKeepsIt() =
        runTest {
            event()
            edit(null)
            assertEquals("Wedding day" to text, saved().name to saved().description)
        }

    // C10
    @Test
    fun aClosedPlanKeepsItsDescriptionUntilItIsReopened() =
        runTest {
            event()
            useCases.close(PlanId("id0"))
            assertEquals(PlanSaveResult.NotEditable, edit("Hall 3"))
            assertEquals(text, saved().description)
            useCases.reopen(PlanId("id0"))
            edit("Hall 3")
            assertEquals("Hall 3", saved().description)
        }

    @Test
    fun aTripBudgetChangeKeepsTheDescription() =
        runTest {
            useCases.create(PlanType.TRIP, "Bali", usd, null, null, null, text)
            val budget = TripBudgetUseCases(plans)
            budget.setBudget(PlanId("id0"), 100L, usd, emptyMap())
            assertEquals(text, saved().description)
            budget.removeBudget(PlanId("id0"))
            assertEquals(text, saved().description)
        }
}
