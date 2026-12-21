package com.arduia.expense.ui.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.shared.R
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlin.math.roundToInt

data class EventBudgetCardState(
    val id: String = "",
    val title: String,
    val dateRange: String,
    val spentLabel: String,
    val budgetLabel: String,
    val progress: Float,
    val isOverBudget: Boolean = false,
    val overAmountLabel: String? = null,
    val dailyAverageLabel: String? = null,
    /** Rounded percent over 100 (US-PLN-1): 0 normal, 1-10 warning (amber), >10 danger (red, bold). */
    val overBudgetPercent: Int = 0,
    /** "$1,240 left" or "$45 over" — the ring card's bottom line. Falls back to [spentLabel]. */
    val remainingLabel: String? = null,
    val isClosed: Boolean = false,
    /** Plan type glyph and name for the card's tile and pill (null hides them). */
    val typeGlyph: ProIconGlyph? = null,
    val typeLabel: String? = null,
    /** Pill text in place of [typeLabel] while over the limit ("OVER"). */
    val overPillLabel: String? = null,
    /** Large amount and its caption ("$360" / "left"); null keeps the single [remainingLabel] line. */
    val amountLabel: String? = null,
    val amountCaption: String? = null,
    /** False for a plan without a limit: no ring, the amount alone. */
    val hasRing: Boolean = true,
) {
    /** Whole percent of the budget spent, past 100 when over (ring label). */
    val spentPercent: Int
        get() = if (overBudgetPercent > 0) FULL_PERCENT + overBudgetPercent else (progress * FULL_PERCENT).roundToInt()
}

/** Grid tile of the Plans hub (REQ-PLN-4 hub): type tile and pill, name, dates, then ring + amount or amount alone. */
@Composable
fun EventRingCard(
    state: EventBudgetCardState,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.card
    Column(
        modifier =
            modifier
                .proCardShadow(shape)
                .background(colors.surface, shape)
                .border(BorderStroke(1.dp, colors.line), shape)
                .padding(dimens.space14),
        verticalArrangement = Arrangement.spacedBy(dimens.space4),
    ) {
        PlanCardHeader(state)
        Text(
            text = state.title,
            style = typography.bodySemiBold,
            color = colors.onSurface,
            maxLines = 2,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
        if (state.dateRange.isNotEmpty()) {
            Text(text = state.dateRange, style = typography.caption, color = colors.onSurfaceMuted)
        }
        PlanCardSummaryBlock(state)
    }
}

private fun EventBudgetCardState.typeTone(): PlanTypeTone =
    when {
        isClosed -> PlanTypeTone.Muted
        isOverBudget -> PlanTypeTone.Over
        else -> PlanTypeTone.Normal
    }

@Composable
private fun PlanCardHeader(state: EventBudgetCardState) {
    if (state.typeGlyph == null && state.typeLabel == null) return
    val dimens = ProExpenseTheme.dimensions
    val tone = state.typeTone()
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = dimens.space6),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        if (state.typeGlyph != null) PlanTypeTile(glyph = state.typeGlyph, tone = tone)
        val pill = if (state.isOverBudget && !state.isClosed) state.overPillLabel else state.typeLabel
        if (pill != null) {
            PlanTypePill(
                label = pill,
                tone = tone,
                modifier = Modifier.padding(start = dimens.space8).weight(1f, fill = false),
            )
        }
    }
}

