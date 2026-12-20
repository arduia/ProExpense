package com.arduia.expense.feature.plan.ui.events

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.plan.R
import com.arduia.expense.feature.plan.ui.EventBudgetField
import com.arduia.expense.feature.plan.ui.EventFieldError
import com.arduia.expense.feature.plan.ui.EventFieldGroup
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProSectionHeader
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.design.proListRowPadding
import com.arduia.expense.ui.design.proOptionRowPadding
import com.arduia.expense.ui.design.rememberAutoFocusRequester
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

data class EventItemUi(
    val id: String,
    val title: String,
    val costLabel: String? = null,
    val bought: Boolean = false,
    val recordedLabel: String? = null,
    val mustHave: Boolean = true,
    val canMoveUp: Boolean = false,
    val canMoveDown: Boolean = false,
    val costRaw: String = "",
    val hasRecordedExpense: Boolean = false,
)

data class EventItemsUi(
    val mustHave: List<EventItemUi> = emptyList(),
    val niceToHave: List<EventItemUi> = emptyList(),
    val plannedNote: String? = null,
    val plannedLabel: String? = null,
    val allBoughtLabel: String? = null,
)

data class EventItemFormState(
    val itemId: String? = null,
    val title: String = "",
    val costRaw: String = "",
    val mustHave: Boolean = true,
    val hasRecordedExpense: Boolean = false,
    val capReached: Boolean = false,
) {
    val canSave: Boolean get() = title.isNotBlank() && !capReached
}

@Composable
fun EventItemsSection(
    items: EventItemsUi,
    readOnly: Boolean,
    onToggle: (String) -> Unit,
    onEdit: (EventItemUi) -> Unit,
    onAdd: (mustHave: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(dimens.space20)) {
        items.allBoughtLabel?.let {
            Text(text = it, style = typography.bodySemiBold, color = colors.success)
        }
        items.plannedLabel?.let { Text(text = it, style = typography.caption, color = colors.onSurfaceMuted) }
        items.plannedNote?.let { Text(text = it, style = typography.caption, color = colors.warning) }
        EventItemGroup(
            label = stringResource(R.string.plan_items_must_have),
            rows = items.mustHave,
            readOnly = readOnly,
            onToggle = onToggle,
            onEdit = onEdit,
            onAdd = { onAdd(true) },
        )
        EventItemGroup(
            label = stringResource(R.string.plan_items_nice_to_have),
            rows = items.niceToHave,
            readOnly = readOnly,
            onToggle = onToggle,
            onEdit = onEdit,
            onAdd = { onAdd(false) },
        )
    }
}

@Composable
private fun EventItemGroup(
    label: String,
    rows: List<EventItemUi>,
    readOnly: Boolean,
    onToggle: (String) -> Unit,
    onEdit: (EventItemUi) -> Unit,
    onAdd: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    Column(verticalArrangement = Arrangement.spacedBy(dimens.space10)) {
        ProSectionHeader(
            label = label,
            trailing =
                if (readOnly) {
                    null
                } else {
                    {
                        ProTextAction(
                            text = stringResource(R.string.plan_items_add),
                            onClick = onAdd,
                            style = typography.bodyMedium,
                            color = colors.primaryText,
                        )
                    }
                },
        )
        if (rows.isNotEmpty()) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(ProExpenseTheme.shapes.card)
                        .border(BorderStroke(1.dp, colors.line), ProExpenseTheme.shapes.card)
                        .background(colors.surface),
            ) {
                rows.forEachIndexed { index, row ->
                    if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.lineSoft))
                    EventItemRow(row, readOnly, onToggle = { onToggle(row.id) }, onEdit = { onEdit(row) })
                }
            }
        }
    }
}

