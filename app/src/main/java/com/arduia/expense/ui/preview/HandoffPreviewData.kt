package com.arduia.expense.ui.preview

import com.arduia.expense.domain.BudgetAlert
import com.arduia.expense.ui.design.ProRowKind
import com.arduia.expense.ui.home.HomeBudgetAlertState
import com.arduia.expense.ui.home.HomeDueItem
import com.arduia.expense.ui.home.previewDueItems

data class HomeTransactionItem(
    val id: String = "",
    val categoryId: String,
    val note: String,
    val meta: String,
    val amount: String,
    val isIncome: Boolean = false,
    val tag: String? = null,
    val rowKind: ProRowKind = if (isIncome) ProRowKind.INCOME else ProRowKind.EXPENSE,
    val linkedId: String? = null,
)

data class HomeDayGroup(
    val dayTitle: String,
    val dayTotal: String,
    val transactions: List<HomeTransactionItem>,
)

data class HomeUiState(
    val greetingName: String = "",
    val dateLabel: String = "",
    val monthLabel: String = "",
    val monthSpend: String = "$0",
    val monthDelta: String? = null,
    val dayGroups: List<HomeDayGroup> = emptyList(),
    val showEmptyHint: Boolean = true,
    val budgetSummary: HomeBudgetSummaryState? = null,
    val activeEvent: HomeActiveEventState? = null,
    val sparklinePoints: List<Float> = emptyList(),
    val pace: HomePaceState? = null,
    val week: HomeWeekState? = null,
    val budgetLoaded: Boolean = true,
    val isLoading: Boolean = false,
    val budgetInviteDismissed: Boolean = false,
    /** REQ-PRD-1 R5: null until repeat rules have loaded; empty when nothing is due (no card). */
    val dueItems: List<HomeDueItem>? = null,
    /** REQ-PRD-1 R21: null or NONE → no banner. */
    val budgetAlert: HomeBudgetAlertState? = null,
    /** REQ-PRD-1 R13: null until people have loaded; empty (no card) when nobody has an open balance. */
    val people: List<HomePersonItem>? = null,
    /** REQ-PRD-2 R3: the oldest late loan, shown as a banner on the People card; null when none is late. */
    val peopleNudge: HomeLoanNudge? = null,
) {
    val isEmpty: Boolean get() = dayGroups.isEmpty() && showEmptyHint && !isLoading
    val greetingPrefixRes: String get() = if (isEmpty) "welcome" else "hi"
}

/** Budget ring card (REQ-HOME-2 R1–R3); null on [HomeUiState] when no monthly budget is set. */
data class HomePaceState(
    val percentUsed: Int,
    val ringFraction: Float,
    val isOverBudget: Boolean,
    val safePerDayCents: Long?,
    val safePerDayLabel: String?,
    val overLabel: String,
    val leftLabel: String,
    val spentLabel: String,
    val budgetLabel: String,
    val daysToGo: Int,
)

data class HomeDayPaceState(
    val isOver: Boolean,
    val overLabel: String?,
    val safeLabel: String,
    val barFraction: Float,
)

/** The day's biggest expense and its share of the day (REQ-HOME-2 R8). */
data class HomeWhyState(
    val name: String,
    val amountLabel: String,
    val percent: Int,
    val isToday: Boolean,
)

data class HomeWeekDay(
    val letter: String,
    val caption: String,
    val totalCents: Long,
    val totalLabel: String,
    val barFraction: Float,
    val isToday: Boolean,
    val isFuture: Boolean,
    val entries: List<HomeTransactionItem>,
    val biggestFirst: List<HomeTransactionItem>,
    val pace: HomeDayPaceState?,
    val why: HomeWhyState?,
    // REQ-HOME-2 R18: the value label, longest first; the card shows the first that fits its cell.
    val valueLabels: List<String> = listOf(totalLabel).filter { totalCents > 0L },
    val dayStartMillis: Long = 0L,
)

data class HomeWeekState(
    val days: List<HomeWeekDay>,
    val weekTotalLabel: String,
    val todayIndex: Int,
    // REQ-HOME-2 R14: 0 = this week, -1 = last week, …; the range label shows on past weeks.
    val weekOffset: Int = 0,
    val rangeLabel: String = "",
    val canGoPrevious: Boolean = true,
)

data class HomeBudgetSummaryState(
    val spentLabel: String,
    val budgetLabel: String,
    val progress: Float,
    val statusLabel: String,
    val isOverBudget: Boolean,
)

