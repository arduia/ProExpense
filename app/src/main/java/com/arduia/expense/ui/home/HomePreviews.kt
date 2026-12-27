package com.arduia.expense.ui.home

import com.arduia.expense.domain.BillsToPay
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.HomeLayout
import com.arduia.expense.domain.HomeShortcut
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanType
import com.arduia.expense.domain.SafeToSpend
import com.arduia.expense.feature.plan.PlanHomeFigures
import com.arduia.expense.ui.design.DateSpan
import com.arduia.expense.ui.design.ProRowKind
import com.arduia.expense.ui.preview.HomeTransactionItem
import com.arduia.expense.ui.preview.HomeUiState
import com.arduia.expense.ui.preview.HomeWeekState
import com.arduia.expense.ui.preview.previewDay
import com.arduia.expense.ui.preview.previewHomeWeek
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/** One state per approved mockup of spec 27; previews and screenshot tests share them. */
private val may25 = LocalDate(2022, 5, 25)
private const val DATE_LABEL = "Wed · May 25"
private const val DAYS_LEFT = 6

private fun budgetCard(
    budgetCents: Long,
    spentCents: Long,
    billsCents: Long,
    otherCurrencyBills: Int = 0,
    daysAfterToday: Int = DAYS_LEFT,
    warningPercent: Int? = null,
    period: DateSpan? = null,
) = HomeCard.Budget(
    safe = SafeToSpend.of(budgetCents, spentCents, billsCents, daysAfterToday),
    budgetCents = budgetCents,
    spentCents = spentCents,
    bills = BillsToPay(billsCents, otherCurrencyBills),
    warningPercent = warningPercent,
    daysAfterToday = daysAfterToday,
    today = period?.end?.minus(daysAfterToday, DateTimeUnit.DAY) ?: LocalDate(2022, 5, 31 - daysAfterToday),
    period = period,
    symbol = "$",
)

private fun noBudgetCard(
    todayCents: Long,
    usualDayCents: Long?,
    monthCents: Long,
    hasEntries: Boolean = true,
    period: DateSpan? = null,
) = HomeCard.NoBudget(todayCents, usualDayCents, monthCents, hasEntries, may25, period, "$")

private fun entry(
    id: String,
    categoryId: String,
    note: String,
    meta: String,
    amount: String,
    isPlanLinked: Boolean = false,
) = HomeTransactionItem(
    id = id,
    categoryId = categoryId,
    note = note,
    meta = meta,
    amount = amount,
    isPlanLinked = isPlanLinked,
)

private val lunch = entry("lunch", "food", "Lunch", "Food · 12:30 PM", "$5")
private val coffee = entry("coffee", "coffee", "Coffee", "Coffee · 9:15 AM", "$3.50")
private val loan =
    HomeTransactionItem(
        id = "loan",
        categoryId = "",
        note = "",
        meta = "6:20 PM",
        amount = "$15",
        rowKind = ProRowKind.LOAN_LENT,
        linkedId = "loan",
    )
private val groceries = entry("groceries", "food", "Groceries", "Food · 5:30 PM", "$14.20")
private val bus = entry("bus", "transport", "School bus", "Transport · 7:40 AM", "$4")
private val familyToday = HomeToday("$18.20", listOf(groceries, bus))
private val studentToday = HomeToday("$8.50", listOf(lunch, coffee))

internal val previewTodayFull =
    HomeToday(
        "$23.50",
        listOf(
            loan,
            HomeTransactionItem(
                id = "split",
                categoryId = "",
                note = "",
                meta = "1:10 PM",
                amount = "$9",
                rowKind = ProRowKind.SPLIT,
                linkedId = "split",
            ),
            lunch,
            coffee,
            groceries,
            bus,
        ),
    )

