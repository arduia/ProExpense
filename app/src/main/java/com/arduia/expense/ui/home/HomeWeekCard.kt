package com.arduia.expense.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.R
import com.arduia.expense.domain.RecordKind
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProCategoryCell
import com.arduia.expense.ui.design.ProCategoryStrip
import com.arduia.expense.ui.design.ProDayCaptionRow
import com.arduia.expense.ui.design.ProWeekBar
import com.arduia.expense.ui.design.ProWeekChart
import com.arduia.expense.ui.design.proSelectionTick
import com.arduia.expense.ui.design.weekBarLabels
import com.arduia.expense.ui.design.weekCellAmount
import com.arduia.expense.ui.preview.HOME_WEEK_OTHER
import com.arduia.expense.ui.preview.HomeWeekCategory
import com.arduia.expense.ui.preview.HomeWeekState
import com.arduia.expense.ui.preview.previewHomeWeek
import com.arduia.expense.ui.preview.previewHomeWeekOldestEmpty
import com.arduia.expense.ui.preview.previewHomeWeekPast
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

private const val DAYS_IN_WEEK = 7

/** The week card's actions beyond picking a day. Indexes are cells of the shown week. */
@Immutable
data class HomeWeekActions(
    val onStepDay: (direction: Int) -> Unit = {},
    /** 0 = this week, -1 = last week, … */
    val onShowWeek: (offset: Int) -> Unit = {},
    val onAddForDay: (index: Int) -> Unit = {},
    val onOpenDay: (index: Int) -> Unit = {},
    val onOpenEntry: (recordId: String) -> Unit = {},
)

/** Home's hoisted week state (REQ-HOME-2 R17, REQ-HOME-5): selection, chosen category and the week menu. */
@Immutable
data class HomeWeekControl(
    val selectedIndex: Int,
    val onSelectDay: (Int) -> Unit,
    val actions: HomeWeekActions,
    val selectedCategory: String? = null,
    val onSelectCategory: (String?) -> Unit = {},
    val isMenuOpen: Boolean = false,
    val onMenuOpenChange: (Boolean) -> Unit = {},
)

/**
 * REQ-HOME-5: the week at a glance — the average per day, the change from the week before, a bar per day and
 * the split by category. Days and categories filter each other; the week's name opens the list of weeks.
 */
@Composable
internal fun HomeWeekCard(
    week: HomeWeekState,
    selectedIndex: Int,
    onSelectDay: (Int) -> Unit,
    modifier: Modifier = Modifier,
    actions: HomeWeekActions = HomeWeekActions(),
    selectedCategory: String? = null,
    onSelectCategory: (String?) -> Unit = {},
    isMenuOpen: Boolean = false,
    onMenuOpenChange: (Boolean) -> Unit = {},
    previewActiveIndex: Int? = null,
    previewHeld: Boolean = false,
) {
    val dimens = ProExpenseTheme.dimensions
    val haptics = LocalHapticFeedback.current
    if (week.days.getOrNull(selectedIndex) == null) return
    // Keyed by week: a finger or a hint never carries over to another week's bars.
    var activeIndex by remember(week.weekOffset) { mutableStateOf(previewActiveIndex) }
    var isHeld by remember(week.weekOffset) { mutableStateOf(previewHeld) }
    // A category the shown week does not have counts as not chosen, so no stale filter can show.
    val category = week.categories.firstOrNull { it.id == selectedCategory }
    // REQ-HOME-5 R17: a week without the chosen category forgets it, so it cannot come back on its own.
    val isStale = selectedCategory != null && category == null
    LaunchedEffect(isStale) { if (isStale) onSelectCategory(null) }
    val toggle: (Int) -> Unit = { index ->
        val id = week.categories.getOrNull(index)?.id
        haptics.proSelectionTick()
        onSelectCategory(id.takeIf { it != category?.id })
    }

    ProCard(modifier = modifier.fillMaxWidth(), padding = dimens.space12) {
        Column {
            HomeWeekName(week, actions, isMenuOpen, onMenuOpenChange)
            HomeWeekHeadline(
                week = week,
                activeIndex = activeIndex,
                category = category,
                isHeld = isHeld,
                onClear = { onSelectCategory(null) },
            )
            HomeWeekBars(
                week = week,
                selection = WeekSelection(selectedIndex, activeIndex, category),
                onActive = { index, held ->
                    activeIndex = index
                    isHeld = held
                },
                onSelectDay = onSelectDay,
                actions = actions,
            )
            HomeWeekCategories(week, activeIndex, category, toggle)
            HorizontalDivider(
                color = ProExpenseTheme.colors.lineSoft,
                modifier = Modifier.padding(top = dimens.space8),
            )
            if (category == null) {
                HomeDaySummary(week, activeIndex ?: selectedIndex) { actions.onOpenDay(activeIndex ?: selectedIndex) }
            } else {
                HomeBiggestEntry(category) { actions.onOpenEntry(category.biggest.recordId) }
            }
        }
    }
}

