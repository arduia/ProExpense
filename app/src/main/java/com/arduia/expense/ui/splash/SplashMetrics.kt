package com.arduia.expense.ui.splash

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp

/**
 * Where logo and name stand (REQ-ONB-1 R57): one group in the exact middle of the screen. In a short window
 * the logo gets smaller first, then the gap.
 */
@Immutable
internal data class SplashMetrics(
    val markSize: Dp,
    val markTop: Dp,
    val titleTop: Dp,
) {
    /** The mark is half as wide as its image, and in the middle of it. */
    val markImageSize: Dp get() = markSize * 2
    val markImageTop: Dp get() = markTop - markSize / 2

    companion object {
        private val MarkMin = 48.dp
        private val MarkMax = 92.dp
        private val Gap = 22.dp

        /** Keeps the group clear of the status bar in a short window. */
        private val EdgeMargin = 32.dp

        fun of(
            height: Dp,
            titleHeight: Dp,
        ): SplashMetrics {
            val room = height - EdgeMargin * 2 - titleHeight
            val mark = (room - Gap).coerceIn(MarkMin, MarkMax)
            val gap = (room - mark).coerceIn(0.dp, Gap)
            val top = ((height - mark - gap - titleHeight) / 2).coerceAtLeast(0.dp)
            return SplashMetrics(mark, top, top + mark + gap)
        }
    }
}
