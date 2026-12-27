package com.arduia.expense.ui.home

import com.arduia.expense.data.RepeatRuleRepository
import com.arduia.expense.data.Result
import com.arduia.expense.date.CalendarStart
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.domain.LoanId
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.PersonLedger
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanType
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.RepeatFrequency
import com.arduia.expense.domain.RepeatRule
import com.arduia.expense.domain.RepeatRuleId
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.Calendar

/** Rules held in memory; [loaded] and [saveGate] let a test hold the in-between states open. */
internal class GatedRepeatRuleRepository(
    rules: List<RepeatRule>,
) : RepeatRuleRepository {
    val state = MutableStateFlow(rules)
    var saveGate: CompletableDeferred<Unit>? = null
    var failWrites = false

    override fun observeActive(): Flow<List<RepeatRule>> =
        state.map { list ->
            list.filter { it.isActive }.sortedBy { it.nextDueEpochDay }
        }

    override suspend fun getAll(): Result<List<RepeatRule>> = Result.Success(state.value)

    override suspend fun getById(id: RepeatRuleId): Result<RepeatRule?> {
        val rule = state.value.firstOrNull { it.id == id }
        return Result.Success(rule)
    }

    override suspend fun getForRecord(recordId: RecordId): Result<RepeatRule?> =
        Result.Success(state.value.firstOrNull { it.sourceRecordId == recordId && it.isActive })

    override suspend fun upsert(rule: RepeatRule): Result<Unit> {
        state.value = state.value.filterNot { it.id == rule.id } + rule
        return Result.Success(Unit)
    }

    override suspend fun setNextDue(
        id: RepeatRuleId,
        nextDueEpochDay: Long,
    ): Result<Unit> {
        saveGate?.await()
        if (failWrites) return Result.Error("disk full")
        state.value = state.value.map { if (it.id == id) it.copy(nextDueEpochDay = nextDueEpochDay) else it }
        return Result.Success(Unit)
    }

    override suspend fun stop(id: RepeatRuleId): Result<Unit> {
        state.value = state.value.map { if (it.id == id) it.copy(isActive = false) else it }
        return Result.Success(Unit)
    }

    override suspend fun stopForRecord(recordId: RecordId): Result<Unit> {
        state.value = state.value.map { if (it.sourceRecordId == recordId) it.copy(isActive = false) else it }
        return Result.Success(Unit)
    }
}

private const val TEST_YEAR = 2022

/** Wednesday, May 25 2022: six days are left in the month. */
internal fun at(
    day: Int,
    month: Int = Calendar.MAY,
    hour: Int = 12,
): Calendar =
    Calendar.getInstance().apply {
        set(TEST_YEAR, month, day, hour, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }

internal fun epochDay(
    day: Int,
    month: Int = Calendar.MAY,
): Long = at(day, month).toLocalDate().toEpochDays().toLong()

internal fun money(
    cents: Long,
    currency: String = "USD",
) = Money(Amount(cents), CurrencyCode(currency))

internal fun testRule(
    id: String,
    nextDue: Long,
    amount: Money = money(1_000),
    record: String? = "rec-$id",
    anchorDay: Int = 1,
) = RepeatRule(
    id = RepeatRuleId(id),
    sourceRecordId = record?.let(::RecordId),
    money = amount,
    categoryId = CategoryId("home"),
    note = id,
    frequency = RepeatFrequency.MONTHLY,
    anchorDay = anchorDay,
    anchorMonth = null,
    nextDueEpochDay = nextDue,
)

internal fun testRecord(
    id: String,
    cents: Long,
    time: Calendar = at(25),
    type: RecordType = RecordType.EXPENSE,
    link: RecordLink = RecordLink.None,
    paid: Money = money(cents),
) = FinanceRecord(
    id = RecordId(id),
    money = paid,
    homeCurrencyMoney = money(cents),
    categoryId = CategoryId("food"),
    type = type,
    note = id,
    recordedAtEpochMillis = time.timeInMillis,
    link = link,
)

internal fun testLoan(
    id: String,
    person: String,
    amount: Money = money(4_500),
    direction: LoanDirection = LoanDirection.OWED_TO_ME,
    time: Calendar = at(25),
) = Loan(LoanId(id), person, amount, direction, recordedAtEpochMillis = time.timeInMillis)

internal fun ledgerOf(vararg loans: Loan): PersonLedger = PersonLedger.build(emptyList(), loans.toList(), emptyList())

internal fun testTrip(
    id: String = "bali",
    end: String = "2022-06-05",
    limitCents: Long? = null,
) = Plan(
    id = PlanId(id),
    name = "$id trip",
    type = PlanType.TRIP,
    currency = CurrencyCode("USD"),
    limitCents = limitCents,
    startDate = "2022-05-22",
    endDate = end,
)

/** C1: $1,400 budget, $598.01 spent and $659.99 of bills until the end of May. */
internal fun loadedInputs() =
    HomeInputs(
        records = listOf(testRecord("groceries", 1_420), testRecord("earlier", 58_381, at(3))),
        loans = emptyList(),
        rules =
            listOf(
                testRule("rent", epochDay(25), money(65_000), anchorDay = 25),
                testRule("stream", epochDay(28), money(999), anchorDay = 28),
            ),
        plans = emptyList(),
        rates = emptyList(),
        budget = HomeBudget(money(140_000)),
        calendarStart = CalendarStart(firstDayOfWeek = 1),
    )
