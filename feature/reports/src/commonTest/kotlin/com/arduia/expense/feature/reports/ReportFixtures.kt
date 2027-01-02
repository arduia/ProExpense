package com.arduia.expense.feature.reports

import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.domain.LoanId
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.Participant
import com.arduia.expense.domain.ParticipantId
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanType
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.RepeatFrequency
import com.arduia.expense.domain.RepeatRule
import com.arduia.expense.domain.RepeatRuleId
import com.arduia.expense.domain.SharedCost
import com.arduia.expense.domain.SharedCostId
import com.arduia.expense.domain.SplitStrategy
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

internal val zone = TimeZone.of("America/New_York")
internal const val SUNDAY = 7
internal const val MONDAY = 1

private const val NOON = 12
private var nextId = 0

internal fun millis(
    day: String,
    hour: Int = NOON,
): Long {
    val date = LocalDate.parse(day)
    return LocalDateTime(date.year, date.monthNumber, date.dayOfMonth, hour, 0)
        .toInstant(zone)
        .toEpochMilliseconds()
}

internal fun usd(cents: Long) = Money(Amount(cents), CurrencyCode("USD"))

internal fun baht(cents: Long) = Money(Amount(cents), CurrencyCode("THB"))

/** A spending of [dollars] on [day]. */
internal fun spent(
    day: String,
    dollars: Long,
    category: String = "food",
    link: RecordLink = RecordLink.None,
    note: String? = null,
    id: String = "r${nextId++}",
): FinanceRecord = entry(day, usd(dollars * 100), category, link, note, id)

internal fun entry(
    day: String,
    home: Money,
    category: String = "food",
    link: RecordLink = RecordLink.None,
    note: String? = null,
    id: String = "r${nextId++}",
    type: RecordType = RecordType.EXPENSE,
    original: Money = home,
) = FinanceRecord(
    id = RecordId(id),
    money = original,
    homeCurrencyMoney = home,
    categoryId = CategoryId(category),
    type = type,
    note = note,
    recordedAtEpochMillis = millis(day),
    link = link,
)

internal fun income(
    day: String,
    dollars: Long,
) = entry(day, usd(dollars * 100), "salary", type = RecordType.INCOME)

internal fun loan(
    day: String,
    person: String,
    dollars: Long,
    direction: LoanDirection = LoanDirection.OWED_TO_ME,
) = Loan(
    id = LoanId("d${nextId++}"),
    personName = person,
    money = usd(dollars * 100),
    direction = direction,
    recordedAtEpochMillis = millis(day),
)

internal fun sharedBill(
    day: String,
    title: String,
    dollars: Long,
    vararg people: String,
) = SharedCost(
    id = SharedCostId("s${nextId++}"),
    title = title,
    total = usd(dollars * 100),
    participants = (listOf("You") + people).mapIndexed { i, name -> Participant(ParticipantId("$day-$title-$i"), name) },
    splitStrategy = SplitStrategy.EqualSplit,
    recordedAtEpochMillis = millis(day),
)

internal fun monthlyBill(
    source: FinanceRecord,
    day: Int,
) = RepeatRule(
    id = RepeatRuleId("rule-${source.id.value}"),
    sourceRecordId = source.id,
    money = source.money,
    categoryId = source.categoryId,
    note = source.note,
    frequency = RepeatFrequency.MONTHLY,
    anchorDay = day,
    anchorMonth = null,
    nextDueEpochDay = LocalDate.parse("2026-06-01").toEpochDays().toLong(),
)

internal fun trip(
    id: String,
    name: String,
    start: String?,
    end: String?,
    dollars: Long?,
    type: PlanType = PlanType.TRIP,
    currency: String = "USD",
) = Plan(
    id = PlanId(id),
    name = name,
    type = type,
    currency = CurrencyCode(currency),
    limitCents = dollars?.times(100),
    startDate = start,
    endDate = end,
)

internal fun inPlan(
    id: String,
    personal: Boolean = true,
) = RecordLink.ToPlan(PlanId(id), personal)

internal fun day(iso: String) = LocalDate.parse(iso)

internal val mayTotals =
    listOf(
        40L,
        33,
        0,
        58,
        64,
        0,
        84,
        38,
        61,
        28,
        118,
        24,
        0,
        62,
        48,
        63,
        0,
        36,
        92,
        30,
        66,
        58,
        34,
        0,
        55,
        28,
        22,
        52,
        0,
        31,
        22,
    )

/** The month every approved picture shows: 1,247 spent on 25 days of May 2026. */
internal val mayRecords: List<FinanceRecord> =
    mayTotals.mapIndexedNotNull { index, dollars ->
        if (dollars == 0L) null else spent("2026-05-${(index + 1).toString().padStart(2, '0')}", dollars, id = "may$index")
    }

internal fun reportOf(
    sources: ReportSources,
    period: ReportPeriod,
    today: String = "2026-05-31",
): Report = ReportBuilder.build(ReportInputs(sources, day(today), zone), period)
