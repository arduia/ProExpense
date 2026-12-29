package com.arduia.expense.storage.repository

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.arduia.expense.data.FriendDraft
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.Category
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.EventId
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.FundEntry
import com.arduia.expense.domain.FundPayment
import com.arduia.expense.domain.ItemPriority
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.domain.LoanId
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.Participant
import com.arduia.expense.domain.ParticipantId
import com.arduia.expense.domain.PersonAlias
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanItem
import com.arduia.expense.domain.PlanPerson
import com.arduia.expense.domain.PlanRate
import com.arduia.expense.domain.PlanStatus
import com.arduia.expense.domain.PlanType
import com.arduia.expense.domain.ProfilePicture
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.RepeatFrequency
import com.arduia.expense.domain.RepeatRule
import com.arduia.expense.domain.RepeatRuleId
import com.arduia.expense.domain.Settlement
import com.arduia.expense.domain.SettlementDirection
import com.arduia.expense.domain.SharedCost
import com.arduia.expense.domain.SharedCostId
import com.arduia.expense.domain.SplitStrategy
import com.arduia.expense.storage.PlatformKeyValueStore
import com.arduia.expense.storage.ProExpenseStorage
import com.arduia.expense.storage.db.ProExpenseDatabase
import kotlinx.coroutines.Dispatchers.Unconfined

internal class MapKeyValueStore(
    val values: MutableMap<String, Any> = mutableMapOf(),
) : PlatformKeyValueStore {
    override fun getString(key: String) = values[key] as? String

    override fun putString(
        key: String,
        value: String,
    ) {
        values[key] = value
    }

    override fun getBoolean(
        key: String,
        default: Boolean,
    ) = values[key] as? Boolean ?: default

    override fun putBoolean(
        key: String,
        value: Boolean,
    ) {
        values[key] = value
    }

    override fun remove(key: String) {
        values -= key
    }
}

internal fun <T> value(result: Result<T>): T =
    when (result) {
        is Result.Success -> result.data
        is Result.Error -> throw AssertionError(result.message, result.cause)
    }

