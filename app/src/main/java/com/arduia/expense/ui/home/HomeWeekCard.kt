package com.arduia.expense.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.R
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.proSelectableClickable
import com.arduia.expense.ui.preview.HomeDayPaceState
import com.arduia.expense.ui.preview.HomeWeekDay
import com.arduia.expense.ui.preview.HomeWeekState
import com.arduia.expense.ui.preview.HomeWhyState
import com.arduia.expense.ui.preview.previewHomeWeek
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

// Bar geometry follows the canvas: 64dp bar track, bars 60% of the cell up to 22dp wide.
private val BarTrackHeight = 64.dp
private val BarMaxWidth = 22.dp
private val BarStubHeight = 4.dp
private val BarMinHeight = 6.dp
private val PaceBarHeight = 6.dp
private const val BAR_WIDTH_FRACTION = 0.6f
private const val BAR_REST_ALPHA = 0.45f

/**
 * REQ-HOME-2 R5–R8: this week's bars, the selected day's caption, its pace line and, for a day
 * over pace, the "why" callout. Days after today are shown but cannot be selected.
 */
@Composable
internal fun HomeWeekCard(
    week: HomeWeekState,
    selectedIndex: Int,
    onSelectDay: (Int) -> Unit,
    whyExpanded: Boolean,
    onToggleWhy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val selected = week.days.getOrNull(selectedIndex) ?: return

    ProCard(modifier = modifier.fillMaxWidth(), padding = dimens.space12) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = dimens.space2),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.home_this_week).uppercase(),
                    style = typography.eyebrow,
                    color = colors.onSurfaceMuted,
                )
                Text(text = week.weekTotalLabel, style = typography.caption, color = colors.onSurfaceMuted)
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = dimens.space6),
                horizontalArrangement = Arrangement.spacedBy(dimens.space4),
            ) {
                week.days.forEachIndexed { index, day ->
                    HomeWeekBar(
                        day = day,
                        selected = index == selectedIndex,
                        onClick = { onSelectDay(index) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            HorizontalDivider(
                color = colors.lineSoft,
                modifier = Modifier.padding(top = dimens.space8, start = dimens.space2, end = dimens.space2),
            )
            HomeDaySummary(
                day = selected,
                whyExpanded = whyExpanded,
                onToggleWhy = onToggleWhy,
                modifier = Modifier.padding(top = dimens.space8, start = dimens.space2, end = dimens.space2),
            )
        }
    }
}

@Composable
private fun HomeWeekBar(
    day: HomeWeekDay,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val cellShape = ProExpenseTheme.shapes.chip
    val selectedLetterStyle = typography.captionMedium.copy(fontWeight = FontWeight.SemiBold)
    val description =
        if (day.isFuture) {
            day.caption
        } else {
            stringResource(R.string.home_week_bar_description, day.caption, day.totalLabel)
        }

    Column(
        modifier =
            modifier
                .clip(cellShape)
                .background(if (selected) colors.primaryTint else colors.surface)
                .proSelectableClickable(
                    selected = selected,
                    onClick = onClick,
                    enabled = !day.isFuture,
                ).clearAndSetSemantics { contentDescription = description }
                .padding(top = dimens.space6, bottom = dimens.space4),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(dimens.space6),
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth().height(BarTrackHeight),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val hasSpend = day.totalCents > 0L
            val barHeight =
                if (hasSpend) {
                    (BarTrackHeight * day.barFraction).coerceAtLeast(BarMinHeight)
                } else {
                    BarStubHeight
                }
            Box(
                modifier =
                    Modifier
                        .width(minOf(maxWidth * BAR_WIDTH_FRACTION, BarMaxWidth))
                        .height(barHeight)
                        .clip(cellShape)
                        .background(
                            when {
                                !hasSpend -> colors.lineStrong
                                selected -> colors.primary
                                else -> colors.primarySoft.copy(alpha = BAR_REST_ALPHA)
                            },
                        ),
            )
        }
        Text(
            text = day.letter,
            style = if (selected) selectedLetterStyle else typography.caption,
            color = if (selected) colors.onPrimaryTint else colors.onSurfaceMuted,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeDaySummary(
    day: HomeWeekDay,
    whyExpanded: Boolean,
    onToggleWhy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val count = day.entries.size

    Column(modifier = modifier.fillMaxWidth()) {
        // FlowRow: at large text the total moves under the date instead of colliding with it.
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(dimens.space4),
        ) {
            Text(
                text = day.caption,
                style = typography.captionMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.onSurface,
                modifier = Modifier.padding(end = dimens.space8),
            )
            Text(
                text =
                    stringResource(
                        R.string.home_day_total_entries,
                        day.totalLabel,
                        pluralStringResource(R.plurals.home_entries, count, count),
                    ),
                style = typography.caption,
                color = colors.onSurfaceVariant,
            )
        }
        day.pace?.let { pace ->
            HomePaceLine(
                pace = pace,
                why = day.why,
                whyExpanded = whyExpanded,
                onToggleWhy = onToggleWhy,
            )
        }
    }
}

@Composable
private fun HomePaceLine(
    pace: HomeDayPaceState,
    why: HomeWhyState?,
    whyExpanded: Boolean,
    onToggleWhy: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val ink = if (pace.isOver) colors.warning else colors.success
    val fill = if (pace.isOver) colors.highlight else colors.success
    val track = if (pace.isOver) colors.highlightTint else colors.successTint

    PaceBar(fraction = pace.barFraction, fill = fill, track = track)
    // The 48dp "Why?" target already spaces the line from the bar; without it, add the gap.
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = if (why == null) dimens.space8 else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space6),
    ) {
        ProIcon(
            glyph = if (pace.isOver) ProIconGlyph.Warning else ProIconGlyph.Check,
            contentDescription = null,
            tint = ink,
            size = dimens.iconTag,
        )
        Text(
            text =
                if (pace.isOver) {
                    stringResource(R.string.home_pace_over, pace.overLabel.orEmpty(), pace.safeLabel)
                } else {
                    stringResource(R.string.home_pace_on, pace.safeLabel)
                },
            style = typography.caption,
            color = ink,
            modifier = Modifier.weight(1f),
        )
        if (why != null) {
            ProTextAction(
                text = stringResource(if (whyExpanded) R.string.home_why_hide else R.string.home_why_show),
                onClick = onToggleWhy,
                style = typography.caption.copy(fontWeight = FontWeight.SemiBold),
                color = colors.primaryText,
            )
        }
    }
    if (why != null && whyExpanded) {
        Text(
            text = whyText(why),
            style = typography.caption,
            color = colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun PaceBar(
    fraction: Float,
    fill: Color,
    track: Color,
) {
    val dimens = ProExpenseTheme.dimensions
    Box(
        modifier =
            Modifier
                .padding(top = dimens.space8)
                .fillMaxWidth()
                .height(PaceBarHeight)
                .clip(ProExpenseTheme.shapes.chip)
                .background(track),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(fill),
        )
    }
}

@Composable
private fun whyText(why: HomeWhyState) =
    buildAnnotatedString {
        val template =
            stringResource(
                if (why.isToday) R.string.home_why_callout_today else R.string.home_why_callout_day,
                why.name,
                AMOUNT_TOKEN,
                why.percent,
            )
        val at = template.indexOf(AMOUNT_TOKEN)
        if (at < 0) {
            append(template)
        } else {
            append(template.substring(0, at))
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(why.amountLabel) }
            append(template.substring(at + AMOUNT_TOKEN.length))
        }
    }

private const val AMOUNT_TOKEN = "\u0000"

@Preview(showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun HomeWeekCardPreview() {
    ProExpenseTheme {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            HomeWeekCard(
                week = previewHomeWeek,
                selectedIndex = previewHomeWeek.todayIndex,
                onSelectDay = {},
                whyExpanded = true,
                onToggleWhy = {},
            )
            HomeWeekCard(
                week = previewHomeWeek,
                selectedIndex = 1,
                onSelectDay = {},
                whyExpanded = false,
                onToggleWhy = {},
            )
        }
    }
}
