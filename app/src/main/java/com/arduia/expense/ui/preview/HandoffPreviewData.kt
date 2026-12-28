package com.arduia.expense.ui.preview

import com.arduia.expense.domain.RecordKind
import com.arduia.expense.feature.sync.CloudStatus
import com.arduia.expense.ui.design.ProRowKind
import com.arduia.expense.ui.design.weekBarLabels
import com.arduia.expense.ui.home.HomeModel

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
    val isPlanLinked: Boolean = false,
)

/** Everything the Home screen draws; [model] holds the figures, the rest is about the person and the phone. */
data class HomeUiState(
    val greetingName: String = "",
    val dateLabel: String = "",
    val model: HomeModel = HomeModel(),
    val showPinSetupBanner: Boolean = false,
    /** The records in Drive wait for the Drive PIN (REQ-SYNC-3 R36). */
    val showDrivePinCard: Boolean = false,
    /** Whether the records are in the user's cloud (REQ-SYNC-4). */
    val cloud: CloudStatus = CloudStatus.Unknown,
)

data class HomeWeekDay(
    val letter: String,
    val caption: String,
    val totalCents: Long,
    val totalLabel: String,
    val barFraction: Float,
    val isToday: Boolean,
    val isFuture: Boolean,
    val entryCount: Int,
    // REQ-HOME-2 R18: the value label, longest first; the card shows the first that fits its cell.
    val valueLabels: List<String> = weekBarLabels(totalCents, "$"),
    val dayStartMillis: Long = 0L,
    val weekday: String = caption.substringBefore(" ·"),
)

/** The last strip cell: every category that is not named. */
const val HOME_WEEK_OTHER = "__other__"

/** REQ-HOME-5 R15: the biggest expense behind a chosen category. */
data class HomeWeekBiggest(
    val recordId: String,
    val title: String,
    val kind: RecordKind,
    val amountLabel: String,
    val weekday: String,
)

/** One category of the shown week; [name] is null for Other. */
data class HomeWeekCategory(
    val id: String,
    val name: String?,
    val centsPerDay: List<Long>,
    val percent: Int,
    val averageCents: Long,
    val biggest: HomeWeekBiggest,
) {
    val totalCents: Long get() = centsPerDay.sum()
}

/** One row of the week menu; [offset] 0 is this week. */
data class HomeWeekOption(
    val offset: Int,
    val rangeLabel: String,
    val totalLabel: String,
)

data class HomeWeekState(
    val days: List<HomeWeekDay>,
    val weekTotalLabel: String,
    val todayIndex: Int,
    // REQ-HOME-2 R14: 0 = this week, -1 = last week, …; the range label shows on past weeks.
    val weekOffset: Int = 0,
    val rangeLabel: String = "",
    val canGoPrevious: Boolean = true,
    val averageCents: Long = 0L,
    /** Null when no entry came before the shown week. */
    val changeCents: Long? = null,
    val categories: List<HomeWeekCategory> = emptyList(),
    val weeks: List<HomeWeekOption> = emptyList(),
    val symbol: String = "$",
)

internal fun previewDay(
    letter: String,
    caption: String,
    cents: Long,
    fraction: Float,
    isToday: Boolean = false,
    isFuture: Boolean = false,
    entryCount: Int = 0,
    symbol: String = "$",
) = HomeWeekDay(
    letter = letter,
    caption = caption,
    totalCents = cents,
    totalLabel = symbol + "%d.%02d".format(cents / 100, cents % 100).removeSuffix(".00"),
    barFraction = fraction,
    isToday = isToday,
    isFuture = isFuture,
    entryCount = entryCount,
    valueLabels = weekBarLabels(cents, symbol),
)

private val previewWeekOptions =
    listOf(
        HomeWeekOption(0, "May 23–29", "$58.40"),
        HomeWeekOption(-1, "May 16–22", "$138.40"),
        HomeWeekOption(-2, "May 9–15", "$159.30"),
        HomeWeekOption(-3, "May 2–8", "$171.90"),
    )

