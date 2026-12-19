package com.arduia.expense.storage.repository

import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FundEntry
import com.arduia.expense.domain.ItemPriority
import com.arduia.expense.domain.PairSettlement
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanItem
import com.arduia.expense.domain.PlanPerson
import com.arduia.expense.domain.PlanStatus
import com.arduia.expense.domain.PlanType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

// REQ-PLN PC1, PC7, PC10, PC11 · E3, E10 · T5 · G2, G7 — storage round trips
private suspend fun planOf(repo: SqlDelightPlanRepository): Plan? =
    (repo.getById(PlanId("p1")) as com.arduia.expense.data.Result.Success<Plan?>).data

class SqlDelightPlanRepositoriesTest {
    private val usd = CurrencyCode("USD")

    private fun plan(
        id: String = "p1",
        name: String = "Bali",
        type: PlanType = PlanType.TRIP,
        limit: Long? = 200_000,
    ) = Plan(PlanId(id), name, type, usd, limit, startDate = "2026-05-12", endDate = "2026-05-26", tripCurrency = CurrencyCode("IDR"))

    @Test
    fun planRoundTripsAndClosedAtIsSetOnceOnTheClosingTransition() =
        runTest {
            val db = inMemoryDatabase()
            val repo = SqlDelightPlanRepository(db.planQueries, Dispatchers.Unconfined)
            repo.upsert(plan())
            val saved = planOf(repo)
            assertEquals(plan().copy(createdAtEpochMillis = saved!!.createdAtEpochMillis), saved)

            repo.upsert(saved.copy(status = PlanStatus.CLOSED))
            val closed = planOf(repo)!!
            val firstClosedAt = closed.closedAtEpochMillis
            assertNotNull(firstClosedAt)
            repo.upsert(closed.copy(archived = true))
            val archived = planOf(repo)!!
            assertEquals(firstClosedAt, archived.closedAtEpochMillis)
            assertTrue(archived.archived)

            repo.upsert(archived.copy(status = PlanStatus.ACTIVE))
            assertNull(planOf(repo)!!.closedAtEpochMillis)
        }

    @Test
    fun nameIsUniqueCaseInsensitively() =
        runTest {
            val db = inMemoryDatabase()
            val repo = SqlDelightPlanRepository(db.planQueries, Dispatchers.Unconfined)
            repo.upsert(plan("a", "Bali"))
            val second = repo.upsert(plan("b", " bali "))
            assertTrue(second is com.arduia.expense.data.Result.Error)
        }

    @Test
    fun deletingAPlanRemovesItsRowsAndKeepsLinkedRecordsUnlinked() =
        runTest {
            val db = inMemoryDatabase()
            val plans = SqlDelightPlanRepository(db.planQueries, Dispatchers.Unconfined)
            val items = SqlDelightPlanItemRepository(db.planQueries, Dispatchers.Unconfined)
            val group = SqlDelightPlanGroupRepository(db.planQueries, Dispatchers.Unconfined)
            plans.upsert(plan(type = PlanType.GROUP))
            items.upsert(PlanItem("i1", PlanId("p1"), "Venue", ItemPriority.NICE_TO_HAVE, 5_000, true, "r1", 2))
            group.setPeople(PlanId("p1"), listOf(PlanPerson(PlanId("p1"), "me", true), PlanPerson(PlanId("p1"), "min")))
            group.addFundEntry(FundEntry("f1", PlanId("p1"), "min", 10_000, "s1", 5))
            group.addPairSettlement(PairSettlement("x1", PlanId("p1"), "su", "min", 300, 6))
            plans.setTripCategoryPlans(PlanId("p1"), mapOf("food" to 40_000))

            assertEquals(
                "Venue",
                items
                    .observe(PlanId("p1"))
                    .first()
                    .single()
                    .title,
            )
            assertEquals(2, group.observePeople(PlanId("p1")).first().size)
            assertEquals(
                10_000L,
                group
                    .observeFund(PlanId("p1"))
                    .first()
                    .single()
                    .cents,
            )
            assertEquals(
                mapOf("food" to 40_000L),
                (plans.getTripCategoryPlans(PlanId("p1")) as com.arduia.expense.data.Result.Success<Map<String, Long>>).data,
            )

            plans.delete(PlanId("p1"))
            assertTrue(plans.observeAll().first().isEmpty())
            assertTrue(items.observe(PlanId("p1")).first().isEmpty())
            assertTrue(group.observePeople(PlanId("p1")).first().isEmpty())
            assertTrue(group.observeFund(PlanId("p1")).first().isEmpty())
            assertTrue(group.observePairSettlements(PlanId("p1")).first().isEmpty())
        }

