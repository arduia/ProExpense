package com.arduia.expense.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.R
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.ProTransactionRowModel
import com.arduia.expense.ui.design.TransactionRow
import com.arduia.expense.ui.design.proCardShadow
import com.arduia.expense.ui.preview.HomePaceState
import com.arduia.expense.ui.preview.HomeTransactionItem
import com.arduia.expense.ui.preview.HomeWeekDay
import com.arduia.expense.ui.preview.previewHomeOverBudgetPace
import com.arduia.expense.ui.preview.previewHomePace
import com.arduia.expense.ui.preview.previewHomeWeek
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

// Ring geometry follows the canvas: 88dp ring, 10dp stroke.
private val RingSize = 88.dp
private val RingStroke = 10.dp
private const val RING_START_DEGREES = -90f
private const val FULL_CIRCLE_DEGREES = 360f

/** REQ-HOME-2 R1–R3: percent ring, safe-to-spend per day, amount left and days to go. */
@Composable
internal fun HomeBudgetRingCard(
    pace: HomePaceState,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.heroCard
    val eyebrowRes = if (pace.isOverBudget) R.string.home_over_budget_eyebrow else R.string.home_safe_to_spend_eyebrow

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .proCardShadow(shape)
                .background(colors.surface, shape)
                .border(BorderStroke(1.dp, colors.line), shape)
                .padding(horizontal = dimens.space18, vertical = dimens.space16),
        horizontalArrangement = Arrangement.spacedBy(dimens.space14),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BudgetRing(pace = pace)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(eyebrowRes).uppercase(),
                style = typography.eyebrow,
                color = colors.onSurfaceMuted,
            )
            Text(
                text =
                    buildAnnotatedString {
                        val headline = if (pace.isOverBudget) pace.overLabel else pace.safePerDayLabel.orEmpty()
                        append(headline)
                        withStyle(
                            SpanStyle(
                                fontSize = typography.body.fontSize,
                                fontWeight = FontWeight.Medium,
                                color = colors.onSurfaceMuted,
                            ),
                        ) {
                            append(
                                stringResource(
                                    if (pace.isOverBudget) R.string.home_over_suffix else R.string.home_per_day_suffix,
                                ),
                            )
                        }
                    },
                style = typography.detailsAmount,
                color = if (pace.isOverBudget) colors.danger else colors.success,
                modifier = Modifier.padding(top = dimens.space2),
            )
            Text(
                text = budgetDetail(pace),
                style = typography.caption,
                color = colors.onSurfaceMuted,
                modifier = Modifier.padding(top = dimens.space2),
            )
        }
    }
}

@Composable
private fun BudgetRing(pace: HomePaceState) {
    val colors = ProExpenseTheme.colors
    val typography = ProExpenseTheme.typography
    val ringColor = if (pace.isOverBudget) colors.danger else colors.primary
    val trackColor = if (pace.isOverBudget) colors.dangerTint else colors.primaryTint
    val ringDescription = pluralStringResource(R.plurals.home_ring_percent_used, pace.percentUsed, pace.percentUsed)
    Box(
        modifier =
            Modifier
                .size(RingSize)
                .semantics { contentDescription = ringDescription },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(RingSize)) {
            val stroke = RingStroke.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = FULL_CIRCLE_DEGREES,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke),
            )
            drawArc(
                color = ringColor,
                startAngle = RING_START_DEGREES,
                sweepAngle = FULL_CIRCLE_DEGREES * pace.ringFraction,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Butt),
            )
        }
        Text(
            text = stringResource(R.string.home_ring_percent, pace.percentUsed),
            style = typography.sectionHead,
            color = if (pace.isOverBudget) colors.danger else colors.onSurface,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

@Composable
private fun budgetDetail(pace: HomePaceState): String {
    val amounts =
        if (pace.isOverBudget) {
            stringResource(R.string.home_spent_of_budget, pace.spentLabel, pace.budgetLabel)
        } else {
            stringResource(R.string.home_left_of_budget, pace.leftLabel, pace.budgetLabel)
        }
    val days =
        if (pace.daysToGo == 0) {
            stringResource(R.string.home_last_day_of_month)
        } else {
            pluralStringResource(R.plurals.home_days_to_go, pace.daysToGo, pace.daysToGo)
        }
    return stringResource(R.string.home_detail_joiner, amounts, days)
}

/** REQ-HOME-2 R4: month total only, with an invitation to set a budget (no ring, no pace). */
@Composable
internal fun HomeNoBudgetCard(
    monthLabel: String,
    monthSpend: String,
    onSetBudget: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    Column(modifier = modifier.fillMaxWidth()) {
        Text(text = monthLabel.uppercase(), style = typography.eyebrow, color = colors.onSurfaceMuted)
        Text(
            text = monthSpend,
            style = typography.summaryAmount,
            color = colors.onSurface,
            modifier = Modifier.padding(top = dimens.space6),
        )
        Text(
            text = stringResource(R.string.home_spent_this_month_caption),
            style = typography.body,
            color = colors.onSurfaceMuted,
            modifier = Modifier.padding(top = dimens.space2),
        )
        // First run has its own "Log your first expense" action; a second primary button competes with it.
        if (onSetBudget == null) return@Column
        ProCard(modifier = Modifier.fillMaxWidth().padding(top = dimens.space20)) {
            Column {
                Text(
                    text = stringResource(R.string.home_set_budget_title),
                    style = typography.sectionHead,
                    color = colors.onSurface,
                )
                Text(
                    text = stringResource(R.string.home_set_budget_body),
                    style = typography.body,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = dimens.space6),
                )
                ProButton(
                    text = stringResource(R.string.home_set_budget_action),
                    onClick = onSetBudget,
                    fillMaxWidth = true,
                    modifier = Modifier.padding(top = dimens.space14),
                )
            }
        }
    }
}