/** What the bars show: the selected day, the day under the finger and the chosen category. */
private class WeekSelection(
    val selectedIndex: Int,
    val activeIndex: Int?,
    val category: HomeWeekCategory?,
)

@Composable
private fun HomeWeekBars(
    week: HomeWeekState,
    selection: WeekSelection,
    onActive: (Int?, Boolean) -> Unit,
    onSelectDay: (Int) -> Unit,
    actions: HomeWeekActions,
) {
    val dimens = ProExpenseTheme.dimensions
    val bars = weekBars(week, selection.category)
    val previous = stringResource(R.string.home_week_previous_day)
    val next = stringResource(R.string.home_week_next_day)
    val addLabels = week.days.map { stringResource(R.string.home_week_add_on_day, it.caption) }
    val stepActions =
        listOfNotNull(
            CustomAccessibilityAction(previous) { actions.onStepDay(-1).let { true } }
                .takeIf { week.canStep(selection.selectedIndex, -1) },
            CustomAccessibilityAction(next) { actions.onStepDay(1).let { true } }
                .takeIf { week.canStep(selection.selectedIndex, 1) },
        )
    ProWeekChart(
        bars = bars,
        selectedIndex = selection.selectedIndex,
        activeIndex = selection.activeIndex,
        onActive = onActive,
        onSelect = onSelectDay,
        growthKey = week.weekOffset,
        onHold = actions.onAddForDay,
        stepActions = stepActions,
        holdActionLabel = { addLabels[it] },
        maxBleed = dimens.space12,
        modifier = Modifier.padding(top = dimens.space8),
    )
}

@Composable
private fun weekBars(
    week: HomeWeekState,
    category: HomeWeekCategory?,
): List<ProWeekBar> {
    val maxCents = week.days.maxOfOrNull { it.totalCents }?.takeIf { it > 0L }
    return week.days.mapIndexed { index, day ->
        val cents = category?.centsPerDay?.get(index) ?: day.totalCents
        val entries =
            if (day.entryCount == 0) {
                stringResource(R.string.home_week_no_entries)
            } else {
                pluralStringResource(R.plurals.home_entries, day.entryCount, day.entryCount)
            }
        ProWeekBar(
            letter = day.letter,
            amountLabels = if (category == null) day.valueLabels else weekBarLabels(cents, week.symbol),
            // A category's bars keep the whole week's scale.
            fraction =
                when {
                    category == null -> day.barFraction
                    maxCents == null -> 0f
                    else -> cents.toFloat() / maxCents
                },
            isFuture = day.isFuture,
            description =
                if (day.isFuture) {
                    day.caption
                } else {
                    stringResource(
                        R.string.home_week_bar_entries,
                        day.caption,
                        AmountInput.formatMoney(cents, week.symbol),
                        entries,
                    )
                },
        )
    }
}

/** R5, R6, R8, R12: the strip for the week, or for the day under the finger. */
@Composable
private fun HomeWeekCategories(
    week: HomeWeekState,
    activeIndex: Int?,
    category: HomeWeekCategory?,
    onToggle: (Int) -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val other = stringResource(R.string.home_week_other)
    val amounts =
        week.categories.map { cell -> activeIndex?.let { cell.centsPerDay[it] } ?: cell.totalCents }
    val total = amounts.sum()
    val cells =
        week.categories.mapIndexed { index, cell ->
            val name = cell.name ?: other
            ProCategoryCell(
                name = name,
                amount = weekCellAmount(amounts[index], week.symbol),
                share = if (total == 0L) 0f else amounts[index].toFloat() / total,
                color =
                    if (cell.id == HOME_WEEK_OTHER) {
                        colors.chartSegments.last()
                    } else {
                        colors.chartSegments[index]
                    },
                dimmed = activeIndex != null && amounts[index] == 0L,
                selected = cell.id == category?.id,
                description =
                    stringResource(
                        R.string.home_week_category_description,
                        name,
                        AmountInput.formatMoney(amounts[index], week.symbol),
                        cell.percent,
                    ),
            )
        }
    Column(modifier = Modifier.fillMaxWidth().padding(top = dimens.space10)) {
        ProCategoryStrip(cells = cells, onToggle = onToggle)
        if (week.categories.isEmpty()) {
            Text(
                text = stringResource(R.string.home_week_empty),
                style = ProExpenseTheme.typography.caption,
                color = colors.onSurfaceMuted,
                modifier = Modifier.padding(top = dimens.space8),
            )
        }
    }
}