private fun weekOf(
    wednesdayCents: Long,
    entryCount: Int,
    total: String,
    mondayCents: Long = 1_300,
    tuesdayCents: Long = 1_080,
    symbol: String = "$",
): HomeWeekState {
    val top = maxOf(wednesdayCents, mondayCents, tuesdayCents).toFloat()
    return previewHomeWeek.copy(
        days =
            listOf(
                previewDay("M", "Mon · May 23", mondayCents, mondayCents / top, entryCount = 2, symbol = symbol),
                previewDay("T", "Tue · May 24", tuesdayCents, tuesdayCents / top, entryCount = 2, symbol = symbol),
                previewDay(
                    letter = "W",
                    caption = DATE_LABEL,
                    cents = wednesdayCents,
                    fraction = wednesdayCents / top,
                    isToday = true,
                    entryCount = entryCount,
                    symbol = symbol,
                ),
            ) + previewHomeWeek.days.drop(3),
        weekTotalLabel = total,
    )
}

private val studentWeek = weekOf(850, 2, "$32.30")

private fun home(
    name: String,
    model: HomeModel,
) = HomeUiState(greetingName = name, dateLabel = DATE_LABEL, model = model)

private val familyCard = budgetCard(140_000, 59_801, 65_999)

val previewHomeBudget =
    home(
        "Siti",
        HomeModel(
            card = familyCard,
            bills = previewDueItems.take(2).map { it.copy(daysLate = 0) },
            today = familyToday,
            week = previewHomeWeek,
        ),
    )

val previewHomeNoBudget =
    home(
        "Maya",
        HomeModel(
            card = noBudgetCard(850, 1_100, 26_800),
            bills = emptyList(),
            today = studentToday,
            week = studentWeek,
            showLoanDot = true,
        ),
    )

/** REQ-MORE-4: the same household when its week starts on Sunday and its month on day 15. */
private val fromDay15 = DateSpan(LocalDate(2026, 5, 15), LocalDate(2026, 6, 14))
private val sundayLetters = listOf("S", "M", "T", "W", "T", "F", "S")

/** A week from Sunday, May [firstDay] 2026; [cents] ends with today. */
private fun weekFromSunday(
    firstDay: Int,
    entriesToday: Int,
    cents: List<Long>,
): HomeWeekState {
    val names = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
    val days =
        sundayLetters.mapIndexed { i, letter ->
            val spent = cents.getOrElse(i) { 0 }
            previewDay(
                letter,
                "${names[i]} · May ${firstDay + i}",
                spent,
                spent.toFloat() / cents.max(),
                isToday = i == cents.lastIndex,
                isFuture = i > cents.lastIndex,
                entryCount = if (i == cents.lastIndex) entriesToday else 1,
            )
        }
    return previewHomeWeek.copy(
        days = days,
        weekTotalLabel = "\$" + cents.sum() / CENTS,
        todayIndex = cents.lastIndex,
        rangeLabel = "May $firstDay–${firstDay + days.lastIndex}",
        averageCents = cents.sum() / cents.size,
    )
}

private const val CENTS = 100

private fun homeFromDay15(
    card: HomeCard,
    dateLabel: String = "Thu · May 21",
    week: HomeWeekState = weekFromSunday(17, entriesToday = 3, listOf(1_200, 3_200, 1_960, 1_800, 5_840)),
) = HomeUiState("Siti", dateLabel, HomeModel(card = card, bills = emptyList(), today = familyToday, week = week))

val previewHomeBudgetFromDay15 =
    homeFromDay15(budgetCard(140_000, 21_430, 65_999, daysAfterToday = 24, period = fromDay15))
val previewHomeNoBudgetFromDay15 = homeFromDay15(noBudgetCard(5_790, 2_900, 21_430, period = fromDay15))

/** Day 15 itself: a new month with nothing spent. */
val previewHomeFirstDayFromDay15 =
    homeFromDay15(
        budgetCard(140_000, 0, 65_999, daysAfterToday = 30, period = fromDay15),
        dateLabel = "Fri · May 15",
        week = weekFromSunday(10, entriesToday = 0, listOf(1_200, 3_000, 2_200, 4_100, 2_800, 0)),
    )

