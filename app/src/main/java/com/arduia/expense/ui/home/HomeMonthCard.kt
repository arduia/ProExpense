package com.arduia.expense.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.arduia.expense.R
import com.arduia.expense.domain.SafeToSpend
import com.arduia.expense.ui.design.ProBar
import com.arduia.expense.ui.design.ProInlineTextAction
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HomeNoBudgetBody(
    card: HomeCard.NoBudget,
    actions: HomeCardActions,
    headEnd: Dp,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val month = card.period?.let { periodName(it, card.today) } ?: monthName(card.today)
    val isByDates = card.period != null
    HomeCardEyebrow(stringResource(R.string.home_today_section), Modifier.padding(end = headEnd))
    HomeCardFigure(homeMoney(card.todayCents, card.symbol))
    if (!card.hasEntries) {
        val nothing = if (isByDates) R.string.home_card_dates_nothing else R.string.home_card_month_nothing
        HomeCardLine(stringResource(nothing, month))
        return
    }
    card.usualDayCents?.let {
        HomeCardLine(stringResource(R.string.home_card_usual_day, homeMoney(it, card.symbol)))
    }
    HorizontalDivider(modifier = Modifier.padding(top = dimens.space12), color = colors.lineSoft)
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(top = dimens.space12),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(dimens.space12),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text =
                stringResource(
                    if (isByDates) R.string.home_card_dates_spent else R.string.home_card_month_spent,
                    homeMoney(card.monthCents, card.symbol),
                    month,
                ),
            style = typography.caption,
            color = colors.onSurfaceMuted,
        )
        ProInlineTextAction(
            text = stringResource(R.string.home_card_set_budget),
            onClick = actions::onOpenBudget,
        )
    }
}

