package com.arduia.expense.feature.plan.ui.events

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.plan.R
import com.arduia.expense.feature.plan.ui.EventBudgetField
import com.arduia.expense.feature.plan.ui.EventFieldError
import com.arduia.expense.feature.plan.ui.EventFieldGroup
import com.arduia.expense.feature.plan.ui.rememberEndCursorValue
import com.arduia.expense.shared.CurrencyCatalog
import com.arduia.expense.ui.design.CategoryPicker
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProCheckbox
import com.arduia.expense.ui.design.ProDragHandle
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProSectionHeader
import com.arduia.expense.ui.design.ProSectionHeaderCount
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.proCardShadow
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.design.proListRowPadding
import com.arduia.expense.ui.design.proOptionRowPadding
import com.arduia.expense.ui.design.proOverflowTarget
import com.arduia.expense.ui.design.proRippleClickable
import com.arduia.expense.ui.design.rememberAutoFocusRequester
import com.arduia.expense.ui.design.rememberReorderState
import com.arduia.expense.ui.design.reorderGesture
import com.arduia.expense.ui.design.reorderItem
import com.arduia.expense.ui.design.verticalFadingEdge
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

data class EventItemUi(
    val id: String,
    val title: String,
    val costLabel: String? = null,
    val bought: Boolean = false,
    // What the linked expense cost, in the plan currency; null while nothing is recorded.
    val paidLabel: String? = null,
    val recordId: String? = null,
    val mustHave: Boolean = true,
    val costRaw: String = "",
    val hasRecordedExpense: Boolean = false,
    // As stored with the item; ItemCategories says which one that means today.
    val categoryId: String? = null,
)

data class EventItemsUi(
    val mustHave: List<EventItemUi> = emptyList(),
    val niceToHave: List<EventItemUi> = emptyList(),
    val mustPlannedLabel: String? = null,
    val nicePlannedLabel: String? = null,
    val plannedNote: String? = null,
)

data class EventItemFormState(
    val itemId: String? = null,
    val title: String = "",
    val costRaw: String = "",
    val mustHave: Boolean = true,
    val bought: Boolean = false,
    val hasRecordedExpense: Boolean = false,
    val capReached: Boolean = false,
    val categoryId: String? = null,
) {
    val canSave: Boolean get() = title.isNotBlank() && !capReached
}

@Composable
fun EventItemsSection(
    items: EventItemsUi,
    readOnly: Boolean,
    onEdit: (EventItemUi) -> Unit,
    onAdd: (mustHave: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onRecord: (EventItemUi) -> Unit = {},
    onConfirm: (EventItemUi) -> Unit = {},
    onReorder: (orderedIds: List<String>) -> Unit = {},
    onExpense: (recordId: String) -> Unit = {},
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(dimens.space20)) {
        items.plannedNote?.let { Text(text = it, style = typography.caption, color = colors.warning) }
        val actions = ItemRowActions(readOnly, onEdit, onRecord, onConfirm, onReorder, onExpense)
        val empty = items.mustHave.isEmpty() && items.niceToHave.isEmpty()
        EventItemGroup(
            label = stringResource(R.string.plan_items_must_have),
            plannedLabel = items.mustPlannedLabel,
            rows = items.mustHave,
            actions = actions,
            onAdd = { onAdd(true) },
            hint = stringResource(R.string.plan_items_empty_hint).takeIf { empty && !readOnly },
        )
        // An empty second list is only shown while the whole plan is empty.
        if (empty || items.niceToHave.isNotEmpty()) {
            EventItemGroup(
                label = stringResource(R.string.plan_items_nice_to_have),
                plannedLabel = items.nicePlannedLabel,
                rows = items.niceToHave,
                actions = actions,
                onAdd = { onAdd(false) },
            )
        }
    }
}

private class ItemRowActions(
    val readOnly: Boolean,
    val onEdit: (EventItemUi) -> Unit,
    val onRecord: (EventItemUi) -> Unit,
    val onConfirm: (EventItemUi) -> Unit,
    val onReorder: (orderedIds: List<String>) -> Unit,
    val onExpense: (recordId: String) -> Unit,
)