    @Test
    fun clearingARecordLinkKeepsTheItemTick() =
        runTest {
            val db = inMemoryDatabase()
            val items = SqlDelightPlanItemRepository(db.planQueries, Dispatchers.Unconfined)
            SqlDelightPlanRepository(db.planQueries, Dispatchers.Unconfined).upsert(plan(type = PlanType.EVENT))
            items.upsert(PlanItem("i1", PlanId("p1"), "Venue", bought = true, linkedRecordId = "r1"))
            items.clearRecordLink("r1")
            val item = items.observe(PlanId("p1")).first().single()
            assertNull(item.linkedRecordId)
            assertTrue(item.bought)
        }
}

// PC11 — plans survive an export → clear → import round trip
class PlanExportImportTest {
    @Test
    fun groupedExportThenImportRestoresEveryPlanTable() =
        runTest {
            val db = inMemoryDatabase()
            val plans = SqlDelightPlanRepository(db.planQueries, Dispatchers.Unconfined)
            val items = SqlDelightPlanItemRepository(db.planQueries, Dispatchers.Unconfined)
            val group = SqlDelightPlanGroupRepository(db.planQueries, Dispatchers.Unconfined)
            val records =
                SqlDelightFinanceRecordRepository(
                    queries = db.financeRecordQueries,
                    eventQueries = db.eventQueries,
                    tombstoneQueries = db.financeRecordTombstoneQueries,
                    dispatcher = Dispatchers.Unconfined,
                )
            val events = SqlDelightEventRepository(db.eventQueries, Dispatchers.Unconfined)
            val debts = SqlDelightDebtRepository(db.debtQueries, records, Dispatchers.Unconfined)
            val shared = SqlDelightSharedCostRepository(db.sharedCostQueries, records, Dispatchers.Unconfined)
            val io =
                SqlDelightImportExportRepository(
                    records,
                    events,
                    debts,
                    shared,
                    planRepository = plans,
                    planItemRepository = items,
                    planGroupRepository = group,
                    dispatcher = Dispatchers.Unconfined,
                )

            plans.upsert(Plan(PlanId("g"), "Bali", PlanType.GROUP, CurrencyCode("USD"), 90_000, "2026-05-12", "2026-05-26"))
            items.upsert(PlanItem("i", PlanId("g"), "Villa, \"north\"", ItemPriority.NICE_TO_HAVE, 1_234, true, null, 1))
            group.setPeople(PlanId("g"), listOf(PlanPerson(PlanId("g"), "me", true), PlanPerson(PlanId("g"), "min")))
            group.addFundEntry(FundEntry("f", PlanId("g"), "min", 5_000, null, 9))
            group.addPairSettlement(PairSettlement("s", PlanId("g"), "su", "min", 300, 10))
            plans.setTripCategoryPlans(PlanId("g"), mapOf("food" to 20_000))

            val files = (io.exportGrouped() as com.arduia.expense.data.Result.Success<Map<String, String>>).data
            SqlDelightClearDataRepository(db, Dispatchers.Unconfined).clearEvents()
            assertTrue(plans.observeAll().first().isEmpty())

            io.importPeopleData(files)
            assertEquals(
                "Bali",
                plans
                    .observeAll()
                    .first()
                    .single()
                    .name,
            )
            assertEquals(
                "Villa, \"north\"",
                items
                    .observe(PlanId("g"))
                    .first()
                    .single()
                    .title,
            )
            assertEquals(2, group.observePeople(PlanId("g")).first().size)
            assertEquals(
                5_000L,
                group
                    .observeFund(PlanId("g"))
                    .first()
                    .single()
                    .cents,
            )
            assertEquals(
                300L,
                group
                    .observePairSettlements(PlanId("g"))
                    .first()
                    .single()
                    .cents,
            )
            assertEquals(
                mapOf("food" to 20_000L),
                (plans.getTripCategoryPlans(PlanId("g")) as com.arduia.expense.data.Result.Success<Map<String, Long>>).data,
            )
        }
}
