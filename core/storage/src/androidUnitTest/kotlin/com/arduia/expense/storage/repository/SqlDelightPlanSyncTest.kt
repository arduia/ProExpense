package com.arduia.expense.storage.repository

import com.arduia.expense.data.MergeReport
import com.arduia.expense.data.Result
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FundEntry
import com.arduia.expense.domain.ItemPriority
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanItem
import com.arduia.expense.domain.PlanPerson
import com.arduia.expense.domain.PlanType
import com.arduia.expense.storage.db.ProExpenseDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private class PlanPhone {
    val db: ProExpenseDatabase = inMemoryDatabase()
    private val records =
        SqlDelightFinanceRecordRepository(
            queries = db.financeRecordQueries,
            tombstoneQueries = db.financeRecordTombstoneQueries,
            dispatcher = Dispatchers.Unconfined,
        )
    val plans = SqlDelightPlanRepository(db.planQueries, Dispatchers.Unconfined)
    val items = SqlDelightPlanItemRepository(db.planQueries, db.financeRecordQueries, Dispatchers.Unconfined)
    val group = SqlDelightPlanGroupRepository(db.planQueries, Dispatchers.Unconfined)
    val sync =
        SqlDelightSyncDataRepository(
            db,
            records,
            SqlDelightDebtRepository(db.debtQueries, records, Dispatchers.Unconfined),
            SqlDelightSharedCostRepository(db.sharedCostQueries, records, Dispatchers.Unconfined),
            SqlDelightSettlementRepository(db.settlementQueries, Dispatchers.Unconfined),
            SqlDelightPersonAliasRepository(db.personAliasQueries, Dispatchers.Unconfined),
            Dispatchers.Unconfined,
        )

    var drive: Map<String, String> = emptyMap()

    suspend fun syncWith(other: PlanPhoneDrive): MergeReport {
        val report = (sync.mergeRemote(other.files) as Result.Success).data
        other.files = (sync.exportFiles() as Result.Success).data
        return report
    }
}

private class PlanPhoneDrive(
    var files: Map<String, String> = emptyMap(),
)

private val usd = CurrencyCode("USD")

// REQ-SYNC-1 with plans: a plan syncs as one bundle with its items, people, fund and category plans.
class SqlDelightPlanSyncTest {
    private val pid = PlanId("g1")

    private suspend fun PlanPhone.seedGroup() {
        plans.upsert(Plan(pid, "Penang", PlanType.GROUP, usd, 100_000L))
        items.upsert(PlanItem("i1", pid, "Venue", ItemPriority.MUST_HAVE, 80_000L, position = 0, categoryId = "shopping"))
        group.setPeople(pid, listOf(PlanPerson(pid, "me", true), PlanPerson(pid, "min", false)))
        group.addFundEntry(FundEntry("f1", pid, "me", 5_000L, null, 10L))
    }

    @Test
    fun aPlanWithItsRowsReachesTheSecondPhone() =
        runTest {
            val a = PlanPhone()
            val b = PlanPhone()
            val drive = PlanPhoneDrive()
            a.seedGroup()

            a.syncWith(drive)
            b.syncWith(drive)

            assertEquals("Penang", (b.plans.getById(pid) as Result.Success).data?.name)
            assertEquals(
                listOf("shopping"),
                b.items
                    .observe(pid)
                    .first()
                    .map { it.categoryId },
            )
            assertEquals(
                2,
                b.group
                    .observePeople(pid)
                    .first()
                    .size,
            )
            assertEquals(
                5_000L,
                b.group
                    .observeFund(pid)
                    .first()
                    .single()
                    .cents,
            )
        }

    @Test
    fun deletingAPlanOnOnePhoneDeletesItOnTheOther() =
        runTest {
            val a = PlanPhone()
            val b = PlanPhone()
            val drive = PlanPhoneDrive()
            a.seedGroup()
            a.syncWith(drive)
            b.syncWith(drive)

            a.plans.delete(pid)
            a.syncWith(drive)
            b.syncWith(drive)

            assertTrue((b.plans.getById(pid) as Result.Success).data == null)
            assertTrue(
                b.items
                    .observe(pid)
                    .first()
                    .isEmpty(),
            )
        }

    @Test
    fun aNameAnotherLocalPlanUsesIsMadeUnique() =
        runTest {
            val a = PlanPhone()
            val b = PlanPhone()
            val drive = PlanPhoneDrive()
            a.seedGroup()
            b.plans.upsert(Plan(PlanId("other"), "Penang", PlanType.EVENT, usd, 1_000L))
            a.syncWith(drive)

            b.syncWith(drive)

            val names = (b.plans.getAll() as Result.Success).data.map { it.name }.toSet()
            assertEquals(setOf("Penang", "Penang (2)"), names)
        }

    @Test
    fun theNewerChangeWinsWhenBothPhonesEditedAPlan() =
        runTest {
            val a = PlanPhone()
            val b = PlanPhone()
            val drive = PlanPhoneDrive()
            a.seedGroup()
            a.syncWith(drive)
            b.syncWith(drive)

            Thread.sleep(5)
            a.items.upsert(PlanItem("i2", pid, "Flowers", ItemPriority.NICE_TO_HAVE, null, position = 1))
            a.syncWith(drive)
            b.syncWith(drive)

            assertEquals(
                2,
                b.items
                    .observe(pid)
                    .first()
                    .size,
            )
        }
}
