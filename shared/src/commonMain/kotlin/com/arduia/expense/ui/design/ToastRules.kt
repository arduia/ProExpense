package com.arduia.expense.ui.design

import kotlin.math.abs

/** What a toast tells the person (REQ-UI-5 R2); it decides the icon, the colour and the time. */
enum class ProToastKind {
    Done,
    Removed,
    Archived,
    Problem,
    Note,
}

private const val SHORT_TOAST_MILLIS = 3_000L
private const val LONG_TOAST_MILLIS = 5_000L

/** How long a toast stays (REQ-UI-5 R6), before the phone's own longer action time is applied. */
fun toastMillis(
    kind: ProToastKind,
    hasAction: Boolean,
): Long =
    when {
        hasAction -> LONG_TOAST_MILLIS
        kind == ProToastKind.Problem || kind == ProToastKind.Note -> LONG_TOAST_MILLIS
        else -> SHORT_TOAST_MILLIS
    }

/** How a dragged toast was let go: the distance moved and the speed, in one unit and the same per second. */
class ToastDrag(
    val dx: Float = 0f,
    val dy: Float = 0f,
    val velocityX: Float = 0f,
    val velocityY: Float = 0f,
) {
    /**
     * Whether this puts the toast away (REQ-UI-5 R9): a third of [width] sideways or of [downTravel]
     * down, or a fling that way. An upward drag never does.
     */
    fun putsAway(
        width: Float,
        downTravel: Float,
        flingVelocity: Float,
    ): Boolean =
        if (abs(dx) > abs(dy)) {
            abs(dx) > width / SWIPE_PART || (dx * velocityX > 0f && abs(velocityX) > flingVelocity)
        } else {
            dy > downTravel / SWIPE_PART || (dy > 0f && velocityY > flingVelocity)
        }

    private companion object {
        const val SWIPE_PART = 3f
    }
}
