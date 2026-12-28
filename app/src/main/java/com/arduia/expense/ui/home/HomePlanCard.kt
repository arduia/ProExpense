package com.arduia.expense.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.arduia.expense.R
import com.arduia.expense.domain.PlanType
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProInlineTextAction
import com.arduia.expense.ui.design.currencySymbol
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

@Composable
internal fun HomePlanBody(
    card: HomeCard.RunningPlan,
    actions: HomeCardActions,
    headEnd: Dp,
) {
    val dimens = ProExpenseTheme.dimensions
    val planId = card.plan.id.value
    HomePlanHeader(card, onOpen = { actions.onOpenPlan(planId) }, Modifier.padding(end = headEnd))
    HomePlanFigures(card)
    HomePlanButton(
        card = card,
        onAdd = { actions.onAddToPlan(planId, card.addCurrency) },
        modifier = Modifier.padding(top = dimens.space12),
    )
}

@Composable
private fun HomePlanHeader(
    card: HomeCard.RunningPlan,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val openLabel = stringResource(R.string.home_card_open_a11y, card.plan.name)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(dimens.space8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HomeCardEyebrow(planEyebrow(card), Modifier.weight(1f), color = colors.tagDeep)
        ProInlineTextAction(
            text = stringResource(R.string.home_card_open),
            onClick = onOpen,
            modifier = Modifier.semantics { contentDescription = openLabel },
        )
    }
}

/** The plan's name gives way on a narrow phone; the currency never does. */
@Composable
private fun HomePlanButton(
    card: HomeCard.RunningPlan,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    val tint = ProExpenseTheme.colors.onPrimaryWarm
    val isGroup = card.plan.type == PlanType.GROUP
    val code = card.addCurrency.code.takeIf { card.addCurrency != card.plan.currency }
    ProButton(
        text =
            if (isGroup) {
                stringResource(R.string.home_card_add_shared)
            } else {
                stringResource(R.string.home_card_add_to, card.plan.name)
            },
        onClick = onAdd,
        fillMaxWidth = true,
        modifier = modifier.testTag("home_plan_add"),
        leading = { ProIcon(ProIconGlyph.Plus, contentDescription = null, tint = tint, size = dimens.iconInline) },
        trailing =
            code?.let {
                {
                    Text(
                        text = stringResource(R.string.home_card_add_in, it),
                        style = ProExpenseTheme.typography.button,
                        color = tint,
                        maxLines = 1,
                        // The button spaces its parts for an icon; here a word space is enough.
                        modifier = Modifier.offset(x = -ProExpenseTheme.dimensions.space4),
                    )
                }
            },
    )
}

@Composable
private fun planEyebrow(card: HomeCard.RunningPlan): String {
    val figures = card.figures
    val day = figures.dayNumber
    val count = figures.dayCount
    val ends = figures.endDate?.format("MMM d")
    return when (card.plan.type) {
        PlanType.TRIP ->
            if (day != null && count != null) {
                stringResource(R.string.home_card_trip_day, card.plan.name, day, count)
            } else {
                card.plan.name
            }
        PlanType.EVENT ->
            ends?.let { stringResource(R.string.home_card_event_ends, it) } ?: stringResource(R.string.home_card_event)
        PlanType.GROUP ->
            ends?.let { stringResource(R.string.home_card_group_ends, it) } ?: stringResource(R.string.home_card_group)
    }
}

/** R5, R6: a trip leads with today, an event or group cost with what is left. */
@Composable
private fun HomePlanFigures(card: HomeCard.RunningPlan) {
    val colors = ProExpenseTheme.colors
    val figures = card.figures
    val symbol = currencySymbol(card.plan.currency.code)
    val spent = homeMoney(figures.spentCents, symbol)
    val left = figures.leftCents
    val limit = homeMoney(figures.limitCents ?: 0, symbol)
    if (card.plan.type == PlanType.TRIP) {
        HomeCardFigure(homeMoney(figures.todayCents, symbol), sentence = R.string.home_card_today_amount)
        HomeCardLine(tripLine(card, symbol, spent, limit))
        return
    }
    val isGroup = card.plan.type == PlanType.GROUP
    if (left == null) {
        HomeCardFigure(spent, sentence = R.string.home_card_spent_amount)
        HomeCardLine(stringResource(if (isGroup) R.string.home_card_group_so_far else R.string.home_card_event_so_far))
        return
    }
    if (left < 0) {
        HomeCardFigure(homeMoney(-left, symbol), colors.danger, R.string.home_card_over_amount)
    } else {
        HomeCardFigure(homeMoney(left, symbol), sentence = R.string.home_card_left_amount)
    }
    val spentOf = if (isGroup) R.string.home_card_spent_of_group else R.string.home_card_spent_of
    HomeCardLine(stringResource(spentOf, spent, limit))
}

@Composable
private fun tripLine(
    card: HomeCard.RunningPlan,
    symbol: String,
    spent: String,
    limit: String,
): String {
    val left = card.figures.leftCents
    val average = card.figures.averagePerDayCents
    val canSpend = card.figures.canSpendPerDayCents
    if (left == null) {
        return if (average == null) {
            stringResource(R.string.home_card_so_far, spent)
        } else {
            stringResource(R.string.home_card_so_far_average, spent, homeMoney(average, symbol))
        }
    }
    val leftLine =
        if (left < 0) {
            stringResource(R.string.home_card_over_of, homeMoney(-left, symbol), limit)
        } else {
            stringResource(R.string.home_card_left_of, homeMoney(left, symbol), limit)
        }
    val canSpendLine = canSpend?.let { stringResource(R.string.home_card_can_spend, homeMoney(it, symbol)) }
    return canSpendLine?.let { stringResource(R.string.home_detail_joiner, leftLine, it) } ?: leftLine
}

@Preview(name = "Main card, every plan state", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun HomePlanCardPreview() {
    ProExpenseTheme {
        Column(
            modifier = Modifier.padding(ProExpenseTheme.dimensions.screenPadding),
            verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space14),
        ) {
            previewPlanCards.forEach {
                HomeMainCard(it.card, it.labels, it.selectedLabel, object : HomeCardActions {})
            }
        }
    }
}
