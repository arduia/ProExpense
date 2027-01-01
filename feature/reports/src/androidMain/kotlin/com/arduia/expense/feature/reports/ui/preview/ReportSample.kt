package com.arduia.expense.feature.reports.ui.preview

import androidx.compose.runtime.getValue
import com.arduia.expense.date.CalendarStart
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
import com.arduia.expense.feature.reports.DownloadForm
import com.arduia.expense.feature.reports.DownloadUiState
import com.arduia.expense.feature.reports.ReportBuilder
import com.arduia.expense.feature.reports.ReportChip
import com.arduia.expense.feature.reports.ReportInputs
import com.arduia.expense.feature.reports.ReportOptions
import com.arduia.expense.feature.reports.ReportPeopleSources
import com.arduia.expense.feature.reports.ReportPeriod
import com.arduia.expense.feature.reports.ReportSources
import com.arduia.expense.feature.reports.ReportTab
import com.arduia.expense.feature.reports.ReportsPage
import com.arduia.expense.feature.reports.ReportsUiState
import com.arduia.expense.feature.reports.dates
import com.arduia.expense.feature.reports.downloadContent
import com.arduia.expense.feature.reports.words.CENTS
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus

/** month day category dollars plan baht note — the entries behind the approved designs, so previews show true sums. */
private const val ENTRIES = """
    1 20 food 206 - - Groceries
    1 20 transport 140 - - Bus
    1 20 shopping 104 - - Shirt
    1 20 bills 70 - - Internet
    1 20 entertainment 70 - - Cinema
    1 9 food 203 - - Lunch
    1 9 transport 141 - - Taxi
    1 9 shopping 104 - - Books
    1 9 bills 71 - - Phone
    1 9 entertainment 71 - - Concert
    2 6 food 185 - - Coffee
    2 6 transport 126 - - Metro
    2 6 shopping 93 - - Gift
    2 6 bills 63 - - Water
    2 6 entertainment 63 - - Game
    2 21 food 183 - - Dinner
    2 21 transport 126 - - Fuel
    2 21 shopping 93 - - Socks
    2 21 bills 64 - - Power
    2 21 entertainment 64 - - Music
    3 8 food 190 - - Bakery
    3 8 transport 132 - - Bus
    3 8 shopping 97 - - Running shoes
    3 8 bills 66 - - Internet
    3 8 entertainment 66 - - Museum
    3 16 food 171 - - Groceries
    3 16 transport 120 - - Taxi
    3 16 shopping 89 - - Shirt
    3 16 bills 60 - - Phone
    3 16 entertainment 60 - - Cinema
    3 29 food 86 - - Lunch
    3 29 transport 60 - - Metro
    3 29 shopping 44 - - Books
    3 29 bills 30 - - Water
    3 29 entertainment 30 - - Concert
    4 6 food 135 - - Coffee
    4 6 transport 96 - - Fuel
    4 6 shopping 71 - - Gift
    4 6 bills 49 - - Power
    4 6 entertainment 49 - - Game
    4 15 food 110 - - Dinner
    4 15 transport 80 - - Bus
    4 15 shopping 60 - - Socks
    4 15 bills 41 - - Internet
    4 15 entertainment 41 - - Music
    4 20 food 45 - - Bakery
    4 21 food 30 - - Groceries
    4 23 food 38 - - Lunch
    4 24 food 26 - - Coffee
    4 25 food 52 - - Dinner
    4 27 entertainment 84 - - Museum
    4 28 food 41 - - Bakery
    4 30 food 31 - - Groceries
    4 30 entertainment 15 - - Cinema
    4 30 transport 7 - - Taxi
    4 30 shopping 1 - - Running shoes
    5 1 food 2 - - Lunch
    5 1 shopping 38 - - Shirt
    5 2 entertainment 28 - - Concert
    5 2 food 5 - - Coffee
    5 4 food 35 - - Dinner
    5 4 transport 23 - - Metro
    5 5 bills 64 - - Internet
    5 7 transport 84 - - Fuel
    5 8 food 4 trip - Bakery
    5 8 transport 34 trip 1240 Airport train
    5 9 food 15 trip 540 Noodles
    5 9 shopping 36 trip - Books
    5 9 transport 10 trip 370 Tuk tuk
    5 10 food 3 trip - Groceries
    5 10 food 11 trip - Lunch
    5 10 transport 14 trip - Bus
    5 11 food 14 trip 510 Lunch
    5 11 shopping 96 - - Running shoes
    5 11 transport 8 trip 290 Bus
    5 12 transport 24 trip - Taxi
    5 14 food 62 - - Coffee
    5 15 bills 48 - - Phone
    5 16 entertainment 4 - - Game
    5 16 food 34 - - Dinner
    5 16 transport 25 - - Metro
    5 18 entertainment 36 - - Music
    5 19 food 84 - - Bakery
    5 19 shopping 8 - - Gift
    5 20 food 3 - - Groceries
    5 20 food 10 - - Lunch
    5 20 transport 17 - - Fuel
    5 21 food 54 event - Birthday dinner
    5 21 shopping 12 - - Socks
    5 22 food 37 - - Coffee
    5 22 transport 21 - - Bus
    5 23 shopping 34 - - Running shoes
    5 25 food 55 - - Dinner
    5 26 food 28 - - Bakery
    5 27 entertainment 12 - - Museum
    5 27 transport 10 - - Taxi
    5 28 bills 52 - - Phone
    5 30 bills 6 - - Water
    5 30 entertainment 21 - - Cinema
    5 30 transport 4 - - Metro
    5 31 food 5 - - Groceries
    5 31 food 17 - - Lunch
"""