data class HomeActiveEventState(
    val eventId: String,
    val title: String,
    val dateRange: String,
    val spentLabel: String,
    val budgetLabel: String,
    val progress: Float,
    val isOverBudget: Boolean,
)

val previewHomePace =
    HomePaceState(
        percentUsed = 62,
        ringFraction = 0.62f,
        isOverBudget = false,
        safePerDayCents = 800,
        safePerDayLabel = "$8",
        overLabel = "$0",
        leftLabel = "$49.10",
        spentLabel = "$80.90",
        budgetLabel = "$130",
        daysToGo = 6,
    )

val previewHomeOverBudgetPace =
    previewHomePace.copy(
        percentUsed = 108,
        ringFraction = 1f,
        isOverBudget = true,
        safePerDayCents = null,
        safePerDayLabel = null,
        overLabel = "$5.90",
        leftLabel = "$0",
        budgetLabel = "$75",
    )

private val previewWednesdayEntries =
    listOf(
        HomeTransactionItem("w1", "food", "Groceries", "Food · 5:30 PM", "$42.00"),
        HomeTransactionItem("w2", "food", "Lunch with M.", "Food · 12:30 PM", "$12.40"),
        HomeTransactionItem("w3", "transport", "Transport", "9:15 AM", "$3.50"),
        HomeTransactionItem("w4", "coffee", "Coffee", "8:05 AM", "$5.00"),
    )

private fun previewDay(
    letter: String,
    caption: String,
    cents: Long,
    fraction: Float,
    isToday: Boolean = false,
    isFuture: Boolean = false,
    entries: List<HomeTransactionItem> = emptyList(),
    biggestFirst: List<HomeTransactionItem> = entries,
    pace: HomeDayPaceState? = null,
    why: HomeWhyState? = null,
) = HomeWeekDay(
    letter = letter,
    caption = caption,
    totalCents = cents,
    totalLabel = "$" + "%d.%02d".format(cents / 100, cents % 100).removeSuffix(".00"),
    barFraction = fraction,
    isToday = isToday,
    isFuture = isFuture,
    entries = entries,
    biggestFirst = biggestFirst,
    pace = pace,
    why = why,
    valueLabels =
        com.arduia.expense.ui
            .barValueLabels(cents, "$"),
)

val previewHomeWeek =
    HomeWeekState(
        days =
            listOf(
                previewDay(
                    "M",
                    "Mon · May 23",
                    1_000,
                    0.16f,
                    entries =
                        listOf(
                            HomeTransactionItem(
                                id = "m1",
                                categoryId = "food",
                                note = "Breakfast",
                                meta = "Food · 8:40 AM",
                                amount = "$10",
                            ),
                        ),
                    pace = HomeDayPaceState(isOver = true, overLabel = "$2", safeLabel = "$8", barFraction = 1f),
                ),
                previewDay(
                    "T",
                    "Tue · May 24",
                    800,
                    0.13f,
                    entries =
                        listOf(
                            HomeTransactionItem(
                                id = "t1",
                                categoryId = "transport",
                                note = "Bus pass",
                                meta = "Transport · 7:50 AM",
                                amount = "$8",
                            ),
                        ),
                    pace = HomeDayPaceState(isOver = false, overLabel = null, safeLabel = "$8", barFraction = 1f),
                ),
                previewDay(
                    "W",
                    "Wed · May 25",
                    6_290,
                    1f,
                    isToday = true,
                    entries = previewWednesdayEntries,
                    biggestFirst = previewWednesdayEntries.sortedByDescending { it.amount.drop(1).toDouble() },
                    pace = HomeDayPaceState(isOver = true, overLabel = "$54.90", safeLabel = "$8", barFraction = 1f),
                    why = HomeWhyState(name = "Groceries", amountLabel = "$42.00", percent = 67, isToday = true),
                ),
                previewDay("T", "Thu · May 26", 0, 0f, isFuture = true),
                previewDay("F", "Fri · May 27", 0, 0f, isFuture = true),
                previewDay("S", "Sat · May 28", 0, 0f, isFuture = true),
                previewDay("S", "Sun · May 29", 0, 0f, isFuture = true),
            ),
        weekTotalLabel = "$80.90",
        todayIndex = 2,
    )

