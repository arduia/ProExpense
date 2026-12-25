package com.arduia.expense.feature.reports.ui.download

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.design.ProCheckMark
import com.arduia.expense.ui.design.ProFoldArrow
import com.arduia.expense.ui.design.ProOptionRow
import com.arduia.expense.ui.design.proBoundedRipple
import com.arduia.expense.ui.design.proRippleClickable
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.shared.R as SharedR

/** A tick with what it is for and how much it holds; the whole row is the control. */
@Composable
internal fun TickRow(
    label: String,
    state: ToggleableState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    end: String? = null,
    note: String? = null,
    isIndented: Boolean = false,
    isBold: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .triStateToggleable(
                    state = state,
                    enabled = enabled,
                    role = Role.Checkbox,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = proBoundedRipple(),
                    onClick = onClick,
                ).heightIn(min = dimens.touchTargetMin)
                .padding(start = if (isIndented) dimens.space28 else 0.dp)
                .padding(vertical = dimens.space4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space10),
    ) {
        ProCheckMark(state, enabled = enabled)
        RowWords(label, note, isBold, enabled, Modifier.weight(1f))
        if (end != null) Text(end, style = ProExpenseTheme.typography.captionMedium, color = colors.onSurfaceMuted)
    }
}

@Composable
private fun RowWords(
    label: String,
    note: String?,
    isBold: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val style = ProExpenseTheme.typography.rowLabel
    Column(modifier) {
        Text(
            text = label,
            style = if (isBold) style.copy(fontWeight = FontWeight.Bold) else style,
            color = if (enabled) colors.onSurface else colors.inactive,
        )
        if (note != null) {
            Text(
                text = note,
                style = ProExpenseTheme.typography.captionMedium,
                color = if (enabled) colors.onSurfaceMuted else colors.inactive,
            )
        }
    }
}

/** Two controls side by side: the tick for all parts of the group, and the arrow that opens them. */
@Composable
internal fun GroupRow(
    label: String,
    count: String,
    state: ToggleableState,
    isOpen: Boolean,
    onTick: () -> Unit,
    onOpen: () -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    val folded = stringResource(if (isOpen) SharedR.string.fold_card_open else SharedR.string.fold_card_folded)
    Row(verticalAlignment = Alignment.CenterVertically) {
        TickRow(label, state, onTick, Modifier.weight(1f), isBold = true)
        Row(
            modifier =
                Modifier
                    .proRippleClickable(onClick = onOpen, role = Role.Button)
                    .semantics(mergeDescendants = true) {
                        contentDescription = "$label, $count"
                        stateDescription = folded
                    }.heightIn(min = dimens.touchTargetMin)
                    .padding(start = dimens.space12),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimens.space10),
        ) {
            Text(
                text = count,
                style = ProExpenseTheme.typography.captionMedium,
                color = ProExpenseTheme.colors.onSurfaceMuted,
                modifier = Modifier.clearAndSetSemantics {},
            )
            ProFoldArrow(isOpen)
        }
    }
}

/** A setting and its value in blue; without [onClick] there is nothing to choose now. */
@Composable
internal fun ValueRow(
    label: String,
    value: String,
    onClick: (() -> Unit)?,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val click = if (onClick == null) Modifier else Modifier.proRippleClickable(onClick = onClick, role = Role.Button)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .then(click)
                .semantics(mergeDescendants = true) { if (onClick == null) disabled() }
                .heightIn(min = dimens.touchTargetMin)
                .padding(vertical = dimens.space4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        Text(
            text = label,
            style = ProExpenseTheme.typography.rowLabel,
            color = if (onClick == null) colors.inactive else colors.onSurface,
        )
        Text(
            text = value,
            style = ProExpenseTheme.typography.rowLabel,
            color = if (onClick == null) colors.inactive else colors.primaryText,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}

/** The options of one setting, opened under its row; choosing one folds them again. */
@Composable
internal fun ColumnScope.OptionsInPlace(
    isOpen: Boolean,
    labels: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    AnimatedVisibility(isOpen) {
        Column(
            modifier = Modifier.selectableGroup().padding(bottom = ProExpenseTheme.dimensions.space8),
            verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space4),
        ) {
            labels.forEachIndexed { index, label ->
                ProOptionRow(label, selected = index == selected, onClick = { onSelect(index) })
            }
        }
    }
}

@Composable
internal fun RowLine() = HorizontalDivider(color = ProExpenseTheme.colors.line)

internal fun tick(on: Boolean): ToggleableState = if (on) ToggleableState.On else ToggleableState.Off

internal fun tick(
    on: Int,
    of: Int,
): ToggleableState =
    when (on) {
        0 -> ToggleableState.Off
        of -> ToggleableState.On
        else -> ToggleableState.Indeterminate
    }

@Preview(name = "Builder rows", widthDp = 328, showBackground = true)
@Composable
private fun DownloadRowsPreview() {
    ProExpenseTheme {
        Column {
            GroupRow("Spending", "3 of 4", ToggleableState.Indeterminate, isOpen = true, onTick = {}, onOpen = {})
            TickRow("Summary", ToggleableState.On, {}, isIndented = true)
            TickRow("Loans", ToggleableState.Off, {}, note = "Holds names", isIndented = true)
            TickRow("Budget", ToggleableState.Off, {}, note = "Only this month", isIndented = true, enabled = false)
            RowLine()
            ValueRow("Name", "May 2026 report", {})
            ValueRow("Paper", "PDF only", null)
            OptionsInPlace(true, listOf("A4", "Letter"), 0) {}
        }
    }
}
