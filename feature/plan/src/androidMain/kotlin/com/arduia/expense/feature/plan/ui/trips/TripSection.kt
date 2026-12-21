package com.arduia.expense.feature.plan.ui.trips

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.plan.R
import com.arduia.expense.feature.plan.ui.EventBudgetField
import com.arduia.expense.feature.plan.ui.EventFieldGroup
import com.arduia.expense.shared.CurrencyCatalog
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProFilterChip
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProSectionHeader
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.proIconClickable
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

data class TripDayUi(
    val dateLabel: String,
    val totalLabel: String,
    val count: Int,
    val fraction: Float,
    val over: Boolean,
    val today: Boolean,
)

/** Pre-formatted lines of the trip detail (REQ-PLN-2 T4, T6, T7); null lines are simply not shown. */
data class TripUi(
    val headline: String,
    val averageLine: String? = null,
    val dailyBudgetLine: String? = null,
    val canSpendLine: String? = null,
    val paceLine: String? = null,
    val paceOver: Boolean = false,
    val daysOverLine: String? = null,
    val days: List<TripDayUi> = emptyList(),
    val beforeLine: String? = null,
    val afterLine: String? = null,
    val hasBudget: Boolean = false,
    val budgetRaw: String = "",
    val budgetPreview: String? = null,
    val planned: List<PlannedRowUi> = emptyList(),
    val notPlannedLabel: String? = null,
    val categoryFields: List<CategoryPlanFieldUi> = emptyList(),
    val currencyCode: String = "USD",
)

data class PlannedRowUi(
    val label: String,
    val plannedLabel: String,
    val spentLabel: String,
    val over: Boolean,
    val fraction: Float,
)

data class CategoryPlanFieldUi(
    val id: String,
    val label: String,
    val raw: String,
)

@Composable
fun TripSection(
    trip: TripUi,
    readOnly: Boolean,
    onBudget: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(dimens.space10)) {
        Text(text = trip.headline, style = typography.profileScreenTitle, color = colors.onSurface)
        listOfNotNull(trip.averageLine, trip.dailyBudgetLine, trip.canSpendLine).forEach {
            Text(text = it, style = typography.body, color = colors.onSurfaceVariant)
        }
        trip.paceLine?.let {
            Text(
                text = it,
                style = typography.bodySemiBold,
                color = if (trip.paceOver) colors.danger else colors.success,
            )
        }
        if (!readOnly) {
            ProTextAction(
                text = stringResource(R.string.trip_budget_action),
                onClick = onBudget,
                style = typography.bodyMedium,
                color = colors.primaryText,
            )
        }
        if (trip.days.isNotEmpty()) {
            ProSectionHeader(label = stringResource(R.string.trip_by_day))
            trip.daysOverLine?.let { Text(text = it, style = typography.caption, color = colors.danger) }
            Column(verticalArrangement = Arrangement.spacedBy(dimens.space8)) {
                trip.days.forEach { TripDayRow(it) }
            }
        }
        if (trip.planned.isNotEmpty()) {
            ProSectionHeader(label = stringResource(R.string.trip_planned_vs_spent))
            Column(verticalArrangement = Arrangement.spacedBy(dimens.space8)) {
                trip.planned.forEach { PlannedRow(it) }
            }
            trip.notPlannedLabel?.let {
                Text(
                    text = stringResource(R.string.trip_not_planned, it),
                    style = typography.caption,
                    color = colors.onSurfaceMuted,
                )
            }
        }
        listOfNotNull(trip.beforeLine, trip.afterLine).forEach {
            Text(text = it, style = typography.caption, color = colors.onSurfaceMuted)
        }
    }
}

@Composable
private fun PlannedRow(row: PlannedRowUi) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(dimens.space4)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = row.label, style = typography.body, color = colors.onSurface, modifier = Modifier.weight(1f))
            Text(
                text = stringResource(R.string.trip_planned_of, row.spentLabel, row.plannedLabel),
                style = typography.listAmount,
                color = if (row.over) colors.danger else colors.onSurface,
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(colors.lineSoft),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(row.fraction.coerceIn(0f, 1f))
                    .height(6.dp)
                    .background(if (row.over) colors.danger else colors.primary),
            )
        }
    }
}

