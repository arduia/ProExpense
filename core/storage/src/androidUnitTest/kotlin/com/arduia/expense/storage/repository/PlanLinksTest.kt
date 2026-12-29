package com.arduia.expense.storage.repository

import com.arduia.expense.data.DataKind
import com.arduia.expense.data.FriendDeleteResult
import com.arduia.expense.data.FriendDraft
import com.arduia.expense.data.FriendSaveResult
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.FundEntry
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanItem
import com.arduia.expense.domain.PlanPerson
import com.arduia.expense.domain.PlanRate
import com.arduia.expense.domain.PlanType
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.Settlement
import com.arduia.expense.domain.SettlementDirection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val usd = CurrencyCode("USD")
private val thb = CurrencyCode("THB")
private val p1 = PlanId("p1")
private val p2 = PlanId("p2")

private fun <T> ok(result: Result<T>): T = (result as Result.Success).data

private class LinkPhone {
    val db = inMemoryDatabase()
    val records =
        SqlDelightFinanceRecordRepository(db, Dispatchers.Unconfined)
    val plans = SqlDelightPlanRepository(db, Dispatchers.Unconfined)
    val items = SqlDelightPlanItemRepository(db, Dispatchers.Unconfined)
    val group = SqlDelightPlanGroupRepository(db, Dispatchers.Unconfined)
    val settlements = SqlDelightSettlementRepository(db, Dispatchers.Unconfined)
    val friends = SqlDelightFriendRepository(db, Dispatchers.Unconfined)

    suspend fun seedPlans() {
        plans.upsert(Plan(p1, "Penang", PlanType.GROUP, usd, 100_000L))
        plans.upsert(Plan(p2, "Wedding", PlanType.EVENT, usd, 200_000L))
    }

    suspend fun expense(
        id: String,
        link: RecordLink,
    ) = records.upsert(
        FinanceRecord(
            id = RecordId(id),
            money = Money(Amount(5_000), usd),
            homeCurrencyMoney = Money(Amount(5_000), usd),
            categoryId = CategoryId("food"),
            type = RecordType.EXPENSE,
            note = null,
            recordedAtEpochMillis = 1_000,
            link = link,
        ),
    )

    suspend fun item() = items.observe(p1).first().single()

    suspend fun settlement(id: String) =
        settlements.record(Settlement(id, "min", Money(Amount(100), usd), SettlementDirection.THEY_PAID_ME, 1L))

    suspend fun settlementIds() = ok(settlements.getAll()).map { it.id }

    fun tombstones() =
        db.syncQueries
            .selectDeletedSettlements()
            .executeAsList()
            .map { "SETTLEMENT" to it.id } +
            db.syncQueries
                .selectDeletedPlans()
                .executeAsList()
                .map { "PLAN" to it.id }
}

// REQ-PLN-5 R11, R15, R16, R19, R20 · C3, C4, C9, C10, C12
class PlanLinksTest {
    @Test
    fun deletingTheExpenseReleasesTheItemAndKeepsItsTick() =
        runTest {
            val phone = LinkPhone()
            phone.seedPlans()
            phone.expense("r1", RecordLink.ToPlan(p1))
            phone.items.upsert(PlanItem("i1", p1, "Venue", bought = true, linkedRecordId = "r1"))

            phone.records.delete(RecordId("r1"))

            assertNull(phone.item().linkedRecordId)
            assertTrue(phone.item().bought)
        }

    @Test
    fun movingTheExpenseToAnotherPlanReleasesTheItem() =
        runTest {
            val phone = LinkPhone()
            phone.seedPlans()
            phone.expense("r1", RecordLink.ToPlan(p1))
            phone.items.upsert(PlanItem("i1", p1, "Venue", bought = true, linkedRecordId = "r1"))

            phone.expense("r1", RecordLink.ToPlan(p1))
            assertEquals("r1", phone.item().linkedRecordId)
            phone.expense("r1", RecordLink.ToPlan(p2))

            assertNull(phone.item().linkedRecordId)
        }

    @Test
    fun repairReleasesLinksToExpensesThatAreGone() =
        runTest {
            val phone = LinkPhone()
            phone.seedPlans()
            phone.items.upsert(PlanItem("i1", p1, "Venue", bought = true, linkedRecordId = "missing"))

            phone.plans.repair()

            assertNull(phone.item().linkedRecordId)
        }

    @Test
    fun repairRemovesFundMoneyFromRepaymentsButNotTheFundOrRealRepayments() =
        runTest {
            val phone = LinkPhone()
            phone.seedPlans()
            phone.settlement("fund-s")
            phone.settlement("real-s")
            phone.group.addFundEntry(FundEntry("f1", p1, "min", 100, "fund-s", 1))

            phone.plans.repair()
            phone.plans.repair()

            assertEquals(listOf("real-s"), phone.settlementIds())
            assertEquals(
                100L,
                phone.group
                    .observeFund(p1)
                    .first()
                    .single()
                    .cents,
            )
            assertNull(
                phone.group
                    .observeFund(p1)
                    .first()
                    .single()
                    .settlementId,
            )
            assertTrue(("SETTLEMENT" to "fund-s") in phone.tombstones())
        }

    @Test
    fun aRestoredSettlementClearsItsTombstone() =
        runTest {
            val phone = LinkPhone()
            phone.settlement("s1")
            phone.db.settlementQueries.deleteSettlement("s1")
            phone.settlement("s1")
            assertTrue(phone.tombstones().isEmpty())
        }

