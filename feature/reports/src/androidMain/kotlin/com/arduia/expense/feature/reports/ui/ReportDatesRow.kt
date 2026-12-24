package com.arduia.expense.feature.reports.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.arduia.expense.feature.reports.R
import com.arduia.expense.feature.reports.ReportChip
import com.arduia.expense.ui.design.FilterChip
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.horizontalFadingEdge
import com.arduia.expense.ui.design.proRippleClickable
import com.arduia.expense.ui.theme.ProExpenseTheme

/** Quick choices with the calendar button fixed at the end (R1); [chosen] is the name of dates no chip stands for. */
@Composable
internal fun ReportDatesRow(
    selected: ReportChip?,
    chosen: String?,
    onEvent: (ReportEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    val scroll = rememberScrollState()
    val rowReady = scroll.maxValue in 1 until Int.MAX_VALUE
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space8),
    ) {
        Row(
            modifier =
                Modifier
                    .weight(1f)
                    .horizontalFadingEdge(scroll)
                    .horizontalScroll(scroll)
                    .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(dimens.space6),
        ) {
            if (chosen != null) DateChip(chosen, true, rowReady) { onEvent(ReportEvent.ChooseDates) }
            ReportChip.entries.forEach { chip ->
                DateChip(stringResource(chip.label), chip == selected, rowReady) { onEvent(ReportEvent.Chip(chip)) }
            }
        }
        CalendarButton(isOn = chosen != null) { onEvent(ReportEvent.ChooseDates) }
    }
}

internal val ReportChip.label: Int
    get() =
        when (this) {
            ReportChip.ThisWeek -> R.string.reports_chip_this_week
            ReportChip.ThisMonth -> R.string.reports_chip_this_month
            ReportChip.LastMonth -> R.string.reports_chip_last_month
            ReportChip.ThisYear -> R.string.reports_chip_this_year
        }

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DateChip(
    label: String,
    selected: Boolean,
    // The row knows its width only after the first layout; until then nothing can be brought into view.
    rowReady: Boolean,
    onClick: () -> Unit,
) {
    val intoView = remember { BringIntoViewRequester() }
    var size by remember { mutableStateOf(IntSize.Zero) }
    // With room on both sides, so the chosen dates never sit under the soft edge.
    val room = with(LocalDensity.current) { ProExpenseTheme.dimensions.space32.toPx() }
    LaunchedEffect(selected, label, rowReady, size) {
        if (selected) intoView.bringIntoView(size.toSize().toRect().inflate(room))
    }
    FilterChip(
        label = label,
        selected = selected,
        onClick = onClick,
        containerColor = ProExpenseTheme.colors.surface,
        minHeight = ProExpenseTheme.dimensions.space38,
        modifier = Modifier.bringIntoViewRequester(intoView).onSizeChanged { size = it },
    )
}

@Composable
private fun CalendarButton(
    isOn: Boolean,
    onClick: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val shape = ProExpenseTheme.shapes.tileSmall
    Box(
        modifier =
            Modifier
                .size(width = dimens.touchTargetMin, height = dimens.space44)
                .clip(shape)
                .background(if (isOn) colors.onSurface else colors.surface)
                .border(1.dp, if (isOn) colors.onSurface else colors.lineStrong, shape)
                .proRippleClickable(onClick = onClick, role = Role.Button),
        contentAlignment = Alignment.Center,
    ) {
        ProIcon(
            glyph = ProIconGlyph.Calendar,
            contentDescription = stringResource(R.string.reports_choose_dates),
            tint = if (isOn) colors.paper else colors.onSurfaceVariant,
            size = dimens.backTileIcon,
        )
    }
}

@Preview(name = "Dates row — quick choice", widthDp = 328, showBackground = true)
@Composable
private fun ReportDatesRowPreview() {
    ProExpenseTheme { ReportDatesRow(ReportChip.ThisMonth, null, {}) }
}

@Preview(name = "Dates row — chosen dates", widthDp = 328, showBackground = true)
@Composable
private fun ReportDatesRowChosenPreview() {
    ProExpenseTheme { ReportDatesRow(null, "May 10 – 16", {}) }
}
