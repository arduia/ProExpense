package com.arduia.expense.feature.reports.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.reports.R
import com.arduia.expense.feature.reports.ui.preview.ReportsUiState
import com.arduia.expense.feature.reports.ui.preview.ReportsWeekDayUi
import com.arduia.expense.feature.reports.ui.preview.previewReportsWeekly
import com.arduia.expense.ui.design.ProDayCaptionRow
import com.arduia.expense.ui.design.ProThisWeekPill
import com.arduia.expense.ui.design.ProWeekBar
import com.arduia.expense.ui.design.ProWeekChart
import com.arduia.expense.ui.design.proCardShadow
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** The day selected when a week opens: today on the current week, else the last day (REQ-UI-3 Q2). */
internal fun defaultWeekDayIndex(days: List<ReportsWeekDayUi>): Int = days.indexOfLast { !it.isFuture }.coerceAtLeast(0)

/**
 * The week's total and average with a thin bar per day (REQ-HOME-5 R23): sliding across the bars reads a
 * day, lifting or tapping selects it, the caption opens it in Journal, and on any week but the current one
 * a This week pill jumps back. A sideways swipe outside the bars still moves the period.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReportsWeekBarsCard(
    state: ReportsUiState,
    modifier: Modifier = Modifier,
    onThisWeek: (() -> Unit)? = null,
    onOpenDay: (startEpochMillis: Long) -> Unit = {},
    previewActiveIndex: Int? = null,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val shape = ProExpenseTheme.shapes.card
    val days = state.weekDays
    var selectedIndex by rememberSaveable(state.periodStartEpochMillis) { mutableIntStateOf(defaultWeekDayIndex(days)) }
    var activeIndex by remember(state.periodStartEpochMillis) { mutableStateOf(previewActiveIndex) }
    val selected = days.getOrNull(activeIndex ?: selectedIndex) ?: return

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .proCardShadow(shape)
                .background(colors.surface, shape)
                .border(BorderStroke(1.dp, colors.line), shape)
                .padding(dimens.cardPadding),
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = state.periodLabel.uppercase(),
                style = ProExpenseTheme.typography.eyebrow,
                color = colors.onSurfaceMuted,
                modifier = Modifier.align(Alignment.CenterVertically),
            )
            if (onThisWeek != null) {
                ProThisWeekPill(text = stringResource(R.string.reports_this_week), onClick = onThisWeek)
            }
        }
        ReportsWeekHeadline(state, activeIndex?.let(days::getOrNull))
        ReportsWeekBars(
            days = days,
            selection = selectedIndex to activeIndex,
            growthKey = state.periodStartEpochMillis,
            onActive = { activeIndex = it },
            onSelect = { selectedIndex = it },
        )
        HorizontalDivider(color = colors.lineSoft, modifier = Modifier.padding(top = dimens.space8))
        ReportsWeekFooter(selected) { onOpenDay(selected.startEpochMillis) }
    }
}

@Composable
private fun ReportsWeekBars(
    days: List<ReportsWeekDayUi>,
    /** The selected day and the day under the finger. */
    selection: Pair<Int, Int?>,
    growthKey: Any,
    onActive: (Int?) -> Unit,
    onSelect: (Int) -> Unit,
) {
    ProWeekChart(
        bars =
            days.map { day ->
                ProWeekBar(
                    letter = day.letter,
                    amountLabels = day.amountLabels,
                    fraction = day.barFraction,
                    isFuture = day.isFuture,
                    description =
                        if (day.isFuture) {
                            day.captionLabel
                        } else {
                            stringResource(R.string.reports_week_bar_description, day.captionLabel, day.totalLabel)
                        },
                )
            },
        selectedIndex = selection.first,
        activeIndex = selection.second,
        onActive = { index, _ -> onActive(index) },
        onSelect = onSelect,
        growthKey = growthKey,
        maxBleed = ProExpenseTheme.dimensions.cardPadding,
    )
}

/** The selected day, a button into Journal, with its total and entries. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReportsWeekFooter(
    selected: ReportsWeekDayUi,
    onOpen: () -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        ProDayCaptionRow(
            caption = selected.captionLabel,
            openLabel = stringResource(R.string.reports_open_in_journal, selected.captionLabel),
            onClick = onOpen,
            modifier = Modifier.padding(end = dimens.space8),
        )
        Text(
            text =
                stringResource(
                    R.string.reports_day_total_entries,
                    selected.totalLabel,
                    if (selected.entryCount == 0) {
                        stringResource(R.string.reports_no_entries)
                    } else {
                        pluralStringResource(R.plurals.reports_entries, selected.entryCount, selected.entryCount)
                    },
                ),
            style = ProExpenseTheme.typography.caption,
            color = ProExpenseTheme.colors.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterVertically),
        )
    }
}

/** The week's total and average, or the day under the finger against that average. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReportsWeekHeadline(
    state: ReportsUiState,
    day: ReportsWeekDayUi?,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Column(modifier = Modifier.padding(top = dimens.space4, bottom = dimens.space8)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(dimens.space8)) {
            Text(
                text = day?.totalLabel ?: state.totalLabel,
                style = typography.summaryAmount,
                color = colors.onSurface,
                modifier = Modifier.alignByBaseline(),
            )
            Text(
                text = day?.captionLabel ?: stringResource(R.string.reports_week_spent),
                style = typography.bodyMedium,
                color = colors.onSurfaceMuted,
                modifier = Modifier.alignByBaseline(),
            )
        }
        Text(
            text =
                when {
                    day == null -> stringResource(R.string.reports_week_a_day, state.dailyAvgLabel)
                    day.entryCount == 0 -> stringResource(R.string.reports_week_nothing)
                    day.differenceCents > 0L -> stringResource(R.string.reports_week_above, day.differenceLabel)
                    day.differenceCents < 0L -> stringResource(R.string.reports_week_below, day.differenceLabel)
                    else -> stringResource(R.string.reports_week_at_average)
                },
            style = typography.caption,
            color = colors.onSurfaceMuted,
        )
    }
}

@Composable
private fun ReportsWeekCardPreviewHost(
    state: ReportsUiState,
    onThisWeek: (() -> Unit)? = null,
) {
    ProExpenseTheme {
        Box(modifier = Modifier.padding(16.dp)) { ReportsWeekBarsCard(state = state, onThisWeek = onThisWeek) }
    }
}

@Preview(name = "Reports week card — current week", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun ReportsWeekCardCurrentPreview() {
    ReportsWeekCardPreviewHost(previewReportsWeekly)
}

@Preview(name = "Reports week card — past week", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun ReportsWeekCardPastPreview() {
    ReportsWeekCardPreviewHost(previewReportsWeekly, onThisWeek = {})
}

@Preview(
    name = "Reports week card — 200% font",
    showBackground = true,
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    fontScale = 2f,
)
@Composable
private fun ReportsWeekCardLargeFontPreview() {
    ReportsWeekCardPreviewHost(previewReportsWeekly, onThisWeek = {})
}

@Preview(name = "Reports week card — sliding", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun ReportsWeekCardSlidingPreview() {
    ProExpenseTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            ReportsWeekBarsCard(state = previewReportsWeekly, previewActiveIndex = 3)
        }
    }
}