@Composable
private fun EventItemGroup(
    label: String,
    plannedLabel: String?,
    rows: List<EventItemUi>,
    actions: ItemRowActions,
    onAdd: () -> Unit,
    hint: String? = null,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    Column(verticalArrangement = Arrangement.spacedBy(dimens.space10)) {
        if (actions.readOnly && rows.isEmpty()) return@Column
        ProSectionHeader(
            label = label,
            labelColor = colors.onSurface,
            labelStyle = typography.sectionHead,
            trailing = plannedLabel?.let { { ProSectionHeaderCount(it) } },
        )
        hint?.let { Text(text = it, style = typography.caption, color = colors.onSurfaceMuted) }
        if (rows.isNotEmpty()) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(ProExpenseTheme.shapes.card)
                        .border(BorderStroke(1.dp, colors.line), ProExpenseTheme.shapes.card)
                        .background(colors.surface),
            ) {
                ReorderableItemRows(rows, actions)
            }
        }
        if (!actions.readOnly) {
            ProTextAction(
                text = stringResource(R.string.plan_items_add),
                onClick = onAdd,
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
}

/** PC14 — long-press a row and drag it to sort; TalkBack gets Move up / Move down instead. */
@Composable
private fun ReorderableItemRows(
    rows: List<EventItemUi>,
    actions: ItemRowActions,
) {
    val colors = ProExpenseTheme.colors
    val reorderState = rememberReorderState()
    var order by remember(rows) { mutableStateOf(rows) }
    val move: (Int, Int) -> Unit = { from, to ->
        order = order.toMutableList().apply { add(to, removeAt(from)) }
    }
    val finish: (Boolean) -> Unit = { committed ->
        if (committed && order.map { it.id } != rows.map { it.id }) {
            actions.onReorder(order.map { it.id })
        } else if (!committed) {
            order = rows
        }
    }
    val moveUp = stringResource(R.string.plan_item_move_up)
    val moveDown = stringResource(R.string.plan_item_move_down)
    order.forEachIndexed { index, row ->
        key(row.id) {
            if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.lineSoft))
            val stepTo: (Int) -> Boolean = { to ->
                move(index, to)
                finish(true)
                true
            }
            val lifted = reorderState.draggingIndex == index
            val sortable = !actions.readOnly && order.size >= 2
            val handleModifier =
                Modifier.testTag(eventItemHandleTag(row.id)).reorderGesture(
                    state = reorderState,
                    index = index,
                    count = order.size,
                    onMove = move,
                    onFinished = finish,
                )
            val dragModifier =
                if (!sortable) {
                    Modifier
                } else {
                    Modifier
                        .reorderItem(reorderState, index)
                        .then(if (lifted) Modifier.proCardShadow(RectangleShape) else Modifier)
                        .background(colors.surface)
                        .reorderGesture(
                            state = reorderState,
                            index = index,
                            count = order.size,
                            onMove = move,
                            onFinished = finish,
                            longPress = true,
                        ).semantics { customActions = moveActions(index, order.lastIndex, moveUp, moveDown, stepTo) }
                }
            EventItemRow(
                row = row,
                actions = actions,
                modifier = Modifier.testTag(eventItemRowTag(row.id)).then(dragModifier),
                handle = if (sortable) handleModifier else null,
            )
        }
    }
}

private fun moveActions(
    index: Int,
    lastIndex: Int,
    moveUp: String,
    moveDown: String,
    stepTo: (Int) -> Boolean,
): List<CustomAccessibilityAction> =
    buildList {
        if (index > 0) add(CustomAccessibilityAction(moveUp) { stepTo(index - 1) })
        if (index < lastIndex) add(CustomAccessibilityAction(moveDown) { stepTo(index + 1) })
    }

fun eventItemRowTag(itemId: String): String = "eventItemRow_$itemId"

fun eventItemHandleTag(itemId: String): String = "eventItemHandle_$itemId"

