package com.arduia.expense.ui.design

import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerInputChange
import kotlin.math.abs

// A finger resting this long shows the day before anything is selected (REQ-HOME-5 R8, R11).
private const val REST_MILLIS = 120L

internal class WeekSlideDays(
    val isSelectable: (Int) -> Boolean,
    val isRtl: Boolean,
    /** The day described when the finger lands, so reaching it again gives no tick. */
    val shown: Int,
)

internal class WeekSlideCallbacks(
    val onTick: () -> Unit,
    val onLongPress: () -> Unit,
    val onActive: (index: Int?, isHeld: Boolean) -> Unit,
    val onSelect: (Int) -> Unit,
    val onHold: ((Int) -> Unit)?,
)

/** One touch on the chart, from the finger landing to the gesture being lifted, held or given to the page. */
internal suspend fun AwaitPointerEventScope.readWeekSlide(
    days: WeekSlideDays,
    callbacks: WeekSlideCallbacks,
) {
    val down = awaitFirstDown(requireUnconsumed = false)
    val slide = WeekSlide(down, days, callbacks, TouchArea(size.width, viewConfiguration.touchSlop))
    var finished = false
    while (!finished) {
        val deadline = slide.deadline(viewConfiguration.longPressTimeoutMillis)
        val event: PointerEvent? =
            if (deadline == null) {
                awaitPointerEvent()
            } else {
                withTimeoutOrNull((deadline - slide.now).coerceAtLeast(1L)) { awaitPointerEvent() }
            }
        finished =
            if (event != null) {
                slide.onChange(event.changes.firstOrNull { it.id == down.id })
            } else {
                slide.onWaited(deadline ?: slide.now)
            }
    }
    if (slide.held) swallowUntilLifted()
}

private suspend fun AwaitPointerEventScope.swallowUntilLifted() {
    do {
        val rest = awaitPointerEvent()
        rest.changes.forEach { it.consume() }
    } while (rest.changes.any { it.pressed })
}

private class TouchArea(
    val width: Int,
    val slop: Float,
)

private class WeekSlide(
    private val down: PointerInputChange,
    private val days: WeekSlideDays,
    private val callbacks: WeekSlideCallbacks,
    private val area: TouchArea,
) {
    var now = down.uptimeMillis
        private set
    var held = false
        private set
    private var day = dayAt(down.position.x)
    private var announced = days.shown
    private var sliding = false
    private var resting = false

    /** When the finger has stayed long enough for the next step; null while only movement matters. */
    fun deadline(holdMillis: Long): Long? =
        when {
            sliding || day == null -> null
            !resting -> down.uptimeMillis + REST_MILLIS
            callbacks.onHold != null -> down.uptimeMillis + holdMillis
            else -> null
        }

    /** The finger stayed still until [time]: first the day is shown, then it is held. True when done. */
    fun onWaited(time: Long): Boolean {
        now = time
        day?.let { if (resting) hold(it) else rest(it) }
        return held
    }

    private fun rest(rested: Int) {
        resting = true
        moveTo(rested)
        callbacks.onActive(rested, true)
    }

    private fun hold(rested: Int) {
        held = true
        callbacks.onLongPress()
        callbacks.onActive(null, false)
        callbacks.onHold?.invoke(rested)
    }

    /** True when the gesture is over: lifted, taken by the page or gone. */
    fun onChange(change: PointerInputChange?): Boolean {
        if (change == null || (change.isConsumed && !sliding)) return end()
        now = change.uptimeMillis
        return if (change.pressed) onMove(change) else onLift(change)
    }

    private fun onLift(change: PointerInputChange): Boolean {
        change.consume()
        day?.let {
            moveTo(it)
            callbacks.onSelect(it)
        }
        return end()
    }

    private fun onMove(change: PointerInputChange): Boolean {
        val across = abs(change.position.x - down.position.x)
        val along = abs(change.position.y - down.position.y)
        val isScroll = !sliding && along > area.slop && along > across
        sliding = sliding || (!isScroll && across > area.slop)
        if (sliding) {
            change.consume()
            dayAt(change.position.x)?.let {
                moveTo(it)
                callbacks.onActive(it, false)
            }
        }
        return isScroll && end()
    }

    private fun end(): Boolean {
        callbacks.onActive(null, false)
        return true
    }

    private fun moveTo(next: Int) {
        if (next != announced) callbacks.onTick()
        announced = next
        day = next
    }

    private fun dayAt(x: Float): Int? {
        val cell = (x / area.width * CHART_DAYS).toInt().coerceIn(0, CHART_DAYS - 1)
        val index = if (days.isRtl) CHART_DAYS - 1 - cell else cell
        return index.takeIf(days.isSelectable)
    }
}
