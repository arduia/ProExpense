package com.arduia.expense.ui.design

import androidx.compose.foundation.ScrollState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val DefaultFadeWidth = 24.dp

/**
 * Fades the start/end edge of a horizontally scrolling row while there is more content past that
 * edge, so overflow reads as "swipe for more" instead of a chip cut in half. Apply it before
 * `horizontalScroll` in the chain (outside it), or it fades the off-screen content instead of the
 * visible edge.
 */
fun Modifier.horizontalFadingEdge(
    scrollState: ScrollState,
    fadeWidth: Dp = DefaultFadeWidth,
): Modifier =
    horizontalFadingEdge(
        moreAtStart = { scrollState.maxValue > 0 && scrollState.value > 0 },
        moreAtEnd = { scrollState.value < scrollState.maxValue },
        fadeWidth = fadeWidth,
    )

/** The same fade for a lazy row, which has no pixel position to read: the caller says where there is more. */
fun Modifier.horizontalFadingEdge(
    moreAtStart: () -> Boolean,
    moreAtEnd: () -> Boolean,
    fadeWidth: Dp = DefaultFadeWidth,
): Modifier =
    this
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val fade = fadeWidth.toPx()
            val rtl = layoutDirection == LayoutDirection.Rtl
            val fadeLeft = if (rtl) moreAtEnd() else moreAtStart()
            val fadeRight = if (rtl) moreAtStart() else moreAtEnd()
            if (fadeLeft) {
                drawRect(
                    brush = Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), endX = fade),
                    blendMode = BlendMode.DstIn,
                )
            }
            if (fadeRight) {
                drawRect(
                    brush =
                        Brush.horizontalGradient(
                            listOf(Color.Black, Color.Transparent),
                            startX = size.width - fade,
                            endX = size.width,
                        ),
                    blendMode = BlendMode.DstIn,
                )
            }
        }

/**
 * Vertical counterpart of [horizontalFadingEdge]: fades the top/bottom edge while there is more
 * content past it, so a clipped list reads as "scroll for more". Apply it before `verticalScroll`
 * in the chain (outside it).
 */
fun Modifier.verticalFadingEdge(
    scrollState: ScrollState,
    fadeHeight: Dp = DefaultFadeWidth,
): Modifier =
    this
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            if (scrollState.maxValue <= 0) return@drawWithContent
            val fade = fadeHeight.toPx()
            if (scrollState.value > 0) {
                drawRect(
                    brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black), endY = fade),
                    blendMode = BlendMode.DstIn,
                )
            }
            if (scrollState.value < scrollState.maxValue) {
                drawRect(
                    brush =
                        Brush.verticalGradient(
                            listOf(Color.Black, Color.Transparent),
                            startY = size.height - fade,
                            endY = size.height,
                        ),
                    blendMode = BlendMode.DstIn,
                )
            }
        }
