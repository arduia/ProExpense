package com.arduia.expense.ui.design

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlin.math.roundToInt

/** Where a swipe row rests: closed, or with its start (swiped right) or end (swiped left) actions shown. */
enum class ProSwipeRowValue { Closed, StartRevealed, EndRevealed }

enum class ProSwipeActionTone { Primary, Neutral, Danger, Warning }

/** One action a swipe reveals; it is also the row's TalkBack custom action. */
class ProSwipeAction(
    val label: String,
    val glyph: ProIconGlyph,
    val tone: ProSwipeActionTone,
    val onClick: () -> Unit,
)

/** Shared by every swipe row of one screen so only one row is open at a time (REQ-PRD-1 R3a). */
@Stable
class ProSwipeGroupState(
    initialOpenKey: Any? = null,
    initialOpenValue: ProSwipeRowValue = ProSwipeRowValue.Closed,
) {
    var openKey: Any? by mutableStateOf(initialOpenKey)
        private set
    internal var openValue: ProSwipeRowValue by mutableStateOf(initialOpenValue)
        private set

    val isAnyOpen: Boolean get() = openKey != null

    fun closeAll() {
        openKey = null
    }

    internal fun markOpen(
        key: Any,
        value: ProSwipeRowValue,
    ) {
        openKey = key
        openValue = value
    }

    internal fun markClosed(key: Any) {
        if (openKey == key) openKey = null
    }
}

@Composable
fun rememberProSwipeGroupState(): ProSwipeGroupState = remember { ProSwipeGroupState() }

/**
 * A row whose horizontal swipe only reveals actions: swiping right shows [startActions], left shows
 * [endActions]. Nothing runs until an action is tapped; a short drag snaps back, back closes an open
 * row, and every action is also a TalkBack custom action.
 */
@Composable
fun ProSwipeActionsRow(
    key: Any,
    group: ProSwipeGroupState,
    modifier: Modifier = Modifier,
    startActions: List<ProSwipeAction> = emptyList(),
    endActions: List<ProSwipeAction> = emptyList(),
    content: @Composable () -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    val density = LocalDensity.current
    val startWidth = swipeSideWidth(startActions.size, dimens.swipeActionWidth, dimens.swipeActionSingleWidth)
    val endWidth = swipeSideWidth(endActions.size, dimens.swipeActionWidth, dimens.swipeActionSingleWidth)
    val startPx = with(density) { startWidth.toPx() }
    val endPx = with(density) { endWidth.toPx() }

    val state =
        remember(key) {
            AnchoredDraggableState(
                initialValue = if (group.openKey == key) group.openValue else ProSwipeRowValue.Closed,
            )
        }
    val anchors =
        remember(startPx, endPx) {
            DraggableAnchors {
                ProSwipeRowValue.Closed at 0f
                if (startPx > 0f) ProSwipeRowValue.StartRevealed at startPx
                if (endPx > 0f) ProSwipeRowValue.EndRevealed at -endPx
            }
        }
    SideEffect { state.updateAnchors(anchors) }

    LaunchedEffect(state, key) {
        // Reflect the settled position in the group so other rows close and back knows to close this one.
        snapshotFlow { state.settledValue }.collect { settled ->
            if (settled == ProSwipeRowValue.Closed) group.markClosed(key) else group.markOpen(key, settled)
        }
    }
    LaunchedEffect(group.openKey) {
        if (group.openKey != key && state.settledValue != ProSwipeRowValue.Closed) {
            state.animateTo(ProSwipeRowValue.Closed)
        }
    }
    BackHandler(enabled = group.openKey == key) { group.closeAll() }

    val allActions = startActions + endActions
    val offsetPx = state.offset.takeUnless { it.isNaN() } ?: 0f

    Box(modifier = modifier.fillMaxWidth()) {
        if (offsetPx > 0f && startActions.isNotEmpty()) {
            SwipeActionStrip(
                actions = startActions,
                width = startWidth,
                onAction = { action -> runAndClose(action, group) },
                modifier = Modifier.matchParentSize(),
                alignment = Alignment.CenterStart,
            )
        }
        if (offsetPx < 0f && endActions.isNotEmpty()) {
            SwipeActionStrip(
                actions = endActions,
                width = endWidth,
                onAction = { action -> runAndClose(action, group) },
                modifier = Modifier.matchParentSize(),
                alignment = Alignment.CenterEnd,
            )
        }
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .offset { IntOffset((state.offset.takeUnless { it.isNaN() } ?: 0f).roundToInt(), 0) }
                    .background(ProExpenseTheme.colors.surface)
                    .anchoredDraggable(
                        state = state,
                        orientation = Orientation.Horizontal,
                        enabled = allActions.isNotEmpty(),
                        flingBehavior =
                            AnchoredDraggableDefaults.flingBehavior(
                                state = state,
                                positionalThreshold = { distance -> distance * SWIPE_POSITIONAL_THRESHOLD },
                            ),
                    ).semantics {
                        if (allActions.isNotEmpty()) {
                            customActions =
                                allActions.map { action ->
                                    CustomAccessibilityAction(action.label) {
                                        action.onClick()
                                        true
                                    }
                                }
                        }
                    },
        ) {
            content()
        }
    }
}