    @Test
    fun renamingAFriendKeepsThemInTheirPlansAndTheyCannotBeDeleted() =
        runTest {
            val phone = LinkPhone()
            phone.seedPlans()
            val friend = (ok(phone.friends.create(FriendDraft("Min"))) as FriendSaveResult.Saved).friend
            phone.group.setPeople(p1, listOf(PlanPerson(p1, "me", true), PlanPerson(p1, "min")))
            phone.group.addFundEntry(FundEntry("f1", p1, "min", 100, null, 1))

            ok(phone.friends.update(friend.id, FriendDraft("Min Thu")))

            assertEquals(
                listOf("me", "min thu"),
                phone.group
                    .observePeople(p1)
                    .first()
                    .map { it.personKey }
                    .sorted(),
            )
            assertEquals(
                "min thu",
                phone.group
                    .observeFund(p1)
                    .first()
                    .single()
                    .personKey,
            )
            assertEquals(FriendDeleteResult.HasRecords(1), ok(phone.friends.delete(friend.id)))
        }

    @Test
    fun deletingACategoryDropsItsTripBudgetRows() =
        runTest {
            val phone = LinkPhone()
            phone.seedPlans()
            phone.plans.setTripCategoryPlans(p1, mapOf("food" to 10, "stay" to 20))

            SqlDelightCategoryRepository(phone.db, Dispatchers.Unconfined)
                .delete(CategoryId("food"))

            assertEquals(mapOf("stay" to 20L), ok(phone.plans.getTripCategoryPlans(p1)))
        }

    @Test
    fun aRateIsReplacedPerCurrencyAndLeavesWithThePlan() =
        runTest {
            val phone = LinkPhone()
            phone.seedPlans()
            phone.plans.setRate(PlanRate(p1, thb, 28_000))
            phone.plans.setRate(PlanRate(p1, thb, 30_000))

            assertEquals(listOf(PlanRate(p1, thb, 30_000)), phone.plans.observeRates(p1).first())
            phone.plans.delete(p1)
            assertTrue(
                phone.plans
                    .observeAllRates()
                    .first()
                    .isEmpty(),
            )
        }

    @Test
    fun ratesSurviveAGroupedExportAndImport() =
        runTest {
            val phone = LinkPhone()
            phone.seedPlans()
            phone.plans.setRate(PlanRate(p1, thb, 28_000))
            val io =
                SqlDelightImportExportRepository(
                    phone.db,
                    phone.records,
                    SqlDelightLoanRepository(phone.db, phone.records, Dispatchers.Unconfined),
                    SqlDelightSharedCostRepository(phone.db, phone.records, Dispatchers.Unconfined),
                    planRepository = phone.plans,
                    dispatcher = Dispatchers.Unconfined,
                )

            val files = ok(io.exportGrouped())
            SqlDelightClearDataRepository(phone.db, Dispatchers.Unconfined).clear(setOf(DataKind.PLANS))
            io.restore(files, withSettings = false)

            assertEquals(listOf(PlanRate(p1, thb, 28_000)), phone.plans.observeRates(p1).first())
        }

    private fun io(phone: LinkPhone) =
        SqlDelightImportExportRepository(
            phone.db,
            phone.records,
            SqlDelightLoanRepository(phone.db, phone.records, Dispatchers.Unconfined),
            SqlDelightSharedCostRepository(phone.db, phone.records, Dispatchers.Unconfined),
            planRepository = phone.plans,
            dispatcher = Dispatchers.Unconfined,
        )

    private suspend fun LinkPhone.description(): String? = ok(plans.getById(p1))?.description

    // REQ-PLN-6 R9, C11
    @Test
    fun aDescriptionSurvivesAnExportAndImportUnchanged() =
        runTest {
            val text = "Hall 2, \"North\" wing\nGate 20B; ask for Nina \uD83C\uDF88"
            val phone = LinkPhone()
            phone.plans.upsert(Plan(p1, "Wedding", PlanType.EVENT, usd, 100L, description = text))

            val files = ok(io(phone).exportGrouped())
            SqlDelightClearDataRepository(phone.db, Dispatchers.Unconfined).clear(setOf(DataKind.PLANS))
            assertNull(phone.description())
            io(phone).restore(files, withSettings = false)

            assertEquals(text, phone.description())
        }

    // REQ-PLN-6 R9, C12
    @Test
    fun aFileWithoutDescriptionsKeepsTheOneAlreadyHere() =
        runTest {
            val phone = LinkPhone()
            phone.plans.upsert(Plan(p1, "Wedding", PlanType.EVENT, usd, 100L))
            val older = ok(io(phone).exportGrouped()).mapValues { it.value.replace(",description", "") }
            phone.plans.upsert(Plan(p1, "Wedding", PlanType.EVENT, usd, 100L, description = "Hall 2"))
            io(phone).restore(older, withSettings = false)
            assertEquals("Hall 2", phone.description())

            val fresh = LinkPhone()
            io(fresh).restore(older, withSettings = false)
            assertEquals("Wedding", ok(fresh.plans.getById(p1))?.name)
            assertNull(fresh.description())
        }

    @Test
    fun aBundleWithoutTheRatesColumnIsReadAsRatesUnknown() {
        val bundle =
            PlanBundle(
                Plan(p1, "Penang", PlanType.TRIP, usd),
                emptyList(),
                emptyList(),
                emptyList(),
                emptyList(),
                emptyMap(),
            )
        val csv = PlanSyncCsv.toCsv(listOf(bundle), emptyMap())
        val older = csv.substringBeforeLast(",\"plan_id,currency_code")

        assertNull(PlanSyncCsv.parse(older).single().rates)
        assertEquals(emptyList(), PlanSyncCsv.parse(csv).single().rates)
    }
}
