package com.arduia.expense.ui.preview

import com.arduia.expense.ui.design.ProRowKind
import com.arduia.expense.ui.home.HomeCaptureRowState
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
    val capture: HomeCaptureRowState? = null,
    val showPinSetupBanner: Boolean = false,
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
    valueLabels =
        com.arduia.expense.ui
            .barValueLabels(cents, symbol),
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
    )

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
