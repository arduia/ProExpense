package com.arduia.expense.ui.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProColors
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlin.math.roundToInt

fun ProColors.eventBudgetBarColor(tone: EventBudgetTone): Color =
    when (tone) {
        EventBudgetTone.OnTrack -> primary
        EventBudgetTone.OverBudget -> warning
        EventBudgetTone.SignificantlyOver -> danger
    }

data class EventBudgetSummaryState(
    val eyebrow: String,
    val remainingLabel: String,
    val spentLabel: String? = null,
    val budgetLabel: String? = null,
    val spentCaption: String? = null,
    val budgetCaption: String? = null,
    val progress: Float,
    val tone: EventBudgetTone = EventBudgetTone.OnTrack,
    val footerStartLabel: String? = null,
    val footerEndLabel: String? = null,
    val overNoticeLabel: String? = null,
    val isFinal: Boolean = false,
    /** Ring label, e.g. "38%" or "111%"; derived from [progress] when null. */
    val percentLabel: String? = null,
    /** Small caption under the ring percent, e.g. "Spent" or "Final". */
    val ringCaption: String? = null,
)

@Composable
fun EventBudgetSummaryCard(
    state: EventBudgetSummaryState,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    val accent =
        when {
            state.isFinal -> colors.onSurfaceMuted
            else -> colors.eventBudgetBarColor(state.tone)
        }
    val containerColor = if (state.isFinal) colors.paperAlt else colors.surface
    val borderColor =
        when {
            state.isFinal -> Color.Transparent
            state.tone == EventBudgetTone.OnTrack -> colors.line
            else -> accent
        }
    val trackColor = if (state.isFinal) colors.lineStrong else colors.paperAlt
    val barFill = if (state.isFinal) colors.muted2 else accent

    val ringTrack = if (state.isFinal) colors.lineStrong else colors.primaryTint
    val shape = ProExpenseTheme.shapes.heroCard
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .then(if (state.isFinal) Modifier else Modifier.proCardShadow(shape))
                .clip(shape)
                .then(
                    if (borderColor != Color.Transparent) {
                        Modifier.border(BorderStroke(1.dp, borderColor), shape)
                    } else {
                        Modifier
                    },
                ).background(containerColor)
                .padding(dimens.cardPadding),
        verticalArrangement = Arrangement.spacedBy(dimens.space16),
    ) {
        RowOrStack(gap = dimens.space16, endAligned = false) {
            ProPercentRing(
                fraction = state.progress,
                label = state.percentLabel ?: "${(state.progress * 100).roundToInt()}%",
                ringColor = barFill,
                trackColor = ringTrack,
                size = SummaryRingSize,
                stroke = SummaryRingStroke,
                labelStyle = typography.cardAmount,
                caption = state.ringCaption,
            )
            Column(verticalArrangement = Arrangement.spacedBy(dimens.space4)) {
                Text(
                    text = state.eyebrow,
                    style = typography.eyebrow,
                    color =
                        if (state.isFinal || state.tone == EventBudgetTone.OnTrack) {
                            colors.onSurfaceMuted
                        } else {
                            accent
                        },
                )
                BasicText(
                    text = state.remainingLabel,
                    style =
                        typography.summaryAmount.copy(
                            color = if (state.isFinal) colors.onSurfaceVariant else accent,
                        ),
                    maxLines = 1,
                    softWrap = false,
                    autoSize =
                        TextAutoSize.StepBased(
                            minFontSize = typography.cardAmount.fontSize,
                            maxFontSize = typography.summaryAmount.fontSize,
                        ),
                )
            }
        }

        if (state.spentLabel != null && state.budgetLabel != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(dimens.space8)) {
                SummaryStatTile(state.spentCaption.orEmpty(), state.spentLabel, Modifier.weight(1f))
                SummaryStatTile(state.budgetCaption.orEmpty(), state.budgetLabel, Modifier.weight(1f))
            }
        }

        if (state.overNoticeLabel != null) {
            Text(
                text = state.overNoticeLabel,
                style = typography.bodySemiBold,
                color = accent,
            )
        } else if (state.footerStartLabel != null || state.footerEndLabel != null) {
            RowOrStack(gap = dimens.space12, endAligned = true) {
                Text(
                    text = state.footerStartLabel.orEmpty(),
                    style = typography.caption,
                    color = colors.onSurfaceMuted,
                )
                Text(
                    text = state.footerEndLabel.orEmpty(),
                    style = typography.caption,
                    color = colors.onSurfaceMuted,
                )
            }
        }
    }
}