private val monthLabel = HomeCardLabel(HOME_MONTH_LABEL, planName = null)
private val trip =
    Plan(
        id = PlanId("trip"),
        name = "Bali trip",
        type = PlanType.TRIP,
        currency = CurrencyCode("EUR"),
        startDate = "2022-05-22",
        endDate = "2022-06-05",
    )
private val wedding =
    Plan(
        id = PlanId("wedding"),
        name = "Yui's wedding",
        type = PlanType.EVENT,
        currency = CurrencyCode("JPY"),
        limitCents = 10_000_000,
        startDate = "2022-05-01",
        endDate = "2022-05-28",
    )
private val flat =
    Plan(
        id = PlanId("flat"),
        name = "Flat in Nakano",
        type = PlanType.GROUP,
        currency = CurrencyCode("JPY"),
        limitCents = 9_000_000,
        startDate = "2022-05-01",
        endDate = "2022-05-31",
    )

private fun tripCard(limitCents: Long? = null) =
    HomeCard.RunningPlan(
        plan = trip.copy(limitCents = limitCents),
        figures =
            PlanHomeFigures(
                todayCents = 6_400,
                spentCents = 48_000,
                limitCents = limitCents,
                averagePerDayCents = 12_000,
                canSpendPerDayCents = limitCents?.let { 6_000 },
                dayNumber = 4,
                dayCount = 15,
                endDate = LocalDate(2022, 6, 5),
            ),
        addCurrency = CurrencyCode("IDR"),
    )

private val eventCard =
    HomeCard.RunningPlan(
        plan = wedding,
        figures = figures(spentCents = 3_800_000, limitCents = 10_000_000, endDate = LocalDate(2022, 5, 28)),
        addCurrency = CurrencyCode("JPY"),
    )
private val groupCard =
    HomeCard.RunningPlan(
        plan = flat,
        figures = figures(spentCents = 7_140_000, limitCents = 9_000_000, endDate = LocalDate(2022, 5, 31)),
        addCurrency = CurrencyCode("JPY"),
    )
private val openGroupCard =
    HomeCard.RunningPlan(
        plan = flat.copy(limitCents = null, startDate = null, endDate = null),
        figures = figures(spentCents = 7_140_000, limitCents = null, endDate = null),
        addCurrency = CurrencyCode("JPY"),
    )

private fun figures(
    spentCents: Long,
    limitCents: Long?,
    endDate: LocalDate?,
) = PlanHomeFigures(
    todayCents = 0,
    spentCents = spentCents,
    limitCents = limitCents,
    averagePerDayCents = null,
    canSpendPerDayCents = null,
    dayNumber = null,
    dayCount = null,
    endDate = endDate,
)

private fun planModel(
    card: HomeCard.RunningPlan,
    today: HomeToday,
    week: HomeWeekState,
    others: List<HomeCardLabel> = emptyList(),
) = HomeModel(
    card = card,
    labels = listOf(HomeCardLabel(card.plan.id.value, card.plan.name)) + others + monthLabel,
    selectedLabel = card.plan.id.value,
    bills = emptyList(),
    today = today,
    week = week,
)

private val tripToday =
    HomeToday(
        "€64",
        listOf(
            entry("temple", "entertainment", "Temple tickets", "Rp 525,000 · 4:10 PM", "€30", isPlanLinked = true),
            entry("dinner", "food", "Dinner", "Rp 420,000 · 1:05 PM", "€24", isPlanLinked = true),
            entry("scooter", "transport", "Scooter", "Rp 175,000 · 9:20 AM", "€10", isPlanLinked = true),
        ),
    )

val previewHomeTrip = home("Carlos", planModel(tripCard(), tripToday, weekOf(6_400, 3, "€294", 11_800, 10_200, "€")))

/** REQ-UI-6 R3: a trip runs, and the card opens on My month. */
val previewHomeMonthWithTrip =
    home(
        "Carlos",
        HomeModel(
            card = familyCard,
            bills = emptyList(),
            today = familyToday,
            week = previewHomeWeek,
            labels = listOf(HomeCardLabel(trip.id.value, trip.name), monthLabel),
        ),
    )