@Composable
private fun TripDayRow(day: TripDayUi) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val barColor = if (day.over) colors.danger else colors.primary

    Column(verticalArrangement = Arrangement.spacedBy(dimens.space4)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(dimens.space8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = day.dateLabel + if (day.today) " · " + stringResource(R.string.trip_today) else "",
                style = if (day.today) typography.bodySemiBold else typography.body,
                color = colors.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = pluralStringResource(R.plurals.trip_day_expenses, day.count, day.count),
                style = typography.caption,
                color = colors.onSurfaceMuted,
            )
            val amountColor = if (day.over) colors.danger else colors.onSurface
            Text(text = day.totalLabel, style = typography.listAmount, color = amountColor)
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(colors.lineSoft),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(day.fraction.coerceIn(0f, 1f))
                    .height(6.dp)
                    .background(barColor),
            )
        }
    }
}

/**
 * The trip budget sheet: the total, then only the categories the user chose to plan (added one
 * at a time from "+ Plan a category"), with Save and Remove pinned under the scrolling fields.
 */
@Composable
fun TripBudgetSheetContent(
    budgetRaw: String,
    preview: String?,
    hasBudget: Boolean,
    onBudgetChange: (String) -> Unit,
    onSave: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    categories: List<CategoryPlanFieldUi> = emptyList(),
    onCategoryChange: (id: String, raw: String) -> Unit = { _, _ -> },
    currencyCode: String = "USD",
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val categoryIds = categories.map { it.id }
    var shownIds by rememberSaveable(categoryIds) {
        mutableStateOf(ArrayList(categories.filter { it.raw.isNotEmpty() }.map { it.id }))
    }
    var choosing by rememberSaveable { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(dimens.space16),
        ) {
            EventFieldGroup(label = stringResource(R.string.event_total_budget_label)) {
                EventBudgetField(
                    rawValue = budgetRaw,
                    isError = false,
                    onValueChange = onBudgetChange,
                    symbol = CurrencyCatalog.symbolFor(currencyCode),
                    code = currencyCode,
                )
                preview?.let { Text(text = it, style = typography.caption, color = colors.onSurfaceMuted) }
            }
            CategoryPlans(
                shown = shownIds.mapNotNull { id -> categories.firstOrNull { it.id == id } },
                remaining = categories.filter { it.id !in shownIds },
                choosing = choosing,
                currencyCode = currencyCode,
                onChoose = { choosing = true },
                onAdd = { id ->
                    shownIds = ArrayList(shownIds + id)
                    choosing = false
                },
                onRemoveRow = { id ->
                    shownIds = ArrayList(shownIds - id)
                    onCategoryChange(id, "")
                },
                onCategoryChange = onCategoryChange,
            )
        }
        TripBudgetActions(
            canSave = budgetRaw.isNotEmpty() && budgetRaw.any { it != '0' },
            hasBudget = hasBudget,
            onSave = onSave,
            onRemove = onRemove,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryPlans(
    shown: List<CategoryPlanFieldUi>,
    remaining: List<CategoryPlanFieldUi>,
    choosing: Boolean,
    currencyCode: String,
    onChoose: () -> Unit,
    onAdd: (String) -> Unit,
    onRemoveRow: (String) -> Unit,
    onCategoryChange: (id: String, raw: String) -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    if (shown.isNotEmpty()) {
        EventFieldGroup(label = stringResource(R.string.trip_plan_by_category)) {
            shown.forEach { field ->
                CategoryPlanRow(
                    field = field,
                    currencyCode = currencyCode,
                    onChange = { onCategoryChange(field.id, it) },
                    onRemove = { onRemoveRow(field.id) },
                )
            }
        }
    }
    when {
        remaining.isEmpty() -> Unit
        choosing ->
            FlowRow(
                modifier = Modifier.testTag(TRIP_CATEGORY_CHOICES_TAG),
                horizontalArrangement = Arrangement.spacedBy(dimens.space8),
                verticalArrangement = Arrangement.spacedBy(dimens.space8),
            ) {
                remaining.forEach { field ->
                    ProFilterChip(label = field.label, active = false, onClick = { onAdd(field.id) })
                }
            }
        else ->
            ProTextAction(
                text = stringResource(R.string.trip_plan_category_add),
                onClick = onChoose,
                style = typography.bodyMedium,
                color = colors.primaryText,
                leading = {
                    ProIcon(
                        glyph = ProIconGlyph.Plus,
                        contentDescription = null,
                        tint = colors.primaryText,
                        size = dimens.iconInline,
                    )
                },
            )
    }
}

@Composable
private fun CategoryPlanRow(
    field: CategoryPlanFieldUi,
    currencyCode: String,
    onChange: (String) -> Unit,
    onRemove: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space8),
    ) {
        Text(
            text = field.label,
            style = ProExpenseTheme.typography.body,
            color = colors.onSurface,
            modifier = Modifier.weight(1f),
        )
        Box(Modifier.width(dimens.tripCategoryAmountWidth)) {
            EventBudgetField(
                rawValue = field.raw,
                isError = false,
                onValueChange = onChange,
                symbol = CurrencyCatalog.symbolFor(currencyCode),
                code = currencyCode,
            )
        }
        ProIcon(
            glyph = ProIconGlyph.Close,
            contentDescription = stringResource(R.string.trip_plan_category_remove_cd, field.label),
            tint = colors.onSurfaceMuted,
            size = dimens.iconInline,
            modifier = Modifier.proIconClickable(onClick = onRemove),
        )
    }
}