@Composable
private fun SummaryStatTile(
    caption: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Column(
        modifier =
            modifier
                .background(colors.paperAlt, ProExpenseTheme.shapes.tile)
                .padding(horizontal = dimens.space12, vertical = dimens.space10),
    ) {
        Text(text = caption, style = ProExpenseTheme.typography.caption, color = colors.onSurfaceMuted)
        Text(text = value, style = ProExpenseTheme.typography.bodySemiBold, color = colors.onSurface)
    }
}

/**
 * Lays out two children side by side when both fit at their natural width; otherwise stacks the
 * second under the first, so large text never breaks an amount or runs two captions together.
 */
@Composable
private fun RowOrStack(
    gap: Dp,
    endAligned: Boolean,
    content: @Composable () -> Unit,
) {
    Layout(content = content, modifier = Modifier.fillMaxWidth()) { measurables, constraints ->
        val first = measurables[0]
        val second = measurables[1]
        val gapPx = gap.roundToPx()
        val maxWidth = constraints.maxWidth
        val fits =
            first.maxIntrinsicWidth(Constraints.Infinity) + gapPx +
                second.maxIntrinsicWidth(Constraints.Infinity) <= maxWidth
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val a = first.measure(loose)
        if (fits) {
            val b = second.measure(loose.copy(maxWidth = (maxWidth - a.width - gapPx).coerceAtLeast(0)))
            val height = maxOf(a.height, b.height)
            layout(maxWidth, height) {
                a.placeRelative(0, (height - a.height) / 2)
                b.placeRelative(if (endAligned) maxWidth - b.width else a.width + gapPx, (height - b.height) / 2)
            }
        } else {
            val b = second.measure(loose)
            layout(maxWidth, a.height + gapPx + b.height) {
                a.placeRelative(0, 0)
                b.placeRelative(0, a.height + gapPx)
            }
        }
    }
}

private val SummaryRingSize = 88.dp
private val SummaryRingStroke = 9.dp

@Preview(showBackground = true, widthDp = 380)
@Composable
private fun EventBudgetSummaryCardPreview() {
    ProExpenseTheme {
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            EventBudgetSummaryCard(
                EventBudgetSummaryState(
                    eyebrow = "REMAINING",
                    remainingLabel = "$1,240",
                    spentLabel = "$760",
                    budgetLabel = "$2,000",
                    spentCaption = "Spent",
                    budgetCaption = "Budget",
                    progress = 0.38f,
                    tone = EventBudgetTone.OnTrack,
                    footerStartLabel = "38% spent",
                    footerEndLabel = "$88/day pace",
                ),
            )
            EventBudgetSummaryCard(
                EventBudgetSummaryState(
                    eyebrow = "OVER BUDGET",
                    remainingLabel = "−$22",
                    spentLabel = "$422",
                    budgetLabel = "$400",
                    spentCaption = "Spent",
                    budgetCaption = "Budget",
                    progress = 1f,
                    tone = EventBudgetTone.OverBudget,
                    overNoticeLabel = "Over budget by $22 (105%)",
                ),
            )
            EventBudgetSummaryCard(
                EventBudgetSummaryState(
                    eyebrow = "FINAL · REMAINING",
                    remainingLabel = "$340",
                    progress = 0.575f,
                    isFinal = true,
                ),
            )
        }
    }
}

@Preview(name = "Summary card — 200% text, narrow", showBackground = true, widthDp = 320, fontScale = 2f)
@Composable
private fun EventBudgetSummaryCardLargeTextPreview() {
    ProExpenseTheme {
        EventBudgetSummaryCard(
            EventBudgetSummaryState(
                eyebrow = "REMAINING",
                remainingLabel = "$1,240",
                spentLabel = "$760",
                budgetLabel = "$2,000",
                spentCaption = "Spent",
                budgetCaption = "Budget",
                progress = 0.38f,
                footerStartLabel = "38% spent",
                footerEndLabel = "$88/day pace",
            ),
            modifier = Modifier.padding(16.dp),
        )
    }
}
