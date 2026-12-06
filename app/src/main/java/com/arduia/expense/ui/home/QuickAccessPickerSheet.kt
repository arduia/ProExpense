package com.arduia.expense.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arduia.expense.R
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProSectionHeader
import com.arduia.expense.ui.design.ProSectionHeaderCount
import com.arduia.expense.ui.design.ReorderState
import com.arduia.expense.ui.design.proCardShadow
import com.arduia.expense.ui.design.proCircularRippleClickable
import com.arduia.expense.ui.design.rememberReorderState
import com.arduia.expense.ui.design.reorderGesture
import com.arduia.expense.ui.design.reorderItem
import com.arduia.expense.ui.design.verticalFadingEdge
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

fun reorderHandleTag(tile: QuickAccessTileType): String = "quick-access-handle-${tile.name}"

fun quickAccessRowTag(tile: QuickAccessTileType): String = "quick-access-row-${tile.name}"

fun quickAccessToggleTag(tile: QuickAccessTileType): String = "quick-access-toggle-${tile.name}"

// Widens the scroll viewport past the sheet padding so a lifted row's shadow and scale are not clipped.
private fun Modifier.widenBy(gutter: Dp): Modifier =
    layout { measurable, constraints ->
        val extra = (gutter * 2).roundToPx()
        val placeable =
            measurable.measure(
                constraints.copy(minWidth = constraints.maxWidth + extra, maxWidth = constraints.maxWidth + extra),
            )
        layout(constraints.maxWidth, placeable.height) { placeable.place(-gutter.roundToPx(), 0) }
    }

@Immutable
private class RowActions(
    val onToggle: (QuickAccessTileType) -> Unit,
    val onReorder: (from: Int, to: Int) -> Unit,
    val onReorderFinished: (committed: Boolean) -> Unit,
)

@Composable
fun QuickAccessPickerSheetContent(
    // Order carries both visibility (present = visible) and display order; the missing tiles are
    // the available ones, listed below in their enum declaration order.
    order: List<QuickAccessTileType>,
    onToggle: (QuickAccessTileType) -> Unit,
    onReorder: (from: Int, to: Int) -> Unit,
    onReorderFinished: (committed: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val reorderState = rememberReorderState()
    val actions =
        remember(onToggle, onReorder, onReorderFinished) {
            RowActions(onToggle, onReorder, onReorderFinished)
        }
    val available = QuickAccessOrder.hidden(order)

    val scrollState = rememberScrollState()
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .widenBy(dimens.space12)
                .verticalFadingEdge(scrollState)
                .verticalScroll(scrollState, enabled = !reorderState.isDragging)
                .padding(horizontal = dimens.space12, vertical = dimens.space4),
        verticalArrangement = Arrangement.spacedBy(dimens.space8),
    ) {
        Text(
            text = stringResource(R.string.quick_access_customize_hint),
            style = typography.caption,
            color = colors.onSurfaceMuted,
            modifier = Modifier.padding(bottom = dimens.space4),
        )
        ProSectionHeader(
            label = stringResource(R.string.quick_access_on_home),
            trailing = {
                ProSectionHeaderCount(
                    stringResource(R.string.quick_access_count, order.size, QuickAccessTileType.entries.size),
                )
            },
        )
        order.forEachIndexed { index, tile ->
            key(tile) {
                VisibleRow(
                    tile = tile,
                    position = RowPosition(index, order.size),
                    reorderState = reorderState,
                    actions = actions,
                )
            }
        }
        ProSectionHeader(
            label = stringResource(R.string.quick_access_available),
            modifier = Modifier.padding(top = dimens.space8),
        )
        if (available.isEmpty()) {
            AllOnHomeNote()
        }
        available.forEach { tile -> key(tile) { AvailableRow(tile = tile, onToggle = { actions.onToggle(tile) }) } }
    }
}

@Composable
private fun AllOnHomeNote() {
    Text(
        text = stringResource(R.string.quick_access_all_on_home),
        style = ProExpenseTheme.typography.caption,
        color = ProExpenseTheme.colors.onSurfaceMuted,
        modifier = Modifier.padding(vertical = ProExpenseTheme.dimensions.space10),
    )
}

@Immutable
private class RowPosition(
    val index: Int,
    val count: Int,
)