val previewHomeWeek =
    HomeWeekState(
        days =
            listOf(
                previewDay("M", "Mon · May 23", 1_620, 0.67f, entryCount = 1),
                previewDay("T", "Tue · May 24", 2_400, 1f, entryCount = 3),
                previewDay("W", "Wed · May 25", 1_820, 0.76f, isToday = true, entryCount = 2),
                previewDay("T", "Thu · May 26", 0, 0f, isFuture = true),
                previewDay("F", "Fri · May 27", 0, 0f, isFuture = true),
                previewDay("S", "Sat · May 28", 0, 0f, isFuture = true),
                previewDay("S", "Sun · May 29", 0, 0f, isFuture = true),
            ),
        weekTotalLabel = "$58.40",
        todayIndex = 2,
        rangeLabel = "May 23–29",
        averageCents = 1_946,
        changeCents = -160,
        categories =
            listOf(
                previewCategory(
                    "food",
                    "Food",
                    69,
                    previewBiggest("Lunch", "Tue"),
                    1_200,
                    1_600,
                    1_240,
                    0,
                    0,
                    0,
                    0,
                ),
                previewCategory(
                    "transport",
                    "Transport",
                    21,
                    previewBiggest("Taxi", "Mon"),
                    420,
                    800,
                    0,
                    0,
                    0,
                    0,
                    0,
                ),
                previewCategory(
                    "coffee",
                    "Coffee",
                    10,
                    previewBiggest("Latte", "Wed"),
                    0,
                    0,
                    580,
                    0,
                    0,
                    0,
                    0,
                ),
            ),
        weeks = previewWeekOptions,
    )

private fun previewCategory(
    id: String,
    name: String?,
    percent: Int,
    biggest: HomeWeekBiggest,
    vararg cents: Long,
) = HomeWeekCategory(
    id = id,
    name = name,
    centsPerDay = cents.toList(),
    percent = percent,
    averageCents = cents.sum() / cents.size,
    biggest = biggest,
)

private fun previewBiggest(
    title: String,
    weekday: String,
) = HomeWeekBiggest("r", title, RecordKind.EXPENSE, "$18", weekday)

// REQ-HOME-2 R14, R15: last week — range label, no today, no pace line.
val previewHomeWeekPast =
    HomeWeekState(
        days =
            listOf(
                previewDay("M", "Mon · May 16", 2_400, 0.5f),
                previewDay("T", "Tue · May 17", 1_450, 0.3f),
                previewDay("W", "Wed · May 18", 4_830, 1f),
                previewDay("T", "Thu · May 19", 1_800, 0.37f),
                previewDay("F", "Fri · May 20", 700, 0.15f),
                previewDay("S", "Sat · May 21", 2_660, 0.55f),
                previewDay("S", "Sun · May 22", 0, 0f),
            ),
        weekTotalLabel = "$138.40",
        todayIndex = 0,
        averageCents = 1_977,
        changeCents = 1_820,
        categories =
            listOf(
                previewCategory(
                    "food",
                    "Food",
                    46,
                    previewBiggest("Groceries", "Wed"),
                    1_200,
                    700,
                    2_400,
                    900,
                    0,
                    1_160,
                    0,
                ),
                previewCategory(
                    "entertainment",
                    "Fun",
                    27,
                    previewBiggest("Concert ticket", "Fri"),
                    0,
                    0,
                    0,
                    0,
                    700,
                    1_500,
                    0,
                ),
                previewCategory(
                    "transport",
                    "Transport",
                    17,
                    previewBiggest("Fuel", "Wed"),
                    700,
                    300,
                    1_400,
                    0,
                    0,
                    0,
                    0,
                ),
                previewCategory(
                    HOME_WEEK_OTHER,
                    null,
                    10,
                    previewBiggest("Bulbs", "Mon"),
                    500,
                    450,
                    1_030,
                    900,
                    0,
                    0,
                    0,
                ),
            ),
        weeks = previewWeekOptions,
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