/** REQ-HOME-2 R8–R9: the selected day's entries, or "Nothing logged" with an add action. */
@Composable
internal fun HomeDayEntries(
    day: HomeWeekDay,
    biggestFirst: Boolean,
    onRowClick: (ProTransactionRowModel) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val items = if (biggestFirst) day.biggestFirst else day.entries

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = dimens.space8),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = (if (biggestFirst) stringResource(R.string.home_biggest_first) else day.caption).uppercase(),
                style = typography.eyebrow,
                color = colors.onSurfaceMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Text(
                text = pluralStringResource(R.plurals.home_entries, items.size, items.size),
                style = typography.caption,
                color = colors.onSurfaceMuted,
                modifier = Modifier.padding(start = dimens.space12),
            )
        }
        if (items.isEmpty()) {
            HomeDayEmptyCard(onAddClick = onAddClick)
        } else {
            ProCard(modifier = Modifier.fillMaxWidth(), padding = 0.dp) {
                // TransactionRow pads itself by rowPaddingH; together they match the 14dp card inset.
                Column(modifier = Modifier.padding(horizontal = dimens.space6)) {
                    items.forEachIndexed { index, item ->
                        val model = item.toRowModel()
                        TransactionRow(
                            categoryId = model.categoryId,
                            note = model.note,
                            meta = model.meta,
                            amount = model.amount,
                            isIncome = model.isIncome,
                            tag = model.tag,
                            showDivider = index < items.lastIndex,
                            rowKind = model.rowKind,
                            emphasizeOwedAsIncome = model.emphasizeOwedAsIncome,
                            onClick = { onRowClick(model) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeDayEmptyCard(onAddClick: () -> Unit) {
    val colors = ProExpenseTheme.colors
    val typography = ProExpenseTheme.typography
    ProCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.home_nothing_logged),
                style = typography.body,
                color = colors.onSurfaceMuted,
                modifier = Modifier.weight(1f),
            )
            ProTextAction(
                text = stringResource(R.string.home_add_entry),
                onClick = onAddClick,
                color = colors.primaryText,
            )
        }
    }
}

internal fun HomeTransactionItem.toRowModel() =
    ProTransactionRowModel(
        id = id,
        categoryId = categoryId,
        note = note,
        meta = meta,
        amount = amount,
        isIncome = isIncome,
        tag = tag,
        rowKind = rowKind,
        linkedId = linkedId,
        emphasizeOwedAsIncome = true,
    )

@Preview(showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun HomeBudgetRingCardPreview() {
    ProExpenseTheme {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            HomeBudgetRingCard(pace = previewHomePace)
            HomeBudgetRingCard(pace = previewHomeOverBudgetPace)
        }
    }
}

@Preview(showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun HomeNoBudgetCardPreview() {
    ProExpenseTheme {
        HomeNoBudgetCard(
            monthLabel = "May",
            monthSpend = "$482.50",
            onSetBudget = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun HomeDayEntriesPreview() {
    ProExpenseTheme {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            HomeDayEntries(
                day = previewHomeWeek.days[previewHomeWeek.todayIndex],
                biggestFirst = true,
                onRowClick = {},
                onAddClick = {},
            )
            HomeDayEntries(
                day =
                    previewHomeWeek.days[previewHomeWeek.todayIndex]
                        .copy(entries = emptyList(), biggestFirst = emptyList()),
                biggestFirst = false,
                onRowClick = {},
                onAddClick = {},
            )
        }
    }
}