/** The app's own storage over a real database, and one entry of every kind with [fill]. */
internal class FullPhone(
    val driver: SqlDriver = emptyDriver(),
) {
    val keyValues = MapKeyValueStore()
    val storage = ProExpenseStorage.create(driver, keyValues, dispatcher = Unconfined)
    val database: ProExpenseDatabase get() = storage.database

    private val usd = CurrencyCode("USD")
    private val eur = CurrencyCode("EUR")

    private fun dollars(cents: Long) = Money(Amount(cents), usd)

    private fun record(
        id: String,
        cents: Long,
        link: RecordLink = RecordLink.None,
        category: String = "food",
        home: Money = dollars(cents),
    ) = FinanceRecord(
        id = RecordId(id),
        money = if (home.amount.valueInCents == cents) dollars(cents) else Money(Amount(cents), eur),
        homeCurrencyMoney = home,
        categoryId = CategoryId(category),
        type = RecordType.EXPENSE,
        note = "Note of $id, \"quoted\"\nsecond line",
        recordedAtEpochMillis = 1_000,
        link = link,
    )

    suspend fun fill() {
        storage.seedDefaultCategories()
        value(storage.categoryRepository.upsert(PETS))
        fillPeople()
        fillPlan()
        value(storage.financeRecordRepository.upsert(record("lunch", 1_250, category = "pets")))
        value(storage.financeRecordRepository.upsert(record("on-trip", 4_000, RecordLink.ToPlan(TRIP))))
        value(storage.planItemRepository.upsert(item("i1", record = "on-trip")))
        value(storage.planItemRepository.upsert(item("i2", record = null)))
        value(storage.planGroupRepository.addFundPayment(FundPayment("on-trip", TRIP, 1_000)))
        value(storage.repeatRuleRepository.upsert(RENT))
        value(storage.recentSearchRepository.remember("rent"))
        // The app does this at every start.
        value(storage.friendRepository.linkAll())
        fillSettings()
    }

    private suspend fun fillPeople() {
        value(storage.friendRepository.create(FriendDraft("Aiko", 3, "0812", "a@b.co", "classmate"), byteArrayOf(9, 8, 7)))
        value(storage.loanRepository.upsert(loan("loan", recordAsTransaction = true)))
        value(storage.loanRepository.upsert(loan("old-loan", recordAsTransaction = false)))
        val me = Participant(ParticipantId("me"), "You")
        val aiko = Participant(ParticipantId("a"), "Aiko")
        value(
            storage.sharedCostRepository.update(
                SharedCost(
                    id = SharedCostId("dinner"),
                    title = "Dinner",
                    total = Money(Amount(9_000), eur),
                    participants = listOf(me, aiko),
                    splitStrategy = SplitStrategy.EqualSplit,
                    recordedAtEpochMillis = 2_000,
                    recordAsTransaction = true,
                    payerId = aiko.id,
                    settledParticipantIds = setOf(aiko.id),
                    eventId = EventId(TRIP.value),
                ),
            ),
        )
        // The user corrected the expense of the split: another category, and what it was in their own currency.
        val corrected = record("dinner", 9_000, RecordLink.ToSharedCost(SharedCostId("dinner")), "pets", dollars(9_900))
        value(storage.financeRecordRepository.upsert(corrected))
        value(storage.settlementRepository.record(payback("payback")))
        value(storage.personAliasRepository.answer(PersonAlias("aiko", "aiko s.", true)))
    }

    private suspend fun fillPlan() {
        value(storage.planRepository.upsert(plan(TRIP, "Bali")))
        value(storage.planRepository.setRate(PlanRate(TRIP, eur, 1_100_000)))
        value(storage.planRepository.setTripCategoryPlans(TRIP, mapOf("food" to 20_000)))
        val people = listOf(PlanPerson(TRIP, "me", true), PlanPerson(TRIP, "aiko"))
        value(storage.planGroupRepository.setPeople(TRIP, people))
        value(storage.planGroupRepository.addFundEntry(FundEntry("f1", TRIP, "aiko", 5_000, null, 9)))
        value(storage.planGroupRepository.addFundEntry(FundEntry("f2", TRIP, "aiko", 700, null, 10)))
    }

    private suspend fun fillSettings() {
        value(storage.profileRepository.saveProfile("Maya", ProfilePicture.Photo(byteArrayOf(1, 2, 3))))
        // A budget from before the home currency was changed is kept, and stays known (REQ-SYNC-3 R41).
        storage.appMetaStore.update { it.copy(monthlyBudgetCents = 50_000) }
        storage.appMetaStore.update {
            it.copy(
                monthlyBudgetCents = 150_000,
                homeCurrencyCode = "THB",
                defaultCategoryId = "pets",
                weekStartsOn = "monday",
                monthStartsOn = 25,
                taxEnabled = true,
                taxBasisPoints = 700,
                taxCategoryIds = "shopping,pets",
            )
        }
    }

    fun plan(
        id: PlanId,
        name: String,
    ) = Plan(
        id = id,
        name = name,
        type = PlanType.GROUP,
        currency = usd,
        limitCents = 90_000,
        startDate = "2026-05-12",
        endDate = "2026-05-26",
        tripCurrency = eur,
        status = PlanStatus.CLOSED,
        createdAtEpochMillis = 100,
        closedAtEpochMillis = 200,
        description = "Villa with friends",
    )

    private fun item(
        id: String,
        record: String?,
    ) = PlanItem(id, TRIP, "Villa $id", ItemPriority.NICE_TO_HAVE, 1_234, record != null, record, 1, "pets")

    private fun loan(
        id: String,
        recordAsTransaction: Boolean,
    ) = Loan(
        id = LoanId(id),
        personName = "Sam $id",
        money = dollars(300),
        direction = LoanDirection.OWED_TO_ME,
        dueEpochMillis = 77,
        isSettled = !recordAsTransaction,
        note = "for the bus",
        recordedAtEpochMillis = 50,
        recordAsTransaction = recordAsTransaction,
    )

    private fun payback(id: String) = Settlement(id, "aiko", dollars(100), SettlementDirection.THEY_PAID_ME, 7, "cash")

    companion object {
        val TRIP = PlanId("bali")
        val PETS = Category(CategoryId("pets"), "Pets", true, 9, "paw", "health", RecordType.EXPENSE)
        val RENT =
            RepeatRule(
                id = RepeatRuleId("rule"),
                sourceRecordId = RecordId("lunch"),
                money = Money(Amount(65_000), CurrencyCode("USD")),
                categoryId = PETS.id,
                note = "Rent",
                frequency = RepeatFrequency.YEARLY,
                anchorDay = 31,
                anchorMonth = 12,
                nextDueEpochDay = 20_454,
                isActive = true,
            )

        fun emptyDriver() = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { inMemoryDatabase(it) }
    }
}