@Composable
private fun TripBudgetActions(
    canSave: Boolean,
    hasBudget: Boolean,
    onSave: () -> Unit,
    onRemove: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = dimens.space16),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(dimens.space8),
    ) {
        ProButton(
            text = stringResource(R.string.trip_budget_save),
            onClick = onSave,
            variant = ProButtonVariant.Primary,
            size = ProButtonSize.Lg,
            fillMaxWidth = true,
            enabled = canSave,
        )
        if (hasBudget) {
            ProTextAction(
                text = stringResource(R.string.trip_budget_remove),
                onClick = onRemove,
                style = ProExpenseTheme.typography.bodyMedium,
                color = colors.danger,
            )
        }
    }
}

const val TRIP_CATEGORY_CHOICES_TAG = "tripCategoryChoices"

@Suppress("MagicNumber")
val previewTripUi =
    TripUi(
        headline = "15 days · $760 spent",
        averageLine = "Average $253 a day",
        dailyBudgetLine = "Daily budget $133",
        canSpendLine = "You can spend $119 a day for 12 days",
        paceLine = "Over pace by $120 a day",
        paceOver = true,
        daysOverLine = "2 days over the $133 daily budget",
        days =
            listOf(
                TripDayUi("May 12", "$310", 3, 1f, over = true, today = false),
                TripDayUi("May 13", "$180", 2, 0.58f, over = true, today = false),
                TripDayUi("May 14", "$270", 4, 0.87f, over = false, today = true),
            ),
        beforeLine = "Before the trip $40",
        hasBudget = true,
        budgetRaw = "2000",
        budgetPreview = "≈ $133 a day for 15 days",
    )

@Preview(name = "Trip section", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 560, showBackground = true)
@Composable
private fun TripSectionPreview() {
    ProExpenseTheme {
        Box(Modifier.padding(16.dp)) { TripSection(previewTripUi, readOnly = false, onBudget = {}) }
    }
}

@Preview(name = "Trip budget sheet", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 420, showBackground = true)
@Composable
private fun TripBudgetSheetPreview() {
    ProExpenseTheme {
        Box(Modifier.padding(16.dp)) {
            TripBudgetSheetContent("2000", "≈ $133 a day for 15 days", hasBudget = true, onBudgetChange = {}, onSave = {}, onRemove = {})
        }
    }
}

@Preview(
    name = "Trip budget sheet — planned category",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = 520,
    showBackground = true,
)
@Composable
private fun TripBudgetSheetPlannedPreview() {
    ProExpenseTheme {
        Box(Modifier.padding(16.dp)) {
            TripBudgetSheetContent(
                budgetRaw = "2000",
                preview = "≈ $133 a day for 15 days",
                hasBudget = true,
                onBudgetChange = {},
                onSave = {},
                onRemove = {},
                categories = listOf(CategoryPlanFieldUi("food", "Food", "300"), CategoryPlanFieldUi("fun", "Fun", "")),
            )
        }
    }
}