/** One household's half year, counted by the real builder: the figures of the designs, not typed-in copies. */
@Suppress("MagicNumber")
object ReportSample {
    const val SUNDAY = 7
    private const val CENTS = 100L
    private const val FIELDS = 7
    private const val INCOME = 2400L
    val SundayFirst = CalendarStart(SUNDAY)
    val Today = LocalDate(2026, 5, 31)
    val May = ReportPeriod.month(Today)
    val April = ReportPeriod.month(LocalDate(2026, 4, 1))
    val Week = ReportPeriod.week(LocalDate(2026, 5, 10), SUNDAY)
    val Year = ReportPeriod.year(2026)
    val Custom = ReportPeriod.custom(LocalDate(2026, 4, 20), LocalDate(2026, 5, 12))

    val sources: ReportSources by lazy {
        ReportSources(
            records = ENTRIES.trim().lines().mapIndexed(::expense) + (1..5).map { income(it, INCOME) },
            people =
                ReportPeopleSources(
                    loans =
                        listOf(
                            loan("Mia", 4, 50, LoanDirection.OWED_TO_ME),
                            loan("Ken", 9, 35, LoanDirection.OWED_TO_ME),
                            loan("Ana", 20, 30, LoanDirection.I_OWE),
                        ),
                    sharedCosts = listOf(sharedDinner),
                ),
            plans =
                listOf(
                    plan("trip", "Bangkok trip", PlanType.TRIP, 8 to 12, 250),
                    plan("event", "Birthday dinner", PlanType.EVENT, 21 to 21, 80),
                ),
            repeatRules = listOf(bill("Internet", 5, 64), bill("Phone", 15, 48)),
            budget = usd(1_500 * CENTS),
        )
    }

    /** Somebody from a split owes the user, and the user owes somebody else from one (REQ-SHC-3 R19). */
    val withPeopleFromSplits: ReportSources by lazy {
        val cinema = openBill("cinema", 6, 24, "Lena").let { it.copy(payerId = it.participants[1].id) }
        sources.copy(
            people =
                sources.people.copy(
                    sharedCosts = listOf(openBill("lunch", 2, 120, "Mira", "Tom", "Sue"), cinema),
                ),
        )
    }

    fun page(
        period: ReportPeriod,
        sources: ReportSources = this.sources,
        today: LocalDate = Today,
        calendarStart: CalendarStart = SundayFirst,
    ): ReportsPage {
        val inputs = ReportInputs(sources, today, TimeZone.UTC)
        val dates = inputs.dates(calendarStart)
        return ReportsPage(
            report = ReportBuilder.build(inputs, period),
            dates = dates,
            chip = ReportChip.entries.firstOrNull { it.periodFor(today, calendarStart) == period },
            canGoBack = period.canGoBack(dates.allowed.start),
            canGoForward = period.canGoForward(today),
        )
    }

    fun state(
        period: ReportPeriod = May,
        tab: ReportTab = ReportTab.Spending,
        day: LocalDate? = null,
        sources: ReportSources = this.sources,
    ) = ReportsUiState(tab = tab, page = page(period, sources), selectedDay = day)

    /** REQ-MORE-4: months from day 15, seen on May 21. */
    fun fromDay15(tab: ReportTab = ReportTab.Spending): ReportsUiState {
        val today = LocalDate(2026, 5, 21)
        val start = CalendarStart(SUNDAY, monthDay = 15)
        val tomorrow = noon(today.plus(1, DateTimeUnit.DAY))
        val soFar = sources.copy(records = sources.records.filter { it.recordedAtEpochMillis < tomorrow })
        val month = ReportPeriod.month(today, start.monthDay)
        return ReportsUiState(tab = tab, page = page(month, soFar, today, start))
    }

    fun download(
        options: ReportOptions = ReportOptions(),
        period: ReportPeriod = May,
        sources: ReportSources = this.sources,
        password: String? = null,
    ): DownloadUiState {
        val inputs = ReportInputs(sources, Today, TimeZone.UTC)
        return DownloadUiState(
            form = DownloadForm(period, options, password = password),
            content = inputs.downloadContent(period, options),
            dates = inputs.dates(SundayFirst),
        )
    }