/** Whether a step of [direction] from [index] lands on a selectable day. */
private fun HomeWeekState.canStep(
    index: Int,
    direction: Int,
): Boolean {
    val target = index + direction
    return when {
        target < 0 -> canGoPrevious
        target >= DAYS_IN_WEEK -> weekOffset < 0
        else -> !days[target].isFuture
    }
}

/** R15: the selected day's date, a button into Journal, with its total and entries. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeDaySummary(
    week: HomeWeekState,
    index: Int,
    onOpenDay: () -> Unit,
) {
    val day = week.days[index]
    val count = day.entryCount
    FooterRow(
        link = day.caption,
        openLabel = stringResource(R.string.home_week_open_in_journal, day.caption),
        detail =
            if (count == 0) {
                stringResource(R.string.home_week_no_entries)
            } else {
                stringResource(
                    R.string.home_day_total_entries,
                    day.totalLabel,
                    pluralStringResource(R.plurals.home_entries, count, count),
                )
            },
        onOpen = onOpenDay,
    )
}

/** R15: the chosen category's biggest expense; a loan or split never shows a person's name. */
@Composable
private fun HomeBiggestEntry(
    category: HomeWeekCategory,
    onOpen: () -> Unit,
) {
    val biggest = category.biggest
    val title =
        when (biggest.kind) {
            RecordKind.SPLIT -> stringResource(R.string.home_week_split)
            RecordKind.DEBT_LENT, RecordKind.DEBT_OWED -> stringResource(R.string.home_week_loan)
            RecordKind.EXPENSE, RecordKind.INCOME -> biggest.title
        }
    val link = stringResource(R.string.home_week_biggest, title)
    FooterRow(
        link = link,
        openLabel = link,
        detail = "${biggest.amountLabel} · ${biggest.weekday}",
        onOpen = onOpen,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FooterRow(
    link: String,
    openLabel: String,
    detail: String,
    onOpen: () -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    // FlowRow: at large text the detail moves under the link instead of colliding with it.
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = dimens.space2),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        ProDayCaptionRow(
            caption = link,
            openLabel = openLabel,
            onClick = onOpen,
            modifier = Modifier.padding(end = dimens.space8),
        )
        Text(
            text = detail,
            style = ProExpenseTheme.typography.caption,
            color = ProExpenseTheme.colors.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterVertically),
        )
    }
}

const val WEEK_NAME_TAG = "weekName"
const val WEEK_MENU_TAG = "weekMenu"

@Composable
private fun HomeWeekCardPreviewHost(
    week: HomeWeekState,
    selectedIndex: Int,
    category: String? = null,
    activeIndex: Int? = null,
) {
    ProExpenseTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            HomeWeekCard(
                week = week,
                selectedIndex = selectedIndex,
                onSelectDay = {},
                selectedCategory = category,
                previewActiveIndex = activeIndex,
            )
        }
    }
}

@Preview(name = "Week card — this week", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun HomeWeekCardPreview() {
    HomeWeekCardPreviewHost(previewHomeWeek, previewHomeWeek.todayIndex)
}

@Preview(name = "Week card — a day under the finger", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun HomeWeekCardDayPreview() {
    HomeWeekCardPreviewHost(previewHomeWeekPast, selectedIndex = 4, activeIndex = 5)
}

@Preview(name = "Week card — category", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun HomeWeekCardCategoryPreview() {
    HomeWeekCardPreviewHost(previewHomeWeekPast, selectedIndex = 4, category = "entertainment")
}

@Preview(name = "Week card — empty week", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun HomeWeekCardOldestEmptyPreview() {
    HomeWeekCardPreviewHost(previewHomeWeekOldestEmpty, selectedIndex = DAYS_IN_WEEK - 1)
}

@Preview(
    name = "Week card — past week, 200% font",
    showBackground = true,
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    fontScale = 2f,
)
@Composable
private fun HomeWeekCardLargeFontPreview() {
    HomeWeekCardPreviewHost(previewHomeWeekPast, selectedIndex = 4)
}

@Preview(name = "Week menu", showBackground = true)
@Composable
private fun HomeWeekMenuPreview() {
    ProExpenseTheme {
        HomeWeekMenuRows(previewHomeWeekPast, {}, rememberScrollState(), Modifier.width(MenuWidth))
    }
}
