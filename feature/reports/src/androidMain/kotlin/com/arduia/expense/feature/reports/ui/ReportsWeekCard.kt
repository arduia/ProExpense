package com.arduia.expense.feature.reports.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arduia.expense.feature.reports.R
import com.arduia.expense.feature.reports.ui.preview.ReportsUiState
import com.arduia.expense.feature.reports.ui.preview.ReportsWeekDayUi
import com.arduia.expense.feature.reports.ui.preview.previewReportsWeekly
import com.arduia.expense.ui.design.ProDayCaptionRow
import com.arduia.expense.ui.design.ProThisWeekPill
import com.arduia.expense.ui.design.proCardShadow
import com.arduia.expense.ui.design.proSelectable
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

private val WeekBarTrackHeight = 96.dp
private val WeekBarStubHeight = 4.dp
private val WeekBarMinHeight = 6.dp
private val WeekBarMaxWidth = 28.dp
private const val WEEK_BAR_WIDTH_FRACTION = 0.6f
private const val WEEK_BAR_REST_ALPHA = 0.45f
private const val WEEK_FUTURE_ALPHA = 0.38f
private const val WEEK_LABEL_MIN_SP = 8f

/** The day selected when a week opens: today on the current week, else the last day (REQ-UI-3 Q2). */
internal fun defaultWeekDayIndex(days: List<ReportsWeekDayUi>): Int = days.indexOfLast { !it.isFuture }.coerceAtLeast(0)

/**
 * Week total with one tappable bar per day (REQ-UI-3 R4, R5): tapping a bar selects the day (its amount
 * above the bar, its caption and total below), the caption opens that day in Journal, and on any week but
 * the current one a This week pill jumps back. Bars carry no drag modifier so the period pager still wins.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReportsWeekBarsCard(
    state: ReportsUiState,
    modifier: Modifier = Modifier,
    onThisWeek: (() -> Unit)? = null,
    onOpenDay: (startEpochMillis: Long) -> Unit = {},
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.card
    val days = state.weekDays
    var selectedIndex by rememberSaveable(state.periodStartEpochMillis) { mutableIntStateOf(defaultWeekDayIndex(days)) }
    val selected = days.getOrNull(selectedIndex) ?: return
    val haptics = LocalHapticFeedback.current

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
                style = typography.eyebrow,
                color = colors.onSurfaceMuted,
                modifier = Modifier.align(Alignment.CenterVertically),
            )
            if (onThisWeek != null) {
                ProThisWeekPill(text = stringResource(R.string.reports_this_week), onClick = onThisWeek)
            }
        }
        Text(
            text = state.totalLabel,
            style = typography.summaryAmount,
            color = colors.onSurface,
            modifier = Modifier.padding(top = dimens.space4, bottom = dimens.space8),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(dimens.space4)) {
            days.forEachIndexed { index, day ->
                ReportsWeekBar(
                    day = day,
                    selected = index == selectedIndex,
                    onClick = {
                        if (index != selectedIndex) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedIndex = index
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        HorizontalDivider(color = colors.lineSoft, modifier = Modifier.padding(top = dimens.space8))
        FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            ProDayCaptionRow(
                caption = selected.captionLabel,
                openLabel = stringResource(R.string.reports_open_in_journal, selected.captionLabel),
                onClick = { onOpenDay(selected.startEpochMillis) },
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
                style = typography.caption,
                color = colors.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterVertically),
            )
        }
    }
}

@Composable
private fun ReportsWeekBar(
    day: ReportsWeekDayUi,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val cellShape = ProExpenseTheme.shapes.chip
    val hasSpend = day.barFraction > 0f
    val description =
        if (day.isFuture) day.captionLabel else stringResource(R.string.reports_week_bar_description, day.captionLabel, day.totalLabel)
    val barColor =
        when {
            !hasSpend -> colors.lineStrong
            selected -> colors.primary
            else -> colors.primarySoft.copy(alpha = WEEK_BAR_REST_ALPHA)
        }

    Column(
        modifier =
            modifier
                .clip(cellShape)
                .background(if (selected) colors.primaryTint else colors.surface)
                .alpha(if (day.isFuture) WEEK_FUTURE_ALPHA else 1f)
                .proSelectable(selected = selected, onClick = onClick, shape = cellShape, enabled = !day.isFuture)
                .clearAndSetSemantics { contentDescription = description }
                .padding(top = dimens.space4, bottom = dimens.space4),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(dimens.space4),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().heightIn(min = typography.caption.lineHeight.value.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                val labelStyle = typography.caption.copy(fontWeight = FontWeight.SemiBold, color = colors.primaryText)
                // The caption row below always carries the full figure, so a huge amount shrinks here instead
                // of spilling past the cell.
                BasicText(
                    text = day.totalLabel,
                    style = labelStyle.copy(textAlign = TextAlign.Center),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    autoSize =
                        TextAutoSize.StepBased(
                            minFontSize = WEEK_LABEL_MIN_SP.sp,
                            maxFontSize = labelStyle.fontSize,
                        ),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = dimens.space4),
                )
            } else {
                Text(text = " ", style = typography.caption, maxLines = 1)
            }
        }
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth().height(WeekBarTrackHeight),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val barHeight =
                if (hasSpend) (WeekBarTrackHeight * day.barFraction).coerceAtLeast(WeekBarMinHeight) else WeekBarStubHeight
            Box(
                modifier =
                    Modifier
                        .width(minOf(maxWidth * WEEK_BAR_WIDTH_FRACTION, WeekBarMaxWidth))
                        .height(barHeight)
                        .clip(ProExpenseTheme.shapes.chip)
                        .background(barColor),
            )
        }
        Text(
            text = day.letter,
            style = if (selected) typography.captionMedium.copy(fontWeight = FontWeight.SemiBold) else typography.caption,
            color = if (selected) colors.onPrimaryTint else colors.onSurfaceMuted,
            textAlign = TextAlign.Center,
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
