package com.arduia.expense.feature.plan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.plan.R
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProSectionHeader
import com.arduia.expense.ui.design.ProTextAction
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
        listOfNotNull(trip.beforeLine, trip.afterLine).forEach {
            Text(text = it, style = typography.caption, color = colors.onSurfaceMuted)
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

@Composable
fun TripBudgetSheetContent(
    budgetRaw: String,
    preview: String?,
    hasBudget: Boolean,
    onBudgetChange: (String) -> Unit,
    onSave: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(dimens.space16)) {
        EventFieldGroup(label = stringResource(R.string.event_total_budget_label)) {
            EventBudgetField(rawValue = budgetRaw, isError = false, onValueChange = onBudgetChange)
            preview?.let { Text(text = it, style = typography.caption, color = colors.onSurfaceMuted) }
        }
        ProButton(
            text = stringResource(R.string.trip_budget_save),
            onClick = onSave,
            variant = ProButtonVariant.Primary,
            size = ProButtonSize.Lg,
            fillMaxWidth = true,
            enabled = budgetRaw.isNotEmpty() && budgetRaw.any { it != '0' },
        )
        if (hasBudget) {
            ProTextAction(
                text = stringResource(R.string.trip_budget_remove),
                onClick = onRemove,
                style = typography.bodyMedium,
                color = colors.danger,
            )
        }
    }
}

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
