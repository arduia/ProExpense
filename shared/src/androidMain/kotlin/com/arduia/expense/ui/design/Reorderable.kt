package com.arduia.expense.ui.design

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.zIndex
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.rememberProReduceMotion

private const val LIFT_SCALE = 1.02f

/** Vertical drag-to-reorder for a column of equal-height rows; the caller owns the list. */
@Stable
class ReorderState {
    var draggingIndex by mutableStateOf<Int?>(null)
        private set
    private var dragOffsetY by mutableFloatStateOf(0f)
    private var rowHeightPx by mutableFloatStateOf(0f)

    val isDragging: Boolean get() = draggingIndex != null

    internal fun offsetFor(index: Int): Float = if (index == draggingIndex) dragOffsetY else 0f

    internal fun onRowMeasured(heightPx: Int) {
        if (heightPx > 0) rowHeightPx = heightPx.toFloat()
    }

    internal fun start(index: Int) {
        draggingIndex = index
        dragOffsetY = 0f
    }

    internal fun drag(
        deltaY: Float,
        lastIndex: Int,
        onMove: (from: Int, to: Int) -> Unit,
    ) {
        val from = draggingIndex ?: return
        val height = rowHeightPx
        dragOffsetY += deltaY
        if (height <= 0f) return
        if (dragOffsetY > height / 2f && from < lastIndex) {
            onMove(from, from + 1)
            draggingIndex = from + 1
            dragOffsetY -= height
        } else if (dragOffsetY < -height / 2f && from > 0) {
            onMove(from, from - 1)
            draggingIndex = from - 1
            dragOffsetY += height
        }
    }

    internal fun stop() {
        draggingIndex = null
        dragOffsetY = 0f
    }
}

@Composable
fun rememberReorderState(): ReorderState = remember { ReorderState() }

/**
 * Lifts the dragged row (translate, scale, above its neighbours); apply to each row, keyed by item
 * so the row keeps its identity while the list reorders under the finger.
 */
@Composable
fun Modifier.reorderItem(
    state: ReorderState,
    index: Int,
): Modifier {
    val dragging = state.draggingIndex == index
    val scale = if (dragging && !rememberProReduceMotion()) LIFT_SCALE else 1f
    return this
        .zIndex(if (dragging) 1f else 0f)
        .onSizeChanged { state.onRowMeasured(it.height) }
        .graphicsLayer {
            translationY = state.offsetFor(index)
            scaleX = scale
            scaleY = scale
        }
}

/**
 * Starts a drag from this element: at once for a handle, after a long press for a whole row.
 * [onFinished] reports whether the drop was committed (false = the gesture was cancelled).
 */
@Composable
fun Modifier.reorderGesture(
    state: ReorderState,
    index: Int,
    count: Int,
    onMove: (from: Int, to: Int) -> Unit,
    onFinished: (committed: Boolean) -> Unit,
    longPress: Boolean = false,
): Modifier {
    val haptics = LocalHapticFeedback.current
    val latestIndex by rememberUpdatedState(index)
    val latestCount by rememberUpdatedState(count)
    val latestMove by rememberUpdatedState(onMove)
    val latestFinished by rememberUpdatedState(onFinished)
    val begin = {
        state.start(latestIndex)
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    val end = { committed: Boolean ->
        if (state.isDragging) {
            state.stop()
            if (committed) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            latestFinished(committed)
        }
    }
    return pointerInput(longPress) {
        if (longPress) {
            detectDragGesturesAfterLongPress(
                onDragStart = { begin() },
                onDragEnd = { end(true) },
                onDragCancel = { end(false) },
                onDrag = { change, drag ->
                    change.consume()
                    state.drag(drag.y, latestCount - 1) { from, to -> latestMove(from, to) }
                },
            )
        } else {
            detectDragGestures(
                onDragStart = { begin() },
                onDragEnd = { end(true) },
                onDragCancel = { end(false) },
                onDrag = { change, drag ->
                    change.consume()
                    state.drag(drag.y, latestCount - 1) { from, to -> latestMove(from, to) }
                },
            )
        }
    }
}

/**
 * The grip a sortable row drags from; pass [reorderGesture] in [modifier]. Decorative for
 * TalkBack: rows offer Move up / Move down actions instead (PC14).
 */
@Composable
fun ProDragHandle(modifier: Modifier = Modifier) {
    val dimens = ProExpenseTheme.dimensions
    Box(
        modifier = modifier.width(dimens.reorderHandleWidth).heightIn(min = dimens.touchTargetMin),
        contentAlignment = Alignment.Center,
    ) {
        ProIcon(
            glyph = ProIconGlyph.DragHandle,
            contentDescription = null,
            tint = ProExpenseTheme.colors.onSurfaceMuted,
            size = dimens.quickAccessRowGlyph,
        )
    }
}
