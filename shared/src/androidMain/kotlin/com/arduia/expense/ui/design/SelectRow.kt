package com.arduia.expense.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.CategoryColorPair
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

private const val DASH_PX = 8f

fun selectRowTag(id: String): String = "select-row-$id"

fun selectRowToggleTag(id: String): String = "select-row-toggle-$id"

fun selectRowHandleTag(id: String): String = "select-row-handle-$id"

/** What one [ProSelectRow] shows. [state] is read out with the row; [toggleLabel] names the check or plus. */
@Immutable
data class ProSelectRowModel(
    val id: String,
    val title: String,
    val line: String,
    val glyph: ProGlyph,
    val selected: Boolean,
    val state: String,
    val toggleLabel: String,
    val toggleEnabled: Boolean = true,
    val actionLabel: String? = null,
)

/** Spoken names of the actions that move a row without dragging. */
@Immutable
data class ProReorderLabels(
    val up: String,
    val down: String,
    val top: String,
)

/** Where a row sits in its reorderable group, and what moving it does. */
@Stable
class ProSelectRowOrder(
    val state: ReorderState,
    val index: Int,
    val count: Int,
    val labels: ProReorderLabels,
    val onMove: (from: Int, to: Int) -> Unit,
    val onFinished: (committed: Boolean) -> Unit,
) {
    internal fun moveTo(target: Int): Boolean {
        onMove(index, target)
        onFinished(true)
        return true
    }
}

/**
 * A row that is on or off and can be sorted: check or plus first, badge, title with one line, an
 * optional text action, and the drag handle last. Holding the row drags it too.
 */
@Composable
fun ProSelectRow(
    model: ProSelectRowModel,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    showDivider: Boolean = true,
    order: ProSelectRowOrder? = null,
    onAction: () -> Unit = {},
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val dragging = order != null && order.state.draggingIndex == order.index
    Row(
        modifier =
            modifier
                .testTag(selectRowTag(model.id))
                .fillMaxWidth()
                .then(if (order != null) Modifier.reorderItem(order.state, order.index) else Modifier)
                .then(if (dragging) Modifier.liftedRow() else Modifier)
                .drawBehind {
                    if (showDivider && !dragging) {
                        val stroke = 1.dp.toPx()
                        val y = size.height - stroke / 2f
                        drawLine(colors.lineSoft, Offset(0f, y), Offset(size.width, y), stroke)
                    }
                }.then(if (order != null) Modifier.reorderBy(order, longPress = true) else Modifier)
                .semantics(mergeDescendants = true) {
                    stateDescription = model.state
                    if (order != null) customActions = order.moveActions()
                }.height(IntrinsicSize.Min)
                .padding(vertical = dimens.space4)
                .padding(start = dimens.space4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProSelectToggle(model, onToggle)
        LogCategoryBadge(
            categoryId = "",
            overrideGlyph = model.glyph,
            overrideColors = CategoryColorPair(accent = colors.primaryText, tint = colors.primaryTint),
            iconSize = dimens.duoIcon.takeIf { model.glyph is ProDuoGlyph },
        )
        Column(modifier = Modifier.weight(1f).padding(start = dimens.space12).padding(vertical = dimens.space4)) {
            Text(text = model.title, style = typography.bodyMedium, color = colors.onSurface)
            Text(text = model.line, style = typography.caption, color = colors.onSurfaceMuted)
        }
        if (model.actionLabel != null) {
            ProTextAction(text = model.actionLabel, onClick = onAction, color = colors.primaryText)
        }
        if (order != null) {
            ProDragHandle(Modifier.testTag(selectRowHandleTag(model.id)).fillMaxHeight().reorderBy(order))
        } else {
            Box(Modifier.width(dimens.space16))
        }
    }
}

@Composable
private fun Modifier.liftedRow(): Modifier {
    val shape = ProExpenseTheme.shapes.tile
    return proCardShadow(shape)
        .clip(shape)
        .background(ProExpenseTheme.colors.surface)
        .border(1.dp, ProExpenseTheme.colors.primary, shape)
}

@Composable
private fun Modifier.reorderBy(
    order: ProSelectRowOrder,
    longPress: Boolean = false,
): Modifier = reorderGesture(order.state, order.index, order.count, order.onMove, order.onFinished, longPress)

private fun ProSelectRowOrder.moveActions(): List<CustomAccessibilityAction> =
    buildList {
        if (index > 0) {
            add(CustomAccessibilityAction(labels.up) { moveTo(index - 1) })
            add(CustomAccessibilityAction(labels.top) { moveTo(0) })
        }
        if (index < count - 1) add(CustomAccessibilityAction(labels.down) { moveTo(index + 1) })
    }

@Composable
private fun ProSelectToggle(
    model: ProSelectRowModel,
    onToggle: () -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    Box(
        modifier =
            Modifier
                .testTag(selectRowToggleTag(model.id))
                .size(dimens.touchTargetMin)
                .clip(CircleShape)
                .proCircularRippleClickable(onClick = onToggle, enabled = model.toggleEnabled, role = Role.Switch)
                .semantics { contentDescription = model.toggleLabel }
                .alpha(if (model.toggleEnabled) 1f else ProExpenseTheme.motion.disabledOpacity),
        contentAlignment = Alignment.Center,
    ) {
        SelectIndicator(model.selected)
    }
}

@Composable
private fun SelectIndicator(selected: Boolean) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Box(
        modifier =
            Modifier.size(dimens.selectIndicator).then(
                if (selected) {
                    Modifier.clip(CircleShape).background(colors.primary)
                } else {
                    Modifier.drawBehind {
                        val stroke = 1.5.dp.toPx()
                        val dashes = PathEffect.dashPathEffect(floatArrayOf(DASH_PX, DASH_PX))
                        drawCircle(
                            color = colors.muted,
                            radius = (size.minDimension - stroke) / 2f,
                            style = Stroke(width = stroke, pathEffect = dashes),
                        )
                    }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        ProIcon(
            glyph = if (selected) ProIconGlyph.Check else ProIconGlyph.Plus,
            contentDescription = null,
            tint = if (selected) colors.onPrimary else colors.onSurfaceMuted,
            size = dimens.iconInline,
        )
    }
}

@Composable
internal fun SelectRowSample() {
    val labels = ProReorderLabels("Move up", "Move down", "Move to top")
    val state = rememberReorderState()
    val on = ProSelectRowModel("qa", "Quick access", "Reports, Loans", ProIconGlyph.More, true, "On Home", "Hide")
    val rows = listOf(on.copy(actionLabel = "Edit"), on.copy(id = "bills", title = "Bills", toggleEnabled = false))
    ProCard(padding = 0.dp) {
        Column {
            rows.forEachIndexed { index, row ->
                ProSelectRow(row, onToggle = {}, order = ProSelectRowOrder(state, index, 2, labels, { _, _ -> }, {}))
            }
            ProSelectRow(on.copy(id = "off", title = "This week", selected = false), onToggle = {}, showDivider = false)
        }
    }
}

@Preview(name = "Select rows", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun ProSelectRowPreview() {
    ProExpenseTheme { Box(Modifier.padding(16.dp)) { SelectRowSample() } }
}