    fun firstUse() = ReportsUiState(page = page(May, ReportSources()), isFirstUse = true)

    /** Less came in, and the month went past its budget. */
    val overBudget: ReportSources by lazy {
        sources.copy(
            records = sources.records.filterNot { it.id.value == "in5" } + income(5, 935),
            budget = usd(1_000 * CENTS),
        )
    }

    val withoutPeople: ReportSources by lazy { sources.copy(people = ReportPeopleSources()) }

    /** Amounts as long as the app allows, in a currency without small notes. */
    val large: ReportSources by lazy {
        val times = 100_000L
        sources.copy(
            homeCurrency = "MMK",
            records =
                sources.records.map { record ->
                    val kyat = Money(Amount(record.homeCurrencyMoney.amount.valueInCents * times), CurrencyCode("MMK"))
                    record.copy(money = kyat, homeCurrencyMoney = kyat)
                },
            budget = null,
        )
    }

    fun usd(cents: Long) = Money(Amount(cents), CurrencyCode("USD"))

    fun noon(day: LocalDate): Long = day.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

    private fun expense(
        index: Int,
        line: String,
    ): FinanceRecord {
        val (month, day, category, dollars, plan) = line.trim().split(" ", limit = FIELDS)
        val (baht, note) = line.trim().split(" ", limit = FIELDS).drop(5)
        val home = usd(dollars.toLong() * CENTS)
        return FinanceRecord(
            id = RecordId("e$index"),
            money = baht.toLongOrNull()?.let { Money(Amount(it * CENTS), CurrencyCode("THB")) } ?: home,
            homeCurrencyMoney = home,
            categoryId = CategoryId(category),
            type = RecordType.EXPENSE,
            note = note,
            // Larger ones earlier in the day, so the list of a day reads like the design.
            recordedAtEpochMillis = noon(LocalDate(2026, month.toInt(), day.toInt())) + dollars.toLong(),
            link = if (plan == "-") RecordLink.None else RecordLink.ToPlan(PlanId(plan)),
        )
    }

    private fun income(
        month: Int,
        dollars: Long,
    ) = FinanceRecord(
        id = RecordId("in$month"),
        money = usd(dollars * CENTS),
        homeCurrencyMoney = usd(dollars * CENTS),
        categoryId = CategoryId("salary"),
        type = RecordType.INCOME,
        note = "Salary",
        recordedAtEpochMillis = noon(LocalDate(2026, month, 1)),
    )

    private fun loan(
        person: String,
        day: Int,
        dollars: Long,
        direction: LoanDirection,
    ) = Loan(
        id = LoanId(person),
        personName = person,
        money = usd(dollars * CENTS),
        direction = direction,
        recordedAtEpochMillis = noon(LocalDate(2026, 5, day)),
    )

    private val sharedDinner =
        listOf("You", "Mia", "Ken").map { Participant(ParticipantId(it), it) }.let { people ->
            SharedCost(
                id = SharedCostId("dinner"),
                title = "Dinner",
                total = usd(180 * CENTS),
                participants = people,
                splitStrategy = SplitStrategy.EqualSplit,
                recordedAtEpochMillis = noon(LocalDate(2026, 5, 16)),
                settledParticipantIds = people.drop(1).map { it.id }.toSet(),
            )
        }

    private fun openBill(
        id: String,
        day: Int,
        dollars: Long,
        vararg people: String,
    ) = SharedCost(
        id = SharedCostId(id),
        title = id,
        total = usd(dollars * CENTS),
        participants = (listOf("You") + people).map { Participant(ParticipantId("$id-$it"), it) },
        splitStrategy = SplitStrategy.EqualSplit,
        recordedAtEpochMillis = noon(LocalDate(2026, 5, day)),
    )

    private fun plan(
        id: String,
        name: String,
        type: PlanType,
        days: Pair<Int, Int>,
        dollars: Long,
    ) = Plan(
        id = PlanId(id),
        name = name,
        type = type,
        currency = CurrencyCode("USD"),
        limitCents = dollars * CENTS,
        startDate = LocalDate(2026, 5, days.first).toString(),
        endDate = LocalDate(2026, 5, days.second).toString(),
    )

    private fun bill(
        name: String,
        day: Int,
        dollars: Long,
    ) = RepeatRule(
        id = RepeatRuleId(name),
        sourceRecordId = null,
        money = usd(dollars * CENTS),
        categoryId = CategoryId("bills"),
        note = name,
        frequency = RepeatFrequency.MONTHLY,
        anchorDay = day,
        anchorMonth = null,
        nextDueEpochDay = LocalDate(2026, 1, day).toEpochDays().toLong(),
    )
}