@Composable
private fun EventItemRow(
    row: EventItemUi,
    readOnly: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val editModifier = if (readOnly) Modifier else Modifier.proClickable(onClick = onEdit, shape = RectangleShape)
    val boughtCd = stringResource(if (row.bought) R.string.plan_item_bought_cd else R.string.plan_item_not_bought_cd)

    Row(
        modifier = Modifier.fillMaxWidth().proListRowPadding(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        Box(
            modifier =
                Modifier
                    .size(dimens.iconBadge)
                    .clip(CircleShape)
                    .border(BorderStroke(1.dp, if (row.bought) colors.success else colors.lineStrong), CircleShape)
                    .background(if (row.bought) colors.success else colors.surface)
                    .semantics { contentDescription = boughtCd }
                    .let {
                        if (readOnly) {
                            it
                        } else {
                            it.proClickable(
                                onClick = onToggle,
                                shape = CircleShape,
                                role = androidx.compose.ui.semantics.Role.Checkbox,
                            )
                        }
                    },
            contentAlignment = Alignment.Center,
        ) {
            if (row.bought) {
                ProIcon(
                    glyph = ProIconGlyph.Check,
                    contentDescription = null,
                    tint = colors.surface,
                    size = dimens.iconInline,
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f).then(editModifier),
        ) {
            Text(text = row.title, style = typography.bodySemiBold, color = colors.onSurface)
            val sub = row.recordedLabel ?: row.costLabel
            if (sub != null) {
                Text(
                    text = sub,
                    style = typography.caption,
                    color = if (row.recordedLabel != null) colors.success else colors.onSurfaceMuted,
                )
            }
        }
    }
}

@Composable
fun EventItemSheetContent(
    form: EventItemFormState,
    onTitleChange: (String) -> Unit,
    onCostChange: (String) -> Unit,
    onPriorityChange: (mustHave: Boolean) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
    onRecord: (() -> Unit)? = null,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val focus = rememberAutoFocusRequester()
    val shape = ProExpenseTheme.shapes.searchField

    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(dimens.space16),
    ) {
        EventFieldGroup(label = stringResource(R.string.plan_item_title_label)) {
            BasicTextField(
                value = form.title,
                onValueChange = { onTitleChange(it.take(MAX_ITEM_TITLE_CHARS)) },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .border(BorderStroke(1.dp, colors.lineStrong), shape)
                        .background(colors.surface)
                        .proOptionRowPadding()
                        .focusRequester(focus),
                textStyle = typography.body.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                singleLine = true,
                decorationBox = { inner ->
                    Box {
                        if (form.title.isEmpty()) {
                            Text(
                                text = stringResource(R.string.plan_item_title_placeholder),
                                style = typography.body,
                                color = colors.muted,
                            )
                        }
                        inner()
                    }
                },
            )
        }
        EventFieldGroup(label = stringResource(R.string.plan_item_cost_label)) {
            EventBudgetField(rawValue = form.costRaw, isError = false, onValueChange = onCostChange)
        }
        EventFieldGroup(label = stringResource(R.string.plan_item_priority_label)) {
            Row(horizontalArrangement = Arrangement.spacedBy(dimens.space8)) {
                ProButton(
                    text = stringResource(R.string.plan_items_must_have),
                    onClick = { onPriorityChange(true) },
                    variant = if (form.mustHave) ProButtonVariant.Primary else ProButtonVariant.Secondary,
                    size = ProButtonSize.Md,
                )
                ProButton(
                    text = stringResource(R.string.plan_items_nice_to_have),
                    onClick = { onPriorityChange(false) },
                    variant = if (!form.mustHave) ProButtonVariant.Primary else ProButtonVariant.Secondary,
                    size = ProButtonSize.Md,
                )
            }
        }
        if (form.capReached) {
            EventFieldError(message = stringResource(R.string.plan_items_cap))
        }
        ProButton(
            text = stringResource(R.string.plan_item_save),
            onClick = onSave,
            variant = ProButtonVariant.Primary,
            size = ProButtonSize.Lg,
            fillMaxWidth = true,
            enabled = form.canSave,
        )
        if (form.itemId != null && !form.hasRecordedExpense && onRecord != null) {
            ProButton(
                text = stringResource(R.string.plan_item_record),
                onClick = onRecord,
                variant = ProButtonVariant.Secondary,
                size = ProButtonSize.Lg,
                fillMaxWidth = true,
            )
        }
        if (form.itemId != null) {
            if (form.hasRecordedExpense) {
                Text(
                    text = stringResource(R.string.plan_item_recorded_stays),
                    style = typography.caption,
                    color = colors.onSurfaceMuted,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(dimens.space16)) {
                onMoveUp?.let {
                    ProTextAction(
                        text = stringResource(R.string.plan_item_move_up),
                        onClick = it,
                        style = typography.bodyMedium,
                        color = colors.primaryText,
                    )
                }
                onMoveDown?.let {
                    ProTextAction(
                        text = stringResource(R.string.plan_item_move_down),
                        onClick = it,
                        style = typography.bodyMedium,
                        color = colors.primaryText,
                    )
                }
                ProTextAction(
                    text = stringResource(R.string.plan_item_delete),
                    onClick = onDelete,
                    style = typography.bodyMedium,
                    color = colors.danger,
                )
            }
        }
    }
}

private const val MAX_ITEM_TITLE_CHARS = 40

val previewEventItems =
    EventItemsUi(
        mustHave =
            listOf(
                EventItemUi("1", "Venue", "$2,000", bought = true, recordedLabel = "recorded $1,950"),
                EventItemUi("2", "Catering", "$850", bought = false),
                EventItemUi("3", "Rings"),
            ),
        niceToHave = listOf(EventItemUi("4", "Flowers", "$300", mustHave = false)),
        plannedLabel = "Planned $3,150",
        plannedNote = "Nice-to-haves would take you $450 over.",
    )

@Preview(name = "Event items", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 560, showBackground = true)
@Composable
private fun EventItemsPreview() {
    ProExpenseTheme {
        Box(Modifier.padding(16.dp)) {
            EventItemsSection(previewEventItems, readOnly = false, onToggle = {}, onEdit = {}, onAdd = {})
        }
    }
}

@Preview(name = "Event item sheet", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 560, showBackground = true)
@Composable
private fun EventItemSheetPreview() {
    ProExpenseTheme {
        Box(Modifier.padding(16.dp)) {
            EventItemSheetContent(
                form = EventItemFormState(itemId = "2", title = "Catering", costRaw = "850", hasRecordedExpense = true),
                onTitleChange = {},
                onCostChange = {},
                onPriorityChange = {},
                onSave = {},
                onDelete = {},
                onMoveUp = {},
                onMoveDown = {},
            )
        }
    }
}