@Composable
private fun VisibleRow(
    tile: QuickAccessTileType,
    position: RowPosition,
    reorderState: ReorderState,
    actions: RowActions,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.card
    val (icon, labelRes) = remember(tile) { tileIconAndLabel(tile) }
    val label = stringResource(labelRes)
    val onlyOne = position.count == 1
    val dragging = reorderState.draggingIndex == position.index
    val index = position.index
    val reorder: (Int) -> Unit = { to ->
        actions.onReorder(index, to)
        actions.onReorderFinished(true)
    }
    val moveUp = stringResource(R.string.quick_access_move_up)
    val moveDown = stringResource(R.string.quick_access_move_down)
    val moveTop = stringResource(R.string.quick_access_move_top)
    val positionText = stringResource(R.string.quick_access_position, label, index + 1, position.count)
    val stateOn = stringResource(R.string.quick_access_state_on)

    Row(
        modifier =
            Modifier
                .testTag(quickAccessRowTag(tile))
                .fillMaxWidth()
                .reorderItem(reorderState, index)
                .then(if (dragging) Modifier.proCardShadow(shape) else Modifier)
                .clip(shape)
                .border(BorderStroke(1.dp, if (dragging) colors.primary else colors.line), shape)
                .background(colors.surface)
                .alpha(if (onlyOne) 1f - ProExpenseTheme.motion.disabledOpacity / 2f else 1f)
                .reorderGesture(
                    state = reorderState,
                    index = index,
                    count = position.count,
                    onMove = actions.onReorder,
                    onFinished = actions.onReorderFinished,
                    longPress = true,
                ).semantics(mergeDescendants = true) {
                    stateDescription = "$stateOn, $positionText"
                    customActions =
                        buildList {
                            if (index > 0) {
                                add(CustomAccessibilityAction(moveUp) { reorder(index - 1).let { true } })
                                add(CustomAccessibilityAction(moveTop) { reorder(0).let { true } })
                            }
                            if (index < position.count - 1) {
                                add(CustomAccessibilityAction(moveDown) { reorder(index + 1).let { true } })
                            }
                        }
                }.height(IntrinsicSize.Min)
                .heightIn(min = dimens.quickAccessRowMinHeight),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .testTag(reorderHandleTag(tile))
                    .width(dimens.reorderHandleWidth)
                    .fillMaxHeight()
                    .reorderGesture(
                        state = reorderState,
                        index = index,
                        count = position.count,
                        onMove = actions.onReorder,
                        onFinished = actions.onReorderFinished,
                    ),
            contentAlignment = Alignment.Center,
        ) {
            ProIcon(
                glyph = ProIconGlyph.DragHandle,
                contentDescription = null,
                tint = colors.onSurfaceMuted,
                size = dimens.quickAccessRowGlyph,
            )
        }
        TileBadge(tile = tile, glyph = icon)
        Column(
            modifier = Modifier.weight(1f).padding(horizontal = dimens.space12, vertical = dimens.space8),
        ) {
            Text(text = label, style = typography.bodyMedium, color = colors.onSurface)
            if (onlyOne) {
                Text(
                    text = stringResource(R.string.quick_access_keep_one),
                    style = typography.caption,
                    color = colors.onSurfaceMuted,
                )
            }
        }
        SelectControl(
            tile = tile,
            label = label,
            selected = true,
            enabled = !onlyOne,
            onClick = { actions.onToggle(tile) },
        )
        Box(Modifier.width(dimens.space4))
    }
}

@Composable
private fun AvailableRow(
    tile: QuickAccessTileType,
    onToggle: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val shape = ProExpenseTheme.shapes.card
    val (icon, labelRes) = remember(tile) { tileIconAndLabel(tile) }
    val stateOff = stringResource(R.string.quick_access_state_off)

    Row(
        modifier =
            Modifier
                .testTag(quickAccessRowTag(tile))
                .fillMaxWidth()
                .clip(shape)
                .border(BorderStroke(1.dp, colors.line), shape)
                .background(colors.surface)
                .semantics(mergeDescendants = true) { stateDescription = stateOff }
                .heightIn(min = dimens.quickAccessRowMinHeight),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(dimens.space12))
        TileBadge(tile = tile, glyph = icon)
        Text(
            text = stringResource(labelRes),
            style = ProExpenseTheme.typography.bodyMedium,
            color = colors.onSurface,
            modifier = Modifier.weight(1f).padding(horizontal = dimens.space12, vertical = dimens.space8),
        )
        SelectControl(
            tile = tile,
            label = stringResource(labelRes),
            selected = false,
            onClick = onToggle,
        )
        Box(Modifier.width(dimens.space4))
    }
}