// No budget: the week chart still shows, without a pace line or "why" (REQ-HOME-2 R7).
// REQ-HOME-2 R14, R15: last week — range label, no today, no pace line.
val previewHomeWeekPast =
    HomeWeekState(
        days =
            listOf(
                previewDay("M", "Mon · May 16", 2_400, 0.5f),
                previewDay("T", "Tue · May 17", 1_450, 0.3f),
                previewDay("W", "Wed · May 18", 4_830, 1f, entries = previewWednesdayEntries.take(3)),
                previewDay("T", "Thu · May 19", 1_800, 0.37f),
                previewDay("F", "Fri · May 20", 700, 0.15f),
                previewDay("S", "Sat · May 21", 2_660, 0.55f),
                previewDay("S", "Sun · May 22", 0, 0f),
            ),
        weekTotalLabel = "$138.40",
        todayIndex = 0,
        weekOffset = -1,
        rangeLabel = "May 16 – 22",
    )

// REQ-HOME-2 C17: the week of the oldest record, nothing spent — ‹ disabled.
val previewHomeWeekOldestEmpty =
    previewHomeWeekPast.copy(
        days =
            previewHomeWeekPast.days.mapIndexed { index, day ->
                previewDay(day.letter, "${day.caption.substringBefore(" · ")} · May ${2 + index}", 0, 0f)
            },
        weekTotalLabel = "$0",
        weekOffset = -3,
        rangeLabel = "May 2 – 8",
        canGoPrevious = false,
    )

val previewHomeWeekNoBudget =
    previewHomeWeek.copy(days = previewHomeWeek.days.map { it.copy(pace = null, why = null) })

val previewHomeEmpty =
    HomeUiState(
        greetingName = "Maya",
        dateLabel = "WED · MAY 25",
        monthLabel = "MAY",
        monthSpend = "$0",
        showEmptyHint = true,
    )

val previewHomeLoading =
    HomeUiState(
        greetingName = "Maya",
        dateLabel = "WED · MAY 25",
        monthLabel = "MAY",
        monthSpend = "$0",
        showEmptyHint = true,
        isLoading = true,
    )

val previewHomeCasual =
    HomeUiState(
        greetingName = "Maya",
        dateLabel = "WED · MAY 25",
        monthLabel = "MAY",
        monthSpend = "$80.90",
        monthDelta = "-12% from last month",
        showEmptyHint = false,
        sparklinePoints = listOf(1200f, 800f, 1600f, 900f, 2200f, 1400f, 8090f),
        week = previewHomeWeekNoBudget,
        dayGroups =
            listOf(
                HomeDayGroup(
                    dayTitle = "Today · May 25",
                    dayTotal = "$81.40",
                    transactions =
                        listOf(
                            HomeTransactionItem(
                                id = "",
                                categoryId = "food",
                                note = "Lunch with M.",
                                meta = "Food · 12:30 PM",
                                amount = "$12.40",
                            ),
                            HomeTransactionItem(
                                id = "",
                                categoryId = "transport",
                                note = "Transport",
                                meta = "Transport · 09:15 AM",
                                amount = "$3.50",
                            ),
                            HomeTransactionItem(
                                id = "",
                                categoryId = "coffee",
                                note = "Oat latte",
                                meta = "Coffee · 08:40 AM",
                                amount = "$5.00",
                            ),
                            HomeTransactionItem(
                                id = "",
                                categoryId = "entertainment",
                                note = "Movie · Dune",
                                meta = "Entertainment · 08:10 PM",
                                amount = "$18.00",
                                tag = "Bali Trip",
                            ),
                            HomeTransactionItem(
                                id = "",
                                categoryId = "food",
                                note = "Groceries",
                                meta = "Food · 05:30 PM",
                                amount = "$42.00",
                            ),
                        ),
                ),
            ),
    )

/** Expense + Split + Debt-lent + Debt-owed rows side by side — distinct icon/tint per kind. */
private val previewMixedKindsToday =
    listOf(
        HomeTransactionItem(
            id = "r1",
            categoryId = "food",
            note = "Lunch with M.",
            meta = "Food · 12:30 PM",
            amount = "$12.40",
        ),
        HomeTransactionItem(
            id = "sc1",
            categoryId = "shopping",
            note = "Split · Dinner",
            meta = "Shared split · 07:20 PM",
            amount = "$49.00",
            rowKind = ProRowKind.SPLIT,
            linkedId = "sc1",
        ),
        HomeTransactionItem(
            id = "d1",
            categoryId = "",
            note = "Lent to John",
            meta = "Lent · 03:10 PM",
            amount = "$50.00",
            rowKind = ProRowKind.DEBT_LENT,
            linkedId = "d1",
        ),
        HomeTransactionItem(
            id = "d2",
            categoryId = "",
            note = "Owe Priya",
            meta = "Owe · 09:00 AM",
            amount = "$25.00",
            rowKind = ProRowKind.DEBT_OWED,
            linkedId = "d2",
        ),
    )