@Composable
private fun PlanCardRing(
    state: EventBudgetCardState,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val ringColor =
        when {
            state.isClosed -> colors.onSurfaceMuted
            state.overBudgetPercent > OVER_DANGER_PERCENT -> colors.danger
            state.overBudgetPercent > 0 -> colors.warning
            else -> colors.primary
        }
    val trackColor =
        when {
            state.isClosed -> colors.paperAlt
            state.isOverBudget -> colors.dangerTint
            else -> colors.primaryTint
        }
    ProPercentRing(
        fraction = state.progress,
        label = "${state.spentPercent}%",
        ringColor = ringColor,
        trackColor = trackColor,
        labelColor = if (state.isOverBudget && !state.isClosed) colors.danger else colors.onSurface,
        labelStyle = ProExpenseTheme.typography.captionMedium,
        size = EventRingSize,
        modifier = modifier,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlanCardSummaryBlock(state: EventBudgetCardState) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    when {
        state.amountLabel == null -> {
            PlanCardRing(state, Modifier.padding(top = dimens.space8))
            Text(
                text = state.remainingLabel ?: state.spentLabel,
                style = typography.body,
                color = if (state.isOverBudget) colors.danger else colors.onSurface,
                modifier = Modifier.padding(top = dimens.space4),
            )
        }
        state.hasRing ->
            // The amount drops under the ring when it can't sit beside it (large text).
            FlowRow(
                modifier = Modifier.padding(top = dimens.space8),
                horizontalArrangement = Arrangement.spacedBy(dimens.space12),
                verticalArrangement = Arrangement.spacedBy(dimens.space8),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                PlanCardRing(state)
                PlanCardAmount(state = state, amountStyle = typography.sectionHead)
            }
        else ->
            PlanCardAmount(
                state = state,
                amountStyle = typography.cardAmount,
                modifier = Modifier.padding(top = dimens.space8),
            )
    }
}

@Composable
private fun PlanCardAmount(
    state: EventBudgetCardState,
    amountStyle: androidx.compose.ui.text.TextStyle,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val amountColor =
        when {
            state.isClosed || !state.hasRing -> colors.onSurface
            state.isOverBudget -> colors.danger
            else -> colors.success
        }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space2)) {
        Text(text = state.amountLabel.orEmpty(), style = amountStyle, color = amountColor, maxLines = 1)
        if (!state.amountCaption.isNullOrEmpty()) {
            Text(text = state.amountCaption, style = ProExpenseTheme.typography.caption, color = colors.onSurfaceMuted)
        }
    }
}

/** How a plan's type tile and pill are tinted: normal, over its limit, or closed. */
enum class PlanTypeTone { Normal, Over, Muted }

/** Rounded tile with the plan type's glyph — Plans hub cards, empty-state type cards and the setup header. */
@Composable
fun PlanTypeTile(
    glyph: ProIconGlyph,
    modifier: Modifier = Modifier,
    tone: PlanTypeTone = PlanTypeTone.Normal,
    size: androidx.compose.ui.unit.Dp = ProExpenseTheme.dimensions.space38,
) {
    val colors = ProExpenseTheme.colors
    val (fill, tint) =
        when (tone) {
            PlanTypeTone.Normal -> colors.primaryTint to colors.onPrimaryTint
            PlanTypeTone.Over -> colors.highlightTint to colors.highlightDeep
            PlanTypeTone.Muted -> colors.paperAlt to colors.onSurfaceMuted
        }
    Box(
        modifier = modifier.size(size).clip(ProExpenseTheme.shapes.tile).background(fill),
        contentAlignment = Alignment.Center,
    ) {
        ProIcon(
            glyph = glyph,
            contentDescription = null,
            tint = tint,
            size = ProExpenseTheme.dimensions.iconInline + 4.dp,
        )
    }
}

/** Mono uppercase pill naming the plan type (EVENT, TRIP, GROUP) or OVER when past the limit. */
@Composable
fun PlanTypePill(
    label: String,
    modifier: Modifier = Modifier,
    tone: PlanTypeTone = PlanTypeTone.Normal,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val (fill, ink) =
        when (tone) {
            PlanTypeTone.Normal -> colors.primaryTint to colors.onPrimaryTint
            PlanTypeTone.Over -> colors.dangerTint to colors.danger
            PlanTypeTone.Muted -> colors.paperAlt to colors.onSurfaceMuted
        }
    Text(
        text = label.uppercase(),
        style = ProExpenseTheme.typography.eyebrow,
        color = ink,
        maxLines = 1,
        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        modifier =
            modifier
                .clip(ProExpenseTheme.shapes.chip)
                .background(fill)
                .padding(horizontal = dimens.space8, vertical = dimens.space2),
    )
}

private val EventRingSize = 56.dp
private const val FULL_PERCENT = 100
private const val OVER_DANGER_PERCENT = 10