@Composable
private fun TileBadge(
    tile: QuickAccessTileType,
    glyph: ProIconGlyph,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val isGoals = tile == QuickAccessTileType.Events
    Box(
        modifier =
            Modifier
                .size(dimens.quickAccessRowBadge)
                .clip(CircleShape)
                .background(if (isGoals) colors.highlightTint else colors.primaryTint),
        contentAlignment = Alignment.Center,
    ) {
        ProIcon(
            glyph = glyph,
            contentDescription = null,
            tint = if (isGoals) colors.highlightDeep else colors.onPrimaryTint,
            size = dimens.quickAccessRowGlyph,
        )
    }
}

@Composable
private fun SelectControl(
    tile: QuickAccessTileType,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val dimens = ProExpenseTheme.dimensions
    val description =
        stringResource(if (selected) R.string.quick_access_hide_action else R.string.quick_access_add_action, label)
    Box(
        modifier =
            Modifier
                .testTag(quickAccessToggleTag(tile))
                .size(dimens.touchTargetMin)
                .clip(CircleShape)
                .proCircularRippleClickable(onClick = onClick, enabled = enabled, role = Role.Switch)
                .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        SelectIndicator(selected = selected)
    }
}

@Composable
private fun SelectIndicator(selected: Boolean) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val primary = colors.primary
    Box(
        modifier =
            Modifier
                .size(dimens.selectIndicator)
                .then(
                    if (selected) {
                        Modifier.clip(CircleShape).background(primary)
                    } else {
                        Modifier.drawBehind {
                            val stroke = 1.5.dp.toPx()
                            drawCircle(
                                color = primary,
                                radius = (size.minDimension - stroke) / 2f,
                                style =
                                    Stroke(
                                        width = stroke,
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(DASH_PX, DASH_PX)),
                                    ),
                            )
                        }
                    },
                ),
        contentAlignment = Alignment.Center,
    ) {
        ProIcon(
            glyph = if (selected) ProIconGlyph.Check else ProIconGlyph.Plus,
            contentDescription = null,
            tint = if (selected) colors.onPrimary else primary,
            size = dimens.iconInline,
        )
    }
}

private const val DASH_PX = 8f

private fun tileIconAndLabel(tile: QuickAccessTileType): Pair<ProIconGlyph, Int> =
    when (tile) {
        QuickAccessTileType.Reports -> ProIconGlyph.FeatReports to R.string.quick_access_reports
        QuickAccessTileType.Debt -> ProIconGlyph.FeatDebt to R.string.quick_access_debt
        QuickAccessTileType.Split -> ProIconGlyph.FeatSplit to R.string.quick_access_split
        QuickAccessTileType.Events -> ProIconGlyph.FeatEvents to R.string.quick_access_events
    }

@Composable
private fun QuickAccessSheetPreviewHost(order: List<QuickAccessTileType>) {
    ProExpenseTheme {
        ProBottomSheetHost(
            visible = true,
            title = stringResource(R.string.quick_access_customize_title),
            onClose = {},
        ) {
            QuickAccessPickerSheetContent(
                order = order,
                onToggle = {},
                onReorder = { _, _ -> },
                onReorderFinished = {},
            )
        }
    }
}

@Preview(
    name = "Quick access — customize sheet",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun QuickAccessPickerSheetPreview() {
    QuickAccessSheetPreviewHost(
        listOf(QuickAccessTileType.Split, QuickAccessTileType.Reports, QuickAccessTileType.Events),
    )
}

@Preview(
    name = "Quick access — one shortcut left",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun QuickAccessPickerSheetOneLeftPreview() {
    QuickAccessSheetPreviewHost(listOf(QuickAccessTileType.Reports))
}

@Preview(
    name = "Quick access — all on Home",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun QuickAccessPickerSheetAllOnHomePreview() {
    QuickAccessSheetPreviewHost(QuickAccessTileType.entries)
}