val previewHomeMixedKinds =
    HomeUiState(
        greetingName = "Maya",
        dateLabel = "WED · MAY 25",
        monthLabel = "MAY",
        monthSpend = "$61.40",
        showEmptyHint = false,
        sparklinePoints = previewHomeCasual.sparklinePoints,
        dayGroups =
            listOf(
                HomeDayGroup(
                    dayTitle = "Today · May 25",
                    dayTotal = "$61.40",
                    transactions =
                    previewMixedKindsToday,
                ),
            ),
        week =
            previewHomeWeek.copy(
                days =
                    previewHomeWeek.days.mapIndexed { index, day ->
                        if (index == previewHomeWeek.todayIndex) {
                            day.copy(
                                entries = previewMixedKindsToday,
                                biggestFirst = previewMixedKindsToday,
                                pace = null,
                                why = null,
                            )
                        } else {
                            day
                        }
                    },
            ),
    )

val previewHomeBudget =
    HomeUiState(
        greetingName = "Siti",
        dateLabel = "WED · MAY 25",
        monthLabel = "MAY",
        monthSpend = "$420.00",
        monthDelta = "-8% from last month",
        showEmptyHint = false,
        sparklinePoints = previewHomeCasual.sparklinePoints,
        pace = previewHomePace,
        week = previewHomeWeek,
        budgetSummary =
            HomeBudgetSummaryState(
                spentLabel = "$420.00",
                budgetLabel = "of $500.00",
                progress = 0.84f,
                statusLabel = "On track",
                isOverBudget = false,
            ),
        dayGroups = previewHomeCasual.dayGroups,
    )

val previewHomeEvent =
    HomeUiState(
        greetingName = "Carlos",
        dateLabel = "WED · MAY 25",
        monthLabel = "MAY",
        monthSpend = "$1,240.00",
        monthDelta = "+5% from last month",
        showEmptyHint = false,
        sparklinePoints = previewHomeCasual.sparklinePoints,
        pace = previewHomeOverBudgetPace,
        week = previewHomeWeekNoBudget,
        activeEvent =
            HomeActiveEventState(
                eventId = "event_bali",
                title = "Bali Trip",
                dateRange = "May 12 — May 26",
                spentLabel = "$1,240",
                budgetLabel = "of $2,000",
                progress = 0.62f,
                isOverBudget = false,
            ),
        dayGroups = previewHomeCasual.dayGroups,
    )

/** REQ-PRD-1 phase A: Home with two bills due, the 80% banner and swipeable Recent rows. */
val previewHomeCapture =
    previewHomeBudget.copy(
        pace =
            previewHomePace.copy(
                percentUsed = 85,
                ringFraction = 0.85f,
                spentLabel = "$110.50",
                leftLabel = "$19.50",
            ),
        dueItems = previewDueItems.drop(1).take(2),
        budgetAlert = HomeBudgetAlertState(BudgetAlert.WARNING, 85, "$110.50", "$130.00"),
    )

/** REQ-PRD-1 R21/R5: budget used up, five bills due (three shown, then Show all), one overdue. */
val previewHomeCaptureUsedUp =
    previewHomeCapture.copy(
        pace = previewHomeOverBudgetPace,
        dueItems = previewDueItems,
        budgetAlert = HomeBudgetAlertState(BudgetAlert.USED_UP, 108, "$80.90", "$75.00"),
    )

/** One row of Home's People card; [amountText] already says who owes whom ("owes you $45.00"). */
data class HomePersonItem(
    val key: String,
    val currencyCode: String,
    val name: String,
    val amountText: String,
    val owedToYou: Boolean,
    val friendId: String? = null,
    val avatarIndex: Int? = null,
    val hasPhoto: Boolean = false,
    val photoVersion: Long = 0L,
)

/** The People card's loan nudge: [message] names the loan, [moreLine] the others still to follow up. */
data class HomeLoanNudge(
    val key: String,
    val currencyCode: String,
    val message: String,
    val remindLabel: String,
    val remindDescription: String,
    val moreLine: String? = null,
)