val previewHomeTripLimit =
    home("Carlos", planModel(tripCard(120_000), tripToday, weekOf(6_400, 3, "€294", 11_800, 10_200, "€")))

private val aikoToday =
    HomeToday(
        "¥2,450",
        listOf(
            entry("ramen", "food", "Ramen", "Food · 12:40 PM", "¥1,250"),
            entry("cafe", "coffee", "Cafe", "Coffee · 10:05 AM", "¥1,200"),
        ),
    )
private val aikoWeek = weekOf(245_000, 2, "¥9,150", 350_000, 320_000, "¥")
val previewHomeEvent = home("Aiko", planModel(eventCard, aikoToday, aikoWeek))
val previewHomeTwoPlans =
    home(
        "Aiko",
        planModel(
            eventCard,
            aikoToday,
            aikoWeek,
            others = listOf(HomeCardLabel(flat.id.value, flat.name)),
        ),
    )
val previewHomeGroup = home("Aiko", planModel(groupCard, aikoToday, aikoWeek))
val previewHomeGroupOpen = home("Aiko", planModel(openGroupCard, aikoToday, aikoWeek))

val previewHomeFirstDay =
    home(
        "Maya",
        HomeModel(
            card = noBudgetCard(0, null, 0, hasEntries = false),
            bills = emptyList(),
            today = HomeToday("$0", emptyList()),
            week = studentWeek,
            isFirstDay = true,
        ),
    )

val previewHomeQuiet =
    home(
        "Siti",
        HomeModel(
            card = budgetCard(140_000, 120_000, 0, warningPercent = 85),
            bills = emptyList(),
            today = HomeToday("$0", emptyList()),
            week = weekOf(0, 0, "$40.20", 1_620, 2_400),
        ),
    )

val previewHomeManyBills =
    home(
        "Siti",
        HomeModel(
            card = budgetCard(140_000, 59_801, 71_499, otherCurrencyBills = 1),
            bills = previewDueItems,
            today = familyToday,
            week = previewHomeWeek,
        ),
    )

val previewHomeLongShortcuts =
    home(
        "Maya",
        HomeModel(
            card = noBudgetCard(2_350, 1_100, 28_300),
            bills = emptyList(),
            today = HomeToday("$23.50", listOf(loan, lunch, coffee)),
            week = weekOf(2_350, 3, "$47.30"),
            layout =
                HomeLayout(
                    shortcuts =
                        listOf(
                            HomeShortcut.Reports,
                            HomeShortcut.RecordLoan,
                            HomeShortcut.Categories,
                            HomeShortcut.SearchJournal,
                        ),
                ),
        ),
    )

val previewHomeLoading = home("Siti", HomeModel())

private fun budgetHome(card: HomeCard) = previewHomeBudget.copy(model = previewHomeBudget.model.copy(card = card))

val previewHomeWarning =
    budgetHome(budgetCard(140_000, 119_000, 0, warningPercent = 85)).let {
        it.copy(model = it.model.copy(bills = emptyList()))
    }
val previewHomeBillsShort = budgetHome(budgetCard(140_000, 98_000, 65_999))
val previewHomeOver = budgetHome(budgetCard(140_000, 144_250, 0))
val previewHomeLastDay =
    budgetHome(budgetCard(140_000, 125_800, 0, daysAfterToday = 0)).let {
        it.copy(dateLabel = "Tue · May 31", model = it.model.copy(bills = emptyList()))
    }
val previewHomeError = budgetHome(HomeCard.Error(retrying = false))

internal val previewMonthCards: List<HomeModel> =
    listOf(
        previewHomeBudget,
        previewHomeWarning,
        previewHomeBillsShort,
        previewHomeOver,
        previewHomeLastDay,
        previewHomeNoBudget,
        previewHomeFirstDay,
    ).map { it.model }

internal val previewPlanCards: List<HomeModel> =
    listOf(previewHomeTrip, previewHomeTripLimit, previewHomeTwoPlans, previewHomeGroup, previewHomeGroupOpen)
        .map { it.model }
