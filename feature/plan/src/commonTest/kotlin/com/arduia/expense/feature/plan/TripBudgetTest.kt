package com.arduia.expense.feature.plan

import com.arduia.expense.data.Result
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanType
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

// REQ-PLN-2 T1, T5, T8, T9
class TripBudgetTest {
    private val id = PlanId("t1")
    private val repo =
        FakePlans(
            listOf(
                Plan(
                    id,
                    "Chiang Mai",
                    PlanType.TRIP,
                    CurrencyCode("USD"),
                    null,
                    "2026-05-12",
                    "2026-05-26",
                    tripCurrency = CurrencyCode("USD"),
                ),
            ),
        )
    private val useCases = TripBudgetUseCases(repo)

    @Test
    fun tripWithoutLimitIsComplete() {
        assertNull(
            repo.state.value
                .single()
                .limitCents,
        )
    }

    @Test
    fun settingBudgetStoresLimitCurrencyAndNotesPlannedOverLimit() =
        runTest {
            val r = useCases.setBudget(id, 100_000L, CurrencyCode("THB"), mapOf("food" to 70_000L, "stay" to 50_000L, "zero" to 0L))
            assertEquals(TripBudgetResult.Saved(20_000L), r)
            val p = repo.state.value.single()
            assertEquals(100_000L, p.limitCents)
            assertEquals(CurrencyCode("THB"), p.tripCurrency)
        }

    @Test
    fun invalidLimitIsRefused() =
        runTest {
            assertIs<TripBudgetResult.Invalid>(useCases.setBudget(id, 0L, CurrencyCode("USD"), emptyMap()))
            assertNull(
                repo.state.value
                    .single()
                    .limitCents,
            )
        }

    @Test
    fun removingBudgetKeepsTheTripAndClearsLimit() =
        runTest {
            useCases.setBudget(id, 100_000L, CurrencyCode("USD"), emptyMap())
            assertIs<TripBudgetResult.Saved>(useCases.removeBudget(id))
            assertNull(
                repo.state.value
                    .single()
                    .limitCents,
            )
            assertEquals(1, (repo.getAll() as Result.Success).data.size)
        }

    @Test
    fun plannedVsSpentListsUnplannedSpendSeparately() {
        val (rows, notPlanned) = plannedVsSpent(mapOf("food" to 10_000L), mapOf("food" to 12_500L, "taxi" to 3_000L))
        assertEquals(2_500L, rows.single().overCents)
        assertEquals(3_000L, notPlanned)
    }

    @Test
    fun eventsAreNotBudgetedHere() =
        runTest {
            repo.upsert(Plan(PlanId("e"), "Party", PlanType.EVENT, CurrencyCode("USD"), 5_000L))
            assertIs<TripBudgetResult.NotEditable>(useCases.setBudget(PlanId("e"), 1_000L, CurrencyCode("USD"), emptyMap()))
        }

    // PC5: setting and removing a budget never makes the trip vanish from the hub in between.
    @Test
    fun budgetChangesNeverEmitAHubWithoutTheTrip() =
        runTest {
            val seen = mutableListOf<List<Plan>>()
            val job = launch(UnconfinedTestDispatcher(testScheduler)) { repo.observeAll().toList(seen) }
            useCases.setBudget(id, 200_000L, CurrencyCode("USD"), emptyMap())
            useCases.removeBudget(id)
            job.cancel()

            assertTrue(seen.size >= 3)
            assertTrue(seen.all { plans -> plans.count { it.id == id } == 1 })
        }
}
