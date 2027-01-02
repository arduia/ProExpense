package com.arduia.expense.feature.sharedcost.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.sharedcost.R
import com.arduia.expense.feature.sharedcost.ui.preview.SharedCostParticipantUi
import com.arduia.expense.feature.sharedcost.ui.preview.SharedCostUiState
import com.arduia.expense.feature.sharedcost.ui.preview.previewSplitState
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProSwitch
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.design.proOptionRowPadding
import com.arduia.expense.ui.design.proSwitchRow
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** The optional choices under the shares: who paid, who paid back, the group cost, and the expense switch. */
@Composable
internal fun SharedCostExtras(
    state: SharedCostUiState,
    actions: SplitDetailsActions,
    modifier: Modifier = Modifier,
    eventName: String? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space20),
    ) {
        PeopleChoice(
            label = stringResource(R.string.shared_paid_by_label),
            state = state,
            isShown = { true },
            isSelected = { it == state.payerIndex },
            onClick = actions.onPayerChange,
        )
        PeopleChoice(
            label = stringResource(R.string.shared_paid_back_label),
            caption = stringResource(R.string.shared_paid_back_caption),
            state = state,
            isShown = { it != state.payerIndex },
            isSelected = { it in state.settledIndices },
            onClick = actions.onSettledToggle,
        )
        EventChoice(eventName, actions.onPickEvent)
        SharedCostRecordAsTransactionRow(state.recordAsTransaction, actions.onRecordAsTransactionChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PeopleChoice(
    label: String,
    state: SharedCostUiState,
    isShown: (Int) -> Boolean,
    isSelected: (Int) -> Boolean,
    onClick: (Int) -> Unit,
    caption: String? = null,
) {
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Column {
        Text(text = label, style = typography.bodyMedium, color = ProExpenseTheme.colors.onSurface)
        if (caption != null) {
            Text(
                text = caption,
                style = typography.caption,
                color = ProExpenseTheme.colors.onSurfaceMuted,
                modifier = Modifier.padding(top = dimens.space2),
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(dimens.space8),
            verticalArrangement = Arrangement.spacedBy(dimens.space8),
            modifier = Modifier.padding(top = dimens.space8),
        ) {
            state.participants.forEachIndexed { index, person ->
                if (isShown(index)) PeopleChip(state.chipLabel(person), isSelected(index), onClick = { onClick(index) })
            }
        }
    }
}

/** Two people of one name in a split carry what tells them apart. */
private fun SharedCostUiState.chipLabel(person: SharedCostParticipantUi): String {
    val isShared = participants.count { it.name.equals(person.name, ignoreCase = true) } > 1
    return listOfNotNull(person.name, person.friend?.caption?.takeIf { isShared }).joinToString(" · ")
}

@Composable
private fun EventChoice(
    eventName: String?,
    onPickEvent: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val rowShape = ProExpenseTheme.shapes.searchField
    Column(verticalArrangement = Arrangement.spacedBy(dimens.space8)) {
        Text(
            text = stringResource(R.string.shared_event_label),
            style = typography.bodyMedium,
            color = colors.onSurface,
        )
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(rowShape)
                    .border(BorderStroke(1.dp, colors.lineStrong), rowShape)
                    .background(colors.surface)
                    .proClickable(onClick = onPickEvent, shape = rowShape, role = Role.Button)
                    .heightIn(min = dimens.touchTargetMin)
                    .proOptionRowPadding()
                    .testTag("split_event_row"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimens.space8),
        ) {
            Text(
                text = eventName ?: stringResource(R.string.shared_event_none),
                style = typography.bodyMedium,
                color = if (eventName == null) colors.onSurfaceMuted else colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            ProIcon(
                glyph = ProIconGlyph.ChevronRight,
                contentDescription = null,
                tint = colors.muted,
                size = dimens.iconInline,
            )
        }
    }
}

@Composable
private fun PeopleChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val shape = ProExpenseTheme.shapes.chip
    Text(
        text = label,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = ProExpenseTheme.typography.bodyMedium,
        color = if (selected) colors.onPrimary else colors.onSurface,
        modifier =
            Modifier
                .clip(shape)
                .background(if (selected) colors.primary else colors.paperAlt)
                .proClickable(onClick = onClick, shape = shape, role = Role.RadioButton)
                .padding(horizontal = dimens.space16, vertical = dimens.space8)
                .semantics { this.selected = selected },
    )
}

@Composable
private fun SharedCostRecordAsTransactionRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .proSwitchRow(checked = checked, onCheckedChange = onCheckedChange)
                .heightIn(min = dimens.touchTargetMin),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(dimens.space4)) {
            Text(
                text = stringResource(R.string.shared_record_as_transaction_label),
                style = typography.bodyMedium,
                color = colors.onSurface,
            )
            Text(
                text = stringResource(R.string.shared_record_as_transaction_caption),
                style = typography.caption,
                color = colors.onSurfaceMuted,
            )
        }
        ProSwitch(
            checked = checked,
        )
    }
}

@Preview(showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun SharedCostExtrasPreview() {
    ProExpenseTheme {
        SharedCostExtras(
            state = previewSplitState().copy(payerIndex = 1, settledIndices = setOf(2), recordAsTransaction = true),
            actions = SplitDetailsActions(),
            eventName = "Bali trip",
            modifier = Modifier.padding(ProExpenseTheme.dimensions.space16),
        )
    }
}
