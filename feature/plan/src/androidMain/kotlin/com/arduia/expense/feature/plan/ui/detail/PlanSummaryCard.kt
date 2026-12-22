package com.arduia.expense.feature.plan.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.plan.R
import com.arduia.expense.ui.design.EventBudgetTone
import com.arduia.expense.ui.design.ProBar
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProPercentRing
import com.arduia.expense.ui.design.eventBudgetBarColor
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

private const val PERCENT = 100f
private val RingStroke = 8.dp

/** The card that answers the plan's main question first. */
@Composable
internal fun PlanSummaryCard(
    summary: PlanSummaryUi,
    onRaiseLimit: () -> Unit,
    onSetBudget: () -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    PlanCard {
        Column(
            modifier = Modifier.padding(dimens.space16),
            verticalArrangement = Arrangement.spacedBy(dimens.space12),
        ) {
            when (summary) {
                is PlanSummaryUi.Ring -> RingSummary(summary, onRaiseLimit)
                is PlanSummaryUi.Pace -> PaceSummary(summary)
                is PlanSummaryUi.Plain -> PlainSummary(summary, onSetBudget)
                is PlanSummaryUi.Final -> FinalSummary(summary)
            }
        }
    }
}

@Composable
private fun RingSummary(
    summary: PlanSummaryUi.Ring,
    onRaiseLimit: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val accent = colors.eventBudgetBarColor(summary.tone)
    val over = summary.tone != EventBudgetTone.OnTrack
    val ring: @Composable () -> Unit = {
        ProPercentRing(
            fraction = summary.percent / PERCENT,
            label = "${summary.percent}%",
            ringColor = accent,
            trackColor = colors.primaryTint,
            size = dimens.planRingSize,
            stroke = RingStroke,
            labelStyle = typography.appBarTitle,
        )
    }
    val figures: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(dimens.space4)) {
            Text(text = summary.caption, style = typography.caption, color = colors.onSurfaceMuted)
            FitAmount(summary.amount, typography.summaryAmount, if (over) accent else colors.primaryText)
            Text(text = summary.spentLine, style = typography.caption, color = colors.onSurfaceMuted)
        }
    }
    if (planStacks()) {
        ring()
        figures(Modifier.fillMaxWidth())
    } else {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimens.space16),
        ) {
            ring()
            figures(Modifier.weight(1f))
        }
    }
    summary.notice?.let {
        SummaryNotice(
            text = it,
            tone = summary.tone,
            action = summary.action,
            onAction = onRaiseLimit,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SummaryNotice(
    text: String,
    tone: EventBudgetTone,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val (fill, ink) =
        when (tone) {
            EventBudgetTone.OnTrack -> colors.primaryTint to colors.onPrimaryTint
            EventBudgetTone.OverBudget -> colors.warningTint to colors.warning
            EventBudgetTone.SignificantlyOver -> colors.dangerTint to colors.danger
        }
    FlowRow(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(ProExpenseTheme.shapes.tile)
                .background(fill)
                .padding(horizontal = dimens.space12, vertical = dimens.space10),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = ProExpenseTheme.typography.bodyMedium,
            color = ink,
            modifier = Modifier.weight(1f),
        )
        action?.let {
            com.arduia.expense.ui.design.ProTextAction(
                text = it,
                onClick = onAction,
                style = ProExpenseTheme.typography.bodySemiBold,
                color = ink,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaceSummary(summary: PlanSummaryUi.Pace) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Text(text = summary.caption, style = typography.caption, color = colors.onSurfaceMuted)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(dimens.space8),
    ) {
        FitAmount(summary.amount, typography.summaryAmount, colors.primaryText, Modifier.alignByBaseline())
        Text(
            text = summary.suffix,
            style = typography.body,
            color = colors.onSurfaceVariant,
            modifier = Modifier.alignByBaseline(),
        )
    }
    summary.notice?.let {
        SummaryNotice(it, if (summary.noticeOver) EventBudgetTone.SignificantlyOver else EventBudgetTone.OnTrack)
    }
    ProBar(summary.progress)
    FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(text = summary.spentLine, style = typography.caption, color = colors.onSurfaceMuted)
        Text(text = summary.leftLine, style = typography.bodySemiBold, color = colors.onSurface)
    }
}

@Composable
private fun PlainSummary(
    summary: PlanSummaryUi.Plain,
    onSetBudget: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val typography = ProExpenseTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space4)) {
        Text(text = summary.caption, style = typography.caption, color = colors.onSurfaceMuted)
        FitAmount(summary.amount, typography.summaryAmount, colors.primaryText)
        summary.sub?.let { Text(text = it, style = typography.caption, color = colors.onSurfaceMuted) }
    }
    if (summary.canSetBudget) {
        ProButton(
            text = stringResource(R.string.plan_set_budget),
            onClick = onSetBudget,
            variant = ProButtonVariant.Secondary,
            fillMaxWidth = true,
        )
    }
}

@Composable
private fun FinalSummary(summary: PlanSummaryUi.Final) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val ink: Color =
        when (summary.over) {
            true -> colors.danger
            false -> colors.success
            null -> colors.onSurface
        }
    Column(verticalArrangement = Arrangement.spacedBy(dimens.space4)) {
        Text(
            text = stringResource(R.string.plan_final_result),
            style = typography.caption,
            color = colors.onSurfaceMuted,
        )
        FitAmount(summary.result, typography.summaryAmount, ink)
        summary.spentLine?.let { Text(text = it, style = typography.caption, color = colors.onSurfaceMuted) }
    }
    if (planStacks()) {
        Column(verticalArrangement = Arrangement.spacedBy(dimens.space8)) {
            summary.tiles.forEach { Tile(it, Modifier.fillMaxWidth()) }
        }
    } else {
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(dimens.space8),
        ) {
            summary.tiles.forEach { Tile(it, Modifier.weight(1f).fillMaxHeight()) }
        }
    }
}

@Composable
private fun Tile(
    tile: PlanTileUi,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Column(
        modifier =
            modifier
                .clip(ProExpenseTheme.shapes.tile)
                .background(colors.paper)
                .padding(horizontal = dimens.space10, vertical = dimens.space8),
    ) {
        Text(text = tile.label, style = ProExpenseTheme.typography.caption, color = colors.onSurfaceMuted)
        FitAmount(tile.value, ProExpenseTheme.typography.appBarTitle, colors.onSurface)
    }
}

@Preview(name = "Plan summaries", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun PlanSummaryPreview() {
    ProExpenseTheme {
        Column(
            modifier = Modifier.padding(ProExpenseTheme.dimensions.screenPadding),
            verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space12),
        ) {
            previewSummaries.forEach { PlanSummaryCard(it, onRaiseLimit = {}, onSetBudget = {}) }
        }
    }
}
