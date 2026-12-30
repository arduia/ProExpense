package com.arduia.expense.ui.splash

import androidx.compose.animation.core.Easing
import androidx.compose.ui.util.lerp
import com.arduia.expense.ui.theme.ProDefaultMotion
import com.arduia.expense.ui.theme.ProStandardEasing

/** Where every part of the splash is at one moment of its animation (REQ-ONB-1 R51). */
internal data class SplashTimeline(
    /** 0: the mark is in the middle of the screen; 1: it is in its place. */
    val rise: Float,
    val markAlpha: Float,
    /** Circle and name. */
    val aroundAlpha: Float,
    val circleScale: Float,
    /** The share of the ring that is drawn. */
    val ring: Float,
) {
    companion object {
        private const val MARK_FADE_MILLIS = 160
        private const val RING_START_MILLIS = 60
        private const val RING_MILLIS = 560
        private const val CIRCLE_START_SCALE = 0.75f

        const val END_MILLIS = RING_START_MILLIS + RING_MILLIS

        fun at(
            millis: Float,
            easing: Easing = ProStandardEasing,
        ): SplashTimeline {
            val rise = easing.transform(share(millis, 0, ProDefaultMotion.screenDurationMillis))
            return SplashTimeline(
                rise = rise,
                markAlpha = share(millis, 0, MARK_FADE_MILLIS),
                aroundAlpha = rise,
                circleScale = lerp(CIRCLE_START_SCALE, 1f, rise),
                ring = easing.transform(share(millis, RING_START_MILLIS, RING_MILLIS)),
            )
        }

        private fun share(
            millis: Float,
            start: Int,
            duration: Int,
        ): Float = ((millis - start) / duration).coerceIn(0f, 1f)
    }
}