/** R8, R10–R14: safe to spend, the bar, and where the budget goes. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HomeBudgetBody(
    card: HomeCard.Budget,
    headEnd: Dp,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val safe = card.safe
    val over = safe is SafeToSpend.Over
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(end = headEnd),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        HomeCardEyebrow(
            stringResource(if (over) R.string.home_over_budget_eyebrow else R.string.home_safe_to_spend_eyebrow),
        )
        card.period?.let {
            Text(periodName(it, card.today), style = ProExpenseTheme.typography.caption, color = colors.onSurfaceMuted)
        }
    }
    when (safe) {
        is SafeToSpend.Over ->
            HomeCardFigure(homeMoney(safe.overCents, card.symbol), colors.danger, R.string.home_card_over_amount)
        is SafeToSpend.BillsShort ->
            HomeCardFigure(homeMoney(0, card.symbol), sentence = R.string.home_card_per_day)
        is SafeToSpend.LastDay ->
            HomeCardFigure(homeMoney(safe.leftCents, card.symbol), colors.success, R.string.home_card_today_amount)
        is SafeToSpend.PerDay ->
            HomeCardFigure(homeMoney(safe.perDayCents, card.symbol), colors.success, R.string.home_card_per_day)
    }
    HomeBudgetLine(card)
    if (card.bills.otherCurrencyBills > 0) {
        val count = card.bills.otherCurrencyBills
        HomeCardLine(pluralStringResource(R.plurals.home_card_other_currency, count, count), colors.warning)
    }
    val budget = card.budgetCents.toFloat()
    ProBar(
        fraction = if (over) 1f else card.spentCents / budget,
        second = if (over) 0f else card.bills.totalCents / budget,
        fill = if (over) colors.danger else colors.primary,
        modifier = Modifier.padding(top = dimens.space12),
    )
    if (!over) HomeBudgetFigures(card, Modifier.padding(top = dimens.space10))
}

@Composable
private fun HomeBudgetLine(card: HomeCard.Budget) {
    val colors = ProExpenseTheme.colors
    val days = card.daysAfterToday
    val safe = card.safe
    val lastDay =
        if (card.period == null) {
            stringResource(R.string.home_card_last_day, monthName(card.today))
        } else {
            stringResource(R.string.home_card_last_day_dates)
        }
    val daysToGo = pluralStringResource(R.plurals.home_days_to_go, days, days)
    val lead =
        when {
            safe is SafeToSpend.BillsShort -> {
                val short = homeMoney(safe.shortCents, card.symbol)
                HomeCardLine(stringResource(R.string.home_card_bills_short, short), colors.warning)
                return
            }
            safe is SafeToSpend.Over ->
                stringResource(
                    R.string.home_detail_joiner,
                    stringResource(
                        R.string.home_spent_of_budget,
                        homeMoney(card.spentCents, card.symbol),
                        homeMoney(card.budgetCents, card.symbol),
                    ),
                    if (days == 0) lastDay else daysToGo,
                )
            days == 0 -> lastDay
            card.bills.totalCents > 0 -> pluralStringResource(R.plurals.home_card_days_bills, days, days)
            else -> daysToGo
        }
    val warning = card.warningPercent?.let { stringResource(R.string.home_card_budget_used, it) }
    val bold = ProExpenseTheme.typography.bodySemiBold.fontWeight
    HomeCardLine(
        buildAnnotatedString {
            append(lead)
            if (warning != null) {
                append(" · ")
                withStyle(SpanStyle(color = colors.warning, fontWeight = bold)) { append(warning) }
            }
        },
    )
}

private class BudgetFigure(
    val label: String,
    val amount: String,
    val color: Color,
)

/** Three figures side by side, or one per line when a figure does not fit its share (C31). */
@Composable
private fun HomeBudgetFigures(
    card: HomeCard.Budget,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val left =
        when (val safe = card.safe) {
            is SafeToSpend.PerDay -> safe.leftCents
            is SafeToSpend.LastDay -> safe.leftCents
            is SafeToSpend.BillsShort, is SafeToSpend.Over -> 0L
        }
    val figures =
        listOfNotNull(
            BudgetFigure(
                stringResource(R.string.home_card_spent),
                homeMoney(card.spentCents, card.symbol),
                colors.onSurface,
            ),
            BudgetFigure(
                stringResource(R.string.home_card_bills),
                homeMoney(card.bills.totalCents, card.symbol),
                colors.warning,
            ).takeIf { card.bills.totalCents > 0 },
            BudgetFigure(
                stringResource(R.string.home_card_left),
                homeMoney(left, card.symbol),
                if (left > 0) colors.success else colors.onSurface,
            ),
        )
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val gap = dimens.space8
        val share = with(density) { ((maxWidth - gap * (figures.size - 1)) / figures.size).toPx() }
        val fits =
            remember(figures.map { it.label to it.amount }, share, typography) {
                figures.all {
                    measurer.measure(it.label, typography.caption, maxLines = 1).size.width <= share &&
                        measurer.measure(it.amount, typography.listAmount, maxLines = 1).size.width <= share
                }
            }
        if (fits) BudgetFigureColumns(figures) else BudgetFigureRows(figures)
    }
}

@Composable
private fun BudgetFigureColumns(figures: List<BudgetFigure>) {
    val colors = ProExpenseTheme.colors
    val typography = ProExpenseTheme.typography
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        figures.forEach { figure ->
            Column(modifier = Modifier.semantics(mergeDescendants = true) {}) {
                Text(text = figure.label, style = typography.caption, color = colors.onSurfaceMuted)
                Text(text = figure.amount, style = typography.listAmount, color = figure.color)
            }
        }
    }
}

@Composable
private fun BudgetFigureRows(figures: List<BudgetFigure>) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(dimens.space4)) {
        figures.forEach { figure ->
            Row(
                modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.spacedBy(dimens.space8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(figure.label, Modifier.weight(1f), style = typography.caption, color = colors.onSurfaceMuted)
                Text(text = figure.amount, style = typography.listAmount, color = figure.color)
            }
        }
    }
}

@Preview(name = "Main card, every month state", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun HomeMonthCardPreview() {
    ProExpenseTheme {
        Column(
            modifier = Modifier.padding(ProExpenseTheme.dimensions.screenPadding),
            verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space14),
        ) {
            previewMonthCards.forEach {
                HomeMainCard(it.card, it.labels, it.selectedLabel, object : HomeCardActions {})
            }
        }
    }
}
