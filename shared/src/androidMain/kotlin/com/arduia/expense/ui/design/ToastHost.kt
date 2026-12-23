package com.arduia.expense.ui.design

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.rememberProReduceMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Shows [toast] above whatever is at the bottom of the screen (REQ-UI-5 R6–R10). [onDismiss] is called
 * once when its time ends, it is swiped away, another host's toast replaces it, or this host leaves the
 * screen; the caller then clears [toast]. The bar keeps its content until it has left.
 */
@Composable
fun ProToastHost(
    toast: ProToastData?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shared = LocalProToastCoordinator.current
    val coordinator = shared ?: remember { ProToastCoordinator() }
    val host = remember { Any() }
    val currentToast by rememberUpdatedState(toast)
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val hasTurn = coordinator.hasTurn(host)
    var shown by remember { mutableStateOf<ToastOnScreen?>(null) }
    if (toast != null && shown?.toast !== toast) shown = ToastOnScreen(toast)

    DisposableEffect(coordinator, toast) {
        if (toast != null) coordinator.take(host)
        onDispose { }
    }
    DisposableEffect(coordinator) {
        onDispose {
            if (coordinator.hasTurn(host)) {
                coordinator.release(host)
                // Leaving the screen, or the app locking, ends the toast (R11).
                if (currentToast != null) currentOnDismiss()
            }
        }
    }
    LaunchedEffect(hasTurn) {
        if (!coordinator.hasTurn(host) && currentToast != null) currentOnDismiss()
    }
    ToastTimer(toast, isHeld = { shown?.isHeld == true }, onTimeUp = { currentOnDismiss() })

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                .aboveFloor(coordinator),
        contentAlignment = Alignment.BottomCenter,
    ) {
        // Without the turn nothing is drawn, not even a toast on its way out: never two bars.
        if (hasTurn) {
            ToastBar(
                visible = toast != null,
                shown = shown,
                onDismiss = { currentOnDismiss() },
            )
        }
    }
}

/** Lifts the content above the bar at the bottom of the screen. Read while placing, so it never lags a frame. */
private fun Modifier.aboveFloor(coordinator: ProToastCoordinator): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        layout(placeable.width, placeable.height) {
            val bottom = (coordinates?.positionInRoot()?.y ?: 0f) + placeable.height
            // No lift when the bar is absent or behind the keyboard.
            val lift = coordinator.floorTop?.let { (bottom - it).coerceIn(0f, bottom) } ?: 0f
            placeable.place(0, -lift.roundToInt())
        }
    }

@Composable
private fun ToastTimer(
    toast: ProToastData?,
    isHeld: () -> Boolean,
    onTimeUp: () -> Unit,
) {
    val accessibility = LocalAccessibilityManager.current
    LaunchedEffect(toast) {
        if (toast == null) return@LaunchedEffect
        val hasAction = toast.action != null
        val base = toastMillis(toast.kind, hasAction)
        var left =
            accessibility?.calculateRecommendedTimeoutMillis(
                originalTimeoutMillis = base,
                containsIcons = true,
                containsText = true,
                containsControls = hasAction,
            ) ?: base
        while (left > 0) {
            delay(TICK_MILLIS)
            if (!isHeld()) left -= TICK_MILLIS
        }
        onTimeUp()
    }
}

@Composable
private fun ToastBar(
    visible: Boolean,
    shown: ToastOnScreen?,
    onDismiss: () -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    val motion = ProExpenseTheme.motion
    val reduceMotion = rememberProReduceMotion()
    val scope = rememberCoroutineScope()

    fun <T> spec(): FiniteAnimationSpec<T> = tween(motion.fadeDurationMillis, easing = motion.standardEasing)
    val enter = fadeIn(spec())
    val exit = fadeOut(spec())
    // Starts hidden, so the first toast rises in as well.
    val visibility = remember { MutableTransitionState(false) }.apply { targetState = visible }
    AnimatedVisibility(
        visibleState = visibility,
        enter = if (reduceMotion) enter else enter + slideInVertically(spec()) { it / 2 },
        exit = if (reduceMotion) exit else exit + slideOutVertically(spec()) { it / 2 },
    ) {
        if (shown != null) {
            ProToast(
                toast = shown.toast,
                onDismiss = onDismiss,
                modifier =
                    Modifier
                        .padding(horizontal = dimens.space20)
                        .padding(bottom = dimens.space16)
                        .offset { shown.offset.value.round() }
                        .pointerInput(shown) { detectHoldAndSwipe(shown, scope, onDismiss) },
            )
        }
    }
}

/** A toast with its touch state, so a new toast never inherits the hold or the drag of the one before. */
@Stable
private class ToastOnScreen(
    val toast: ProToastData,
) {
    var isHeld by mutableStateOf(false)
    val offset = Animatable(Offset.Zero, Offset.VectorConverter)
}

/** Touching stops the time; a drag sideways or down moves the bar and may put it away (R6, R9). */
private suspend fun PointerInputScope.detectHoldAndSwipe(
    shown: ToastOnScreen,
    scope: CoroutineScope,
    onDismiss: () -> Unit,
) {
    val fling = FLING_DP_PER_SECOND.dp.toPx()
    val downTravel = size.height + DOWN_GAP_DP.dp.toPx()
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val velocity = VelocityTracker()
        var total = Offset.Zero
        var dragging = false
        shown.isHeld = true
        try {
            var pressed = true
            while (pressed) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                pressed = change?.pressed == true
                if (change != null) velocity.addPosition(change.uptimeMillis, change.position + shown.offset.value)
                if (change != null && pressed) {
                    // The bar moves under the finger, so its own movement is added back.
                    total = change.position + shown.offset.value - down.position
                    dragging = dragging || (!change.isConsumed && total.getDistance() > viewConfiguration.touchSlop)
                    if (dragging) {
                        if (change.positionChange() != Offset.Zero) change.consume()
                        val target = total.alongOneAxis()
                        scope.launch { shown.offset.snapTo(target) }
                    }
                }
            }
        } finally {
            shown.isHeld = false
        }
        if (dragging) {
            val speed = velocity.calculateVelocity()
            if (ToastDrag(total.x, total.y, speed.x, speed.y).putsAway(size.width.toFloat(), downTravel, fling)) {
                onDismiss()
            } else {
                scope.launch { shown.offset.animateTo(Offset.Zero) }
            }
        }
    }
}

/** Sideways or down, never up. */
private fun Offset.alongOneAxis(): Offset = if (abs(x) > abs(y)) Offset(x, 0f) else Offset(0f, y.coerceAtLeast(0f))

private const val TICK_MILLIS = 50L
private const val FLING_DP_PER_SECOND = 600
private const val DOWN_GAP_DP = 16

@Preview(name = "ProToastHost — above a pinned bar", widthDp = 427, heightDp = 240, showBackground = true)
@Composable
private fun ProToastHostPreview() {
    ProExpenseTheme {
        Box(Modifier.fillMaxSize()) {
            HomeBottomNav(HomeNavTab.Home, {}, {}, Modifier.align(Alignment.BottomCenter))
            ProToastHost(
                toast = remember { ProToastData(ProToastKind.Done, "Expense saved", "$12.40", "Food") },
                onDismiss = {},
            )
        }
    }
}