@Composable
private fun EventItemRow(
    row: EventItemUi,
    actions: ItemRowActions,
    modifier: Modifier = Modifier,
    handle: Modifier? = null,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val editModifier =
        if (actions.readOnly) {
            Modifier
        } else {
            Modifier.proClickable(onClick = { actions.onEdit(row) }, shape = RectangleShape)
        }
    val boughtCd = stringResource(if (row.bought) R.string.plan_item_bought_cd else R.string.plan_item_not_bought_cd)

    // An open plan keeps the handle slot on every row, so amounts line up across both sections;
    // the handle's own box stands in for the row's end inset.
    val rowPadding =
        if (actions.readOnly) {
            Modifier.proListRowPadding()
        } else {
            Modifier
                .padding(start = dimens.space16, end = dimens.space4)
                .padding(vertical = dimens.rowPaddingV)
        }
    Row(
        modifier = modifier.fillMaxWidth().then(editModifier).then(rowPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        ProCheckbox(
            checked = row.bought,
            // E5, E14: a tick is never taken back, so it is asked for first.
            onCheckedChange = if (actions.readOnly || row.bought) null else { _ -> actions.onConfirm(row) },
            contentDescription = boughtCd,
            // A final tick answers to nothing: without this the tap would fall through to the row and open the form.
            modifier =
                if (row.bought && !actions.readOnly) {
                    Modifier
                        .proOverflowTarget()
                        .pointerInput(Unit) { detectTapGestures {} }
                        .wrapContentSize()
                } else {
                    Modifier
                },
        )
        // Large text: the amount moves under the title so the title keeps the row's width (PC14).
        val amountBelow = LocalDensity.current.fontScale >= LARGE_TEXT_SCALE
        Column(modifier = Modifier.weight(1f)) {
            Text(text = row.title, style = typography.bodySemiBold, color = colors.onSurface)
            if (amountBelow) {
                row.amountLabel?.let { Text(text = it, style = typography.listAmount, color = colors.onSurface) }
            }
            ItemStatusLine(row, canRecord = !actions.readOnly, actions = actions)
        }
        if (!amountBelow) {
            row.amountLabel?.let {
                Text(text = it, style = typography.listAmount, color = colors.onSurface)
            }
        }
        when {
            handle != null -> ProDragHandle(modifier = handle)
            !actions.readOnly -> Spacer(Modifier.width(dimens.reorderHandleWidth))
        }
    }
}

private val EventItemUi.amountLabel: String? get() = paidLabel ?: costLabel

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ItemStatusLine(
    row: EventItemUi,
    canRecord: Boolean,
    actions: ItemRowActions,
) {
    val colors = ProExpenseTheme.colors
    val typography = ProExpenseTheme.typography
    val separator = stringResource(R.string.plan_item_separator)
    val muted = colors.onSurfaceMuted

    @Composable
    fun Plain(text: String) = Text(text = text, style = typography.caption, color = muted)

    @Composable
    fun Link(
        text: String,
        onClick: () -> Unit,
    ) = Text(
        text = text,
        style = typography.caption,
        color = colors.primaryText,
        modifier =
            Modifier
                .proOverflowTarget()
                .clip(ProExpenseTheme.shapes.buttonSm)
                .proRippleClickable(onClick = onClick, role = Role.Button)
                .wrapContentSize(),
    )

    FlowRow(itemVerticalAlignment = Alignment.CenterVertically) {
        val paid = row.paidLabel
        val expected = row.costLabel?.let { stringResource(R.string.plan_item_expected, it) }
        when {
            paid != null -> {
                Plain(stringResource(R.string.plan_item_paid) + " ")
                Link(paid) { row.recordId?.let(actions.onExpense) }
                if (expected != null && row.costLabel != paid) Plain(separator + expected)
            }
            else -> {
                Plain(stringResource(if (row.bought) R.string.plan_item_done else R.string.plan_item_to_buy))
                if (canRecord) {
                    Plain(separator)
                    Link(stringResource(R.string.plan_item_record)) { actions.onRecord(row) }
                }
            }
        }
    }
}

private const val PINNED_SAVE_MIN_HEIGHT = 360

@Composable
fun EventItemSheetContent(
    form: EventItemFormState,
    onTitleChange: (String) -> Unit,
    onCostChange: (String) -> Unit,
    onPriorityChange: (mustHave: Boolean) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    categories: ItemCategories = ItemCategories(),
    onCategoryChange: (String) -> Unit = {},
    currencyCode: String = "USD",
) {
    val dimens = ProExpenseTheme.dimensions

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        // Saving stays in view while the fields scroll, unless that would leave the fields no room.
        val pinned = maxHeight >= PINNED_SAVE_MIN_HEIGHT.dp
        val scroll = rememberScrollState()
        val scrolling = Modifier.verticalFadingEdge(scroll).verticalScroll(scroll)
        Column(
            modifier = Modifier.fillMaxWidth().then(if (pinned) Modifier else scrolling),
            verticalArrangement = Arrangement.spacedBy(dimens.space16),
        ) {
            Column(
                modifier = if (pinned) Modifier.weight(1f, fill = false).then(scrolling) else Modifier,
                verticalArrangement = Arrangement.spacedBy(dimens.space16),
            ) {
                ItemFields(
                    form = form,
                    onTitleChange = onTitleChange,
                    onCostChange = onCostChange,
                    onPriorityChange = onPriorityChange,
                    categories = categories,
                    onCategoryChange = onCategoryChange,
                    currencyCode = currencyCode,
                )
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
            if (form.itemId != null) {
                ItemEditActions(form.hasRecordedExpense, onDelete)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ItemFields(
    form: EventItemFormState,
    onTitleChange: (String) -> Unit,
    onCostChange: (String) -> Unit,
    onPriorityChange: (mustHave: Boolean) -> Unit,
    categories: ItemCategories,
    onCategoryChange: (String) -> Unit,
    currencyCode: String,
) {
    val dimens = ProExpenseTheme.dimensions
    EventFieldGroup(label = stringResource(R.string.plan_item_title_label)) {
        ItemTitleField(title = form.title, onTitleChange = onTitleChange)
    }
    EventFieldGroup(label = stringResource(R.string.plan_item_cost_label)) {
        EventBudgetField(
            rawValue = form.costRaw,
            isError = false,
            onValueChange = onCostChange,
            symbol = CurrencyCatalog.symbolFor(currencyCode),
            code = currencyCode,
        )
    }
    EventFieldGroup(label = stringResource(R.string.plan_item_priority_label)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(dimens.space8),
            verticalArrangement = Arrangement.spacedBy(dimens.space8),
        ) {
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
    EventFieldGroup(label = stringResource(R.string.plan_item_category_label)) {
        CategoryPicker(
            defaultCategories = categories.default,
            customCategories = categories.custom,
            selectedCategoryId = categories.resolve(form.categoryId),
            onCategorySelected = onCategoryChange,
            defaultSectionRows = DEFAULT_CATEGORY_ROWS,
            customSectionRows = CUSTOM_CATEGORY_ROWS,
        )
    }
}

@Composable
private fun ItemTitleField(
    title: String,
    onTitleChange: (String) -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val typography = ProExpenseTheme.typography
    val focus = rememberAutoFocusRequester()
    val shape = ProExpenseTheme.shapes.searchField
    var field by rememberEndCursorValue(title)
    BasicTextField(
        value = field,
        onValueChange = { input ->
            if (input.text.length <= MAX_ITEM_TITLE_CHARS) {
                field = input
                onTitleChange(input.text)
            }
        },
        modifier =
            Modifier
                .fillMaxWidth()
                .focusRequester(focus),
        textStyle = typography.body.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        singleLine = true,
        decorationBox = { inner ->
            // The box is drawn inside the field, so a tap anywhere in it starts typing.
            Row(
                modifier =
                    Modifier
                        .clip(shape)
                        .border(BorderStroke(1.dp, colors.lineStrong), shape)
                        .background(colors.surface)
                        .heightIn(min = ProExpenseTheme.dimensions.touchTargetMin)
                        .proOptionRowPadding(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    if (title.isEmpty()) {
                        Text(
                            text = stringResource(R.string.plan_item_title_placeholder),
                            style = typography.body,
                            color = colors.muted,
                        )
                    }
                    inner()
                }
                Text(
                    text = stringResource(R.string.plan_item_title_count, title.length, MAX_ITEM_TITLE_CHARS),
                    style = typography.caption,
                    color = colors.onSurfaceMuted,
                )
            }
        },
    )
}

@Composable
private fun ItemEditActions(
    hasRecordedExpense: Boolean,
    onDelete: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(dimens.space8),
    ) {
        if (hasRecordedExpense) {
            Text(
                text = stringResource(R.string.plan_item_recorded_stays),
                style = typography.caption,
                color = colors.onSurfaceMuted,
            )
        }
        ProTextAction(
            text = stringResource(R.string.plan_item_delete),
            onClick = onDelete,
            style = typography.bodySemiBold,
            color = colors.danger,
        )
    }
}

private const val MAX_ITEM_TITLE_CHARS = 40
private const val DEFAULT_CATEGORY_ROWS = 2
private const val CUSTOM_CATEGORY_ROWS = 1
private const val LARGE_TEXT_SCALE = 1.5f

val previewEventItems =
    EventItemsUi(
        mustHave =
            listOf(
                EventItemUi(
                    "1",
                    "Venue",
                    "$800",
                    bought = true,
                    paidLabel = "$790",
                    recordId = "r1",
                    hasRecordedExpense = true,
                ),
                EventItemUi("2", "Catering", "$850"),
            ),
        niceToHave = listOf(EventItemUi("4", "Flowers", "$200", mustHave = false)),
        mustPlannedLabel = "$1,650 planned",
        nicePlannedLabel = "$200 planned",
    )

@Preview(name = "Event items", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 560, showBackground = true)
@Composable
private fun EventItemsPreview() {
    ProExpenseTheme {
        Box(Modifier.padding(16.dp)) {
            EventItemsSection(previewEventItems, readOnly = false, onEdit = {}, onAdd = {})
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
                categories = previewItemCategories,
            )
        }
    }
}
