package com.arduia.expense.ui.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/**
 * Previous / next week controls around a week label — the one header for every week stepper
 * (Journal's week strip, Home's week card). The controls are 48dp icon targets; a disabled control
 * is dimmed and inert. With [fillLabel] the label takes the free width and is centred (Journal);
 * without it the row hugs its content so the caller can place trailing content after it (Home).
 * The label is a polite live region, so a week change is announced. A [summary] draws the week's total
 * under the dates (Journal); a long one wraps inside the label and never moves the arrows off the row.
 */
@Composable
fun ProWeekStepperHeader(
    label: String,
    previousContentDescription: String,
    nextContentDescription: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    canGoPrevious: Boolean = true,
    canGoNext: Boolean = true,
    fillLabel: Boolean = true,
    summary: ProWeekSummary? = null,
    summaryTuck: Dp = 0.dp,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        ProStepperControl(
            glyph = ProIconGlyph.Back,
            contentDescription = previousContentDescription,
            enabled = canGoPrevious,
            onClick = onPrevious,
        )
        if (summary != null) {
            WeekSummaryLabel(
                label = label,
                summary = summary,
                modifier = Modifier.weight(1f, fill = fillLabel).tuck(summaryTuck),
            )
        } else {
            WeekLabel(label = label, fill = fillLabel)
        }
        ProStepperControl(
            glyph = ProIconGlyph.ChevronRight,
            contentDescription = nextContentDescription,
            enabled = canGoNext,
            onClick = onNext,
        )
    }
}

/** Lets the dates reach [by] into the empty edge of each arrow's tap area, where a small phone has no other room. */
private fun Modifier.tuck(by: Dp): Modifier =
    layout { measurable, constraints ->
        val tuck = by.roundToPx()
        val placeable = measurable.measure(constraints.offset(horizontal = 2 * tuck))
        layout(constraints.constrainWidth(placeable.width - 2 * tuck), placeable.height) {
            placeable.placeRelative(-tuck, 0)
        }
    }

/** A week's [total] and the word that says what it is, e.g. "spent". */
data class ProWeekSummary(
    val total: String,
    val caption: String,
)

@Composable
private fun RowScope.WeekLabel(
    label: String,
    fill: Boolean,
) {
    val dimens = ProExpenseTheme.dimensions
    Text(
        text = label.uppercase(),
        style = ProExpenseTheme.typography.eyebrow,
        color = ProExpenseTheme.colors.onSurfaceMuted,
        textAlign = TextAlign.Center,
        modifier =
            (if (fill) Modifier.weight(1f) else Modifier.padding(horizontal = dimens.space2))
                .semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeekSummaryLabel(
    label: String,
    summary: ProWeekSummary,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Column(
        modifier =
            modifier
                .widthIn(min = dimens.weekLabelMinWidth)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(text = label, style = typography.monoFigure, color = colors.onSurfaceVariant)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(dimens.space4),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = summary.total, style = typography.weekAmount, color = colors.onSurface)
            Text(text = summary.caption, style = typography.caption, color = colors.onSurfaceMuted)
        }
    }
}

@Composable
internal fun ProStepperControl(
    glyph: ProIconGlyph,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .alpha(if (enabled) 1f else WEEK_STEPPER_DISABLED_ALPHA)
            .proIconClickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        ProIcon(
            glyph = glyph,
            contentDescription = contentDescription,
            tint = ProExpenseTheme.colors.onSurfaceMuted,
            size = ProExpenseTheme.dimensions.iconInline,
        )
    }
}

private const val WEEK_STEPPER_DISABLED_ALPHA = 0.38f

@Preview(name = "Week stepper — centred label", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun ProWeekStepperHeaderPreview() {
    ProExpenseTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            ProWeekStepperHeader(
                label = "May 25 – May 31",
                previousContentDescription = "Previous week",
                nextContentDescription = "Next week",
                onPrevious = {},
                onNext = {},
                canGoNext = false,
            )
            ProWeekStepperHeader(
                label = "This week",
                previousContentDescription = "Previous week",
                nextContentDescription = "Next week",
                onPrevious = {},
                onNext = {},
                canGoPrevious = false,
                canGoNext = false,
                fillLabel = false,
            )
            ProWeekStepperHeader(
                label = "May 18 – 24",
                previousContentDescription = "Previous week",
                nextContentDescription = "Next week",
                onPrevious = {},
                onNext = {},
                fillLabel = false,
                summary = ProWeekSummary(total = "$127.50", caption = "spent"),
            )
        }
    }
}
