package com.arduia.expense.feature.reports.ui.download

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import com.arduia.expense.feature.reports.R
import com.arduia.expense.feature.reports.ReportChip
import com.arduia.expense.feature.reports.ReportPeriod
import com.arduia.expense.feature.reports.toggle
import com.arduia.expense.feature.reports.ui.label
import com.arduia.expense.feature.reports.words.label
import com.arduia.expense.ui.design.DateRangeField
import com.arduia.expense.ui.design.DateRangeSelection
import com.arduia.expense.ui.design.DateRangeSelectionSaver
import com.arduia.expense.ui.design.FilterChip
import com.arduia.expense.ui.design.ProDateRangeCalendar
import com.arduia.expense.ui.design.ProFoldCard
import com.arduia.expense.ui.design.ProRangeFields
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.datetime.LocalDate

@Composable
internal fun CardScope.DatesCard() {
    val period = state.form.period
    ProFoldCard(
        title = stringResource(R.string.reports_dates),
        summary = words.dates.range(period.span, withYear = true),
        open = DownloadCard.Dates in folds.cards,
        onToggle = { folds.toggle(DownloadCard.Dates) },
    ) {
        val dimens = ProExpenseTheme.dimensions
        val today = content.report.today
        var selection by rememberSaveable(stateSaver = DateRangeSelectionSaver) {
            mutableStateOf(DateRangeSelection.of(period.span))
        }

        fun openCalendar(field: DateRangeField) {
            selection = DateRangeSelection.of(period.span).highlight(field)
            folds.isCalendarOpen = true
        }
        Column(verticalArrangement = Arrangement.spacedBy(dimens.space10)) {
            DateChips(period, today, onCustom = { openCalendar(DateRangeField.Start) })
            if (folds.isCalendarOpen) {
                ProDateRangeCalendar(
                    selection = selection,
                    onSelect = {
                        selection = it
                        onEvent(DownloadEvent.Dates(ReportPeriod.custom(it.span.start, it.span.end)))
                    },
                    allowed = state.dates.allowed,
                    today = today,
                    firstDayOfWeek = state.dates.calendarStart.firstDayOfWeek,
                    inset = dimens.space2,
                    dayInset = 0.dp,
                    modifier = Modifier.bleed(dimens.space2),
                )
            } else {
                ProRangeFields(period.span, today, onOpen = ::openCalendar)
            }
        }
    }
}

/** Reaches a little into the card's own margin, so seven days fit side by side at a size that can be tapped. */
private fun Modifier.bleed(by: Dp): Modifier =
    layout { measurable, constraints ->
        val extra = by.roundToPx()
        val placeable = measurable.measure(constraints.offset(horizontal = extra * 2))
        layout(placeable.width - extra * 2, placeable.height) { placeable.place(-extra, 0) }
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CardScope.DateChips(
    period: ReportPeriod,
    today: LocalDate,
    onCustom: () -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    val chosen = ReportChip.entries.firstOrNull { it.periodFor(today, state.dates.calendarStart) == period }
    FlowRow(
        modifier = Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(dimens.space8),
        verticalArrangement = Arrangement.spacedBy(dimens.space8),
    ) {
        ReportChip.entries.forEach { chip ->
            FilterChip(
                label = stringResource(chip.label),
                selected = chip == chosen,
                onClick = {
                    folds.isCalendarOpen = false
                    onEvent(DownloadEvent.Dates(chip.periodFor(today, state.dates.calendarStart)))
                },
                containerColor = ProExpenseTheme.colors.surface,
                minHeight = dimens.space38,
            )
        }
        FilterChip(
            label = stringResource(R.string.reports_kind_custom),
            selected = chosen == null,
            onClick = onCustom,
            containerColor = ProExpenseTheme.colors.surface,
            minHeight = dimens.space38,
        )
    }
}

@Preview(name = "Builder card — dates", widthDp = 332)
@Composable
private fun DatesCardPreview() = CardPreview { DatesCard() }
