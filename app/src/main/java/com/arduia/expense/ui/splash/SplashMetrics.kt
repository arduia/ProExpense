package com.arduia.expense.ui.splash

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp

/**
 * Where circle and name stand (REQ-ONB-1 R49): one group in the middle, moved up. In a short window the
 * way up gets smaller first, then the picture.
 */
@Immutable
internal data class SplashMetrics(
    val pictureSize: Dp,
    val pictureTop: Dp,
    val titleTop: Dp,
) {
    val markImageSize: Dp get() = pictureSize.coerceAtMost(MarkImage)

    companion object {
        /** The mark is half as wide as its image. */
        private val MarkImage = 192.dp
        private val PictureMin = 96.dp
        private val PictureMax = 280.dp
        private val WayUp = 28.dp
        private val SideMargin = 20.dp

        /** Leaves the ring, which is a little wider than the circle, whole. */
        private val EdgeMargin = 24.dp

        /** From the circle's top, a little inside the picture, down to the picture's end. */
        private const val CIRCLE_TOP_TO_PICTURE_END = 1f - CIRCLE_INSET / SPLASH_PICTURE_UNITS

        fun of(
            width: Dp,
            height: Dp,
            titleHeight: Dp,
            titleGap: Dp,
        ): SplashMetrics {
            val text = titleGap + titleHeight
            val pictureRoom = (height - EdgeMargin * 2 - text) / CIRCLE_TOP_TO_PICTURE_END
            val widest = (width - SideMargin * 2).coerceIn(PictureMin, PictureMax)
            val picture = pictureRoom.coerceIn(PictureMin, widest)
            val group = picture * CIRCLE_TOP_TO_PICTURE_END + text
            val free = (height - group) / 2
            val wayUp = (free - EdgeMargin).coerceIn(0.dp, WayUp)
            val pictureTop = free - wayUp - picture * (1f - CIRCLE_TOP_TO_PICTURE_END)
            return SplashMetrics(picture, pictureTop, pictureTop + picture + titleGap)
        }
    }
}