private const val SWIPE_POSITIONAL_THRESHOLD = 0.5f

private fun runAndClose(
    action: ProSwipeAction,
    group: ProSwipeGroupState,
) {
    group.closeAll()
    action.onClick()
}

internal fun swipeSideWidth(
    count: Int,
    perAction: Dp,
    single: Dp,
): Dp =
    when (count) {
        0 -> 0.dp
        1 -> single
        else -> perAction * count
    }

@Composable
private fun SwipeActionStrip(
    actions: List<ProSwipeAction>,
    width: Dp,
    onAction: (ProSwipeAction) -> Unit,
    modifier: Modifier,
    alignment: Alignment,
) {
    Box(modifier = modifier, contentAlignment = alignment) {
        Row(modifier = Modifier.width(width).fillMaxHeight()) {
            actions.forEach { action ->
                SwipeActionCell(
                    action = action,
                    onClick = { onAction(action) },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }
    }
}

@Composable
private fun SwipeActionCell(
    action: ProSwipeAction,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    val (background, foreground) = swipeToneColors(action.tone)
    Column(
        modifier =
            modifier
                .background(background)
                .proRippleClickable(onClick = onClick, role = Role.Button)
                .padding(horizontal = dimens.space4, vertical = dimens.space8)
                .testTag("swipe_action_${action.label}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(dimens.space4, Alignment.CenterVertically),
    ) {
        ProIcon(glyph = action.glyph, contentDescription = null, tint = foreground)
        Text(
            text = action.label,
            style = ProExpenseTheme.typography.captionMedium,
            color = foreground,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun swipeToneColors(tone: ProSwipeActionTone): Pair<Color, Color> {
    val colors = ProExpenseTheme.colors
    return when (tone) {
        ProSwipeActionTone.Primary -> colors.primary to colors.onPrimary
        ProSwipeActionTone.Neutral -> colors.primaryTint to colors.primary
        ProSwipeActionTone.Danger -> colors.danger to colors.onPrimary
        ProSwipeActionTone.Warning -> colors.warningTint to colors.warning
    }
}

@Composable
private fun SwipePreviewRow(
    group: ProSwipeGroupState,
    key: String,
) {
    ProSwipeActionsRow(
        key = key,
        group = group,
        startActions = listOf(ProSwipeAction("Log again", ProIconGlyph.Repeat, ProSwipeActionTone.Primary) {}),
        endActions =
            listOf(
                ProSwipeAction("Edit", ProIconGlyph.Edit, ProSwipeActionTone.Neutral) {},
                ProSwipeAction("Delete", ProIconGlyph.Trash, ProSwipeActionTone.Danger) {},
            ),
    ) {
        TransactionRow(categoryId = "food", note = "Lunch with Sam", meta = "Food · 12:30 PM", amount = "-$12.00")
    }
}

@Preview(name = "Swipe row — closed", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun SwipeRowClosedPreview() {
    ProExpenseTheme { SwipePreviewRow(ProSwipeGroupState(), "a") }
}

@Preview(name = "Swipe row — start revealed", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun SwipeRowStartPreview() {
    ProExpenseTheme { SwipePreviewRow(ProSwipeGroupState("a", ProSwipeRowValue.StartRevealed), "a") }
}

@Preview(name = "Swipe row — end revealed", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun SwipeRowEndPreview() {
    ProExpenseTheme { SwipePreviewRow(ProSwipeGroupState("a", ProSwipeRowValue.EndRevealed), "a") }
}