@Composable
fun EventBudgetCard(
    state: EventBudgetCardState,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val isDanger = state.overBudgetPercent > 10
    val isWarning = state.overBudgetPercent in 1..10
    val progressColor =
        when {
            isDanger -> colors.danger
            isWarning -> colors.warning
            else -> colors.primary
        }
    val spentColor = if (state.isOverBudget) colors.danger else colors.onSurface

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(ProExpenseTheme.shapes.card)
                .border(BorderStroke(1.dp, colors.line), ProExpenseTheme.shapes.card)
                .background(colors.surface)
                .padding(dimens.cardPadding),
        verticalArrangement = Arrangement.spacedBy(dimens.space8),
    ) {
        // Canvas mirrors amount/budget onto the title/date rows (two rows total, not four) — the
        // second row is indented by icon-width + gap so the date lines up under the title text.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(dimens.space12),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(dimens.quickAccessIconSize)
                            .clip(ProExpenseTheme.shapes.tile)
                            .background(colors.primaryTint),
                    contentAlignment = Alignment.Center,
                ) {
                    ProIcon(
                        glyph = ProIconGlyph.FeatEvents,
                        contentDescription = null,
                        // primary (not primaryDeep) — primaryDeep is tuned for on-light-surface
                        // contexts (pressed buttons) and reads near-invisible against the dark
                        // theme's own low-alpha primaryTint wash.
                        tint = colors.primary,
                        size = dimens.iconInline + 4.dp,
                    )
                }
                Text(
                    text = state.title,
                    style = typography.bodySemiBold,
                    color = colors.onSurface,
                )
            }
            EventBudgetHeaderTrailing(state = state, isWarning = isWarning, isDanger = isDanger, spentColor = spentColor)
        }

        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = dimens.quickAccessIconSize + dimens.space12),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                text = state.dateRange,
                style = typography.caption,
                color = colors.onSurfaceMuted,
                modifier = Modifier.weight(1f),
            )
            EventBudgetMetaTrailing(state = state, isWarning = isWarning, isDanger = isDanger, spentColor = spentColor)
        }

        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(ProExpenseTheme.shapes.chip)
                    .background(colors.paperAlt),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(state.progress.coerceIn(0f, 1f))
                        .height(6.dp)
                        .clip(ProExpenseTheme.shapes.chip)
                        .background(progressColor)
                        .align(Alignment.CenterStart),
            )
        }
    }
}

@Composable
private fun EventBudgetHeaderTrailing(
    state: EventBudgetCardState,
    isWarning: Boolean,
    isDanger: Boolean,
    spentColor: Color,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    if (isWarning || isDanger) {
        val chipColor = if (isDanger) colors.danger else colors.warning
        val chipText =
            if (state.overAmountLabel != null) {
                stringResource(R.string.event_over_budget_by, state.overAmountLabel, state.overBudgetPercent)
            } else {
                stringResource(R.string.event_over_budget)
            }
        Text(
            text = chipText,
            style = if (isDanger) typography.bodySemiBold.copy(fontSize = typography.caption.fontSize) else typography.caption,
            color = chipColor,
            modifier =
                Modifier
                    .border(BorderStroke(1.dp, chipColor), ProExpenseTheme.shapes.chip)
                    .padding(horizontal = dimens.space8, vertical = dimens.space4),
        )
    } else {
        Text(
            text = state.spentLabel,
            style = typography.sectionHead,
            color = spentColor,
            textDecoration = if (state.isOverBudget) TextDecoration.LineThrough else null,
        )
    }
}

@Composable
private fun EventBudgetMetaTrailing(
    state: EventBudgetCardState,
    isWarning: Boolean,
    isDanger: Boolean,
    spentColor: Color,
) {
    val colors = ProExpenseTheme.colors
    val typography = ProExpenseTheme.typography

    Column(horizontalAlignment = Alignment.End) {
        // The chip already took the amount's usual slot above, so the amount still needs to show
        // somewhere — this is the fallback spot for the warning/danger state.
        if (isWarning || isDanger) {
            Text(
                text = state.spentLabel,
                style = typography.bodySemiBold,
                color = spentColor,
                textDecoration = if (state.isOverBudget) TextDecoration.LineThrough else null,
            )
        }
        if (state.isOverBudget && state.overAmountLabel != null) {
            Text(
                text = state.overAmountLabel,
                style = typography.caption,
                color = colors.onSurfaceMuted,
            )
        }
        Text(
            text = state.budgetLabel,
            style = typography.caption,
            color = colors.onSurfaceMuted,
        )
        if (!state.dailyAverageLabel.isNullOrBlank()) {
            Text(
                text = state.dailyAverageLabel,
                style = typography.caption,
                color = colors.onSurfaceMuted,
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 380)
@Composable
private fun EventBudgetCardPreview() {
    ProExpenseTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            EventBudgetCard(
                EventBudgetCardState(
                    title = "Bali Trip",
                    dateRange = "May 12 — May 26",
                    spentLabel = "$1,240",
                    budgetLabel = "of $2,000",
                    progress = 0.62f,
                ),
            )
            EventBudgetCard(
                EventBudgetCardState(
                    title = "Birthday party",
                    dateRange = "Apr 20 — Apr 20",
                    spentLabel = "$545",
                    budgetLabel = "of $500",
                    progress = 1f,
                    isOverBudget = true,
                    overAmountLabel = "over",
                ),
            )
        }
    }
}
