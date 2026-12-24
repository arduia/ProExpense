package com.arduia.expense.feature.reports.ui.preview

import kotlin.math.abs

data class ReportsCategoryUi(
    val categoryId: String,
    val label: String,
    val percentLabel: String,
    val amountLabel: String,
    val fraction: Float,
)

/** One day of a Reports week (REQ-UI-3 R4): its bar, value label, caption and whether it is after today. */
data class ReportsWeekDayUi(
    val startEpochMillis: Long,
    val letter: String,
    val barFraction: Float,
    val totalLabel: String,
    val entryCount: Int,
    val isFuture: Boolean,
    val captionLabel: String,
    /** The amount written above the bar, longest first; empty for no spending. */
    val amountLabels: List<String> = emptyList(),
    /** This day less the week's average; [differenceLabel] is the size of it. */
    val differenceCents: Long = 0L,
    val differenceLabel: String = "",
)

data class ReportsUiState(
    val periodLabel: String,
    val totalLabel: String,
    val dailyAvgLabel: String,
    val daysLabel: String,
    val categories: List<ReportsCategoryUi>,
    val uncategorized: Boolean = false,
    val empty: Boolean = false,
    val periodStartEpochMillis: Long = 0L,
    val periodEndEpochMillis: Long = 0L,
    /** Seven bar heights (0..1) for a week; empty for a month (US-REP-4 Scenario 4). */
    val dailyBars: List<Float> = emptyList(),
    /** Seven selectable days for a week, parallel to [dailyBars]; empty for a month (REQ-UI-3 R4). */
    val weekDays: List<ReportsWeekDayUi> = emptyList(),
)

val previewReports =
    ReportsUiState(
        periodLabel = "May 2026",
        totalLabel = "$1,247",
        dailyAvgLabel = "$50",
        daysLabel = "25 days in",
        categories =
            listOf(
                ReportsCategoryUi("food", "Food", "38%", "$478", 0.38f),
                ReportsCategoryUi("transport", "Transport", "22%", "$274", 0.22f),
                ReportsCategoryUi("shopping", "Shopping", "18%", "$224", 0.18f),
                ReportsCategoryUi("bills", "Bills", "14%", "$170", 0.14f),
                ReportsCategoryUi("entertainment", "Entertainment", "8%", "$101", 0.08f),
            ),
    )

val previewReportsWithOtherRollup =
    ReportsUiState(
        periodLabel = "May 2026",
        totalLabel = "$1,247",
        dailyAvgLabel = "$50",
        daysLabel = "25 days in",
        categories =
            listOf(
                ReportsCategoryUi("food", "Food", "30%", "$374", 0.30f),
                ReportsCategoryUi("transport", "Transport", "18%", "$224", 0.18f),
                ReportsCategoryUi("shopping", "Shopping", "16%", "$200", 0.16f),
                ReportsCategoryUi("bills", "Bills", "12%", "$150", 0.12f),
                ReportsCategoryUi("entertainment", "Entertainment", "10%", "$125", 0.10f),
                ReportsCategoryUi("other", "Other", "14%", "$174", 0.14f),
            ),
    )

private const val PREVIEW_AVERAGE = 45L

private val previewWeekDays =
    listOf(
        Triple("M", "Mon · May 18", "$38" to 2),
        Triple("T", "Tue · May 19", "$57" to 3),
        Triple("W", "Wed · May 20", "$23" to 1),
        Triple("T", "Thu · May 21", "$78" to 3),
        Triple("F", "Fri · May 22", "$44" to 2),
        Triple("S", "Sat · May 23", "$0" to 0),
        Triple("S", "Sun · May 24", "$63" to 4),
    ).mapIndexed { index, (letter, caption, value) ->
        val bars = listOf(0.5f, 0.75f, 0.3f, 1f, 0.58f, 0f, 0.83f)
        ReportsWeekDayUi(
            startEpochMillis = 1_779_105_600_000L + index * 86_400_000L,
            letter = letter,
            barFraction = bars[index],
            totalLabel = value.first,
            entryCount = value.second,
            isFuture = false,
            captionLabel = caption,
            amountLabels = listOf(value.first).filter { value.second > 0 },
            differenceCents = (value.first.removePrefix("$").toLong() - PREVIEW_AVERAGE) * 100,
            differenceLabel = "$${abs(value.first.removePrefix("$").toLong() - PREVIEW_AVERAGE)}",
        )
    }

val previewReportsWeekly =
    ReportsUiState(
        periodLabel = "May 18 – May 24",
        totalLabel = "$312",
        dailyAvgLabel = "$45",
        daysLabel = "7 days in",
        categories =
            listOf(
                ReportsCategoryUi("food", "Food", "40%", "$125", 0.40f),
                ReportsCategoryUi("transport", "Transport", "25%", "$78", 0.25f),
                ReportsCategoryUi("shopping", "Shopping", "20%", "$62", 0.20f),
                ReportsCategoryUi("bills", "Bills", "15%", "$47", 0.15f),
            ),
        // Noon UTC keeps the weekday letters stable whatever time zone the preview runs in.
        periodStartEpochMillis = 1_779_105_600_000L,
        dailyBars = listOf(0.5f, 0.75f, 0.3f, 1f, 0.58f, 0.25f, 0.83f),
        weekDays = previewWeekDays,
    )

val previewReportsUncategorized =
    ReportsUiState(
        periodLabel = "May 2026",
        totalLabel = "$1,247",
        dailyAvgLabel = "$50",
        daysLabel = "25 days in",
        categories = emptyList(),
        uncategorized = true,
    )

val previewReportsEmpty =
    ReportsUiState(
        periodLabel = "",
        totalLabel = "",
        dailyAvgLabel = "",
        daysLabel = "",
        categories = emptyList(),
        empty = true,
    )

/** A specific past month with no spending, distinct from [previewReportsEmpty]'s global case. */
val previewReportsPeriodEmpty =
    ReportsUiState(
        periodLabel = "March 2026",
        totalLabel = "",
        dailyAvgLabel = "",
        daysLabel = "",
        categories = emptyList(),
        empty = true,
    )
