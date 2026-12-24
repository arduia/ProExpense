package com.arduia.expense.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.arduia.expense.R
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.preview.HomeWeekCategory
import com.arduia.expense.ui.preview.HomeWeekDay
import com.arduia.expense.ui.preview.HomeWeekState
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlin.math.abs

/** The big figure, what it is and the line under it. */
private class Headline(
    val amount: String,
    val suffix: String,
    val line: String,
)

/** R1, R2, R8, R12, R14: the big figure and the line under it, for the week, a day or a category. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HomeWeekHeadline(
    week: HomeWeekState,
    activeIndex: Int?,
    category: HomeWeekCategory?,
    isHeld: Boolean,
    onClear: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val dayIndex = activeIndex?.takeIf { it in week.days.indices }
    val name = category?.let { it.name ?: stringResource(R.string.home_week_other) }
    val shown =
        when {
            dayIndex != null && category != null -> categoryDayHeadline(week, dayIndex, category, name.orEmpty())
            dayIndex != null -> dayHeadline(week, week.days[dayIndex])
            category != null -> categoryHeadline(week, category, name.orEmpty())
            else -> weekHeadline(week)
        }
    val line =
        if (dayIndex != null && isHeld) stringResource(R.string.home_week_hold_to_add, shown.line) else shown.line

    // The chip sits beside both lines, so choosing a category does not move the bars.
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = dimens.space2)) {
        Column(modifier = Modifier.weight(1f)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(dimens.space8),
            ) {
                Text(
                    text = shown.amount,
                    style = typography.cardAmount,
                    color = colors.onSurface,
                    modifier = Modifier.alignByBaseline(),
                )
                Text(
                    text = shown.suffix,
                    style = typography.bodyMedium,
                    color = colors.onSurfaceMuted,
                    modifier = Modifier.alignByBaseline(),
                )
            }
            Text(text = line, style = typography.caption, color = colors.onSurfaceMuted)
        }
        if (name != null) {
            ClearCategory(name, onClear)
        }
    }
}

private fun HomeWeekState.money(cents: Long) = AmountInput.formatMoney(cents, symbol)

@Composable
private fun weekHeadline(week: HomeWeekState): Headline {
    val spent = stringResource(R.string.home_week_spent, week.weekTotalLabel)
    val comparison = comparisonText(week)
    return Headline(
        amount = week.money(week.averageCents),
        suffix = stringResource(R.string.home_week_a_day),
        line = listOfNotNull(spent, comparison).joinToString(" · "),
    )
}

@Composable
private fun dayHeadline(
    week: HomeWeekState,
    day: HomeWeekDay,
): Headline {
    val difference = day.totalCents - week.averageCents
    val line =
        when {
            day.totalCents == 0L -> stringResource(R.string.home_week_nothing)
            difference > 0L -> stringResource(R.string.home_week_above, week.money(difference))
            difference < 0L -> stringResource(R.string.home_week_below, week.money(-difference))
            else -> stringResource(R.string.home_week_at_average)
        }
    return Headline(day.totalLabel, day.caption, line)
}

@Composable
private fun categoryHeadline(
    week: HomeWeekState,
    category: HomeWeekCategory,
    name: String,
) = Headline(
    amount = week.money(category.totalCents),
    suffix = stringResource(R.string.home_week_on, name),
    line = stringResource(R.string.home_week_share, category.percent, week.money(category.averageCents)),
)

@Composable
private fun categoryDayHeadline(
    week: HomeWeekState,
    index: Int,
    category: HomeWeekCategory,
    name: String,
) = Headline(
    amount = week.money(category.centsPerDay[index]),
    suffix = "$name · ${week.days[index].weekday}",
    line = stringResource(R.string.home_week_day_of, week.days[index].totalLabel),
)

@Composable
private fun comparisonText(week: HomeWeekState): String? =
    week.changeCents?.let { change ->
        if (week.weekOffset < 0) wholeWeekComparison(week, change) else sameDaysComparison(week, change)
    }

@Composable
private fun wholeWeekComparison(
    week: HomeWeekState,
    change: Long,
): String =
    when {
        change > 0L -> stringResource(R.string.home_week_more, week.money(change))
        change < 0L -> stringResource(R.string.home_week_less, week.money(abs(change)))
        else -> stringResource(R.string.home_week_same)
    }

/** The week in progress is compared with the same days of the week before. */
@Composable
private fun sameDaysComparison(
    week: HomeWeekState,
    change: Long,
): String {
    val weekday =
        week.days
            .getOrNull(week.todayIndex)
            ?.weekday
            .orEmpty()
    return when {
        change > 0L -> stringResource(R.string.home_week_more_by, week.money(change), weekday)
        change < 0L -> stringResource(R.string.home_week_less_by, week.money(abs(change)), weekday)
        else -> stringResource(R.string.home_week_same_by, weekday)
    }
}

/** R13: the chosen category with a cross that shows everything again. */
@Composable
private fun ClearCategory(
    name: String,
    onClear: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val label = stringResource(R.string.home_week_clear)
    Text(
        text = "$name  ✕",
        style = ProExpenseTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
        color = colors.primaryText,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier =
            Modifier
                .heightIn(min = dimens.touchTargetMin)
                .clip(ProExpenseTheme.shapes.chip)
                .proClickable(onClick = onClear, shape = ProExpenseTheme.shapes.chip)
                .clearAndSetSemantics {
                    contentDescription = label
                    role = Role.Button
                    onClick {
                        onClear()
                        true
                    }
                }.wrapContentSize()
                .background(colors.primaryTint, ProExpenseTheme.shapes.chip)
                .padding(horizontal = dimens.space10, vertical = dimens.space4),
    )
}
