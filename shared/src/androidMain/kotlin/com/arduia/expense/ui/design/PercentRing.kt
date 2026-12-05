package com.arduia.expense.ui.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max

private const val FULL_CIRCLE = 360f
private const val TOP = -90f

/**
 * Progress ring with a percent label in the middle (canvas event cards, event detail, Home).
 * [fraction] is clamped to 0..1 for the arc; [label] carries the real figure (e.g. "111%").
 */
@Composable
fun ProPercentRing(
    fraction: Float,
    label: String,
    ringColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    stroke: Dp = 7.dp,
    labelColor: Color = ProExpenseTheme.colors.onSurface,
    labelStyle: TextStyle = ProExpenseTheme.typography.bodySemiBold,
    caption: String? = null,
) {
    Box(modifier = modifier.ringSquare(size, stroke), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val px = stroke.toPx()
            val arcSize = Size(this.size.width - px, this.size.height - px)
            val topLeft = Offset(px / 2f, px / 2f)
            drawArc(trackColor, 0f, FULL_CIRCLE, false, topLeft, arcSize, style = Stroke(px))
            drawArc(
                ringColor,
                TOP,
                FULL_CIRCLE * fraction.coerceIn(0f, 1f),
                false,
                topLeft,
                arcSize,
                style = Stroke(px, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = label, style = labelStyle, color = labelColor)
            if (caption != null) {
                Text(
                    text = caption.uppercase(),
                    style = ProExpenseTheme.typography.eyebrow,
                    color = ProExpenseTheme.colors.onSurfaceMuted,
                )
            }
        }
    }
}

/**
 * Square of at least [minSize]; grows to the label's diagonal so large text stays inside the ring.
 */
private fun Modifier.ringSquare(
    minSize: Dp,
    stroke: Dp,
): Modifier =
    layout { measurable, _ ->
        val width = measurable.maxIntrinsicWidth(Constraints.Infinity)
        val height = measurable.minIntrinsicHeight(width)
        val inset = stroke.roundToPx()
        val diagonal = hypot((width + inset).toFloat(), (height + inset).toFloat())
        val side = max(minSize.roundToPx(), ceil(diagonal).toInt())
        val placeable = measurable.measure(Constraints.fixed(side, side))
        layout(side, side) { placeable.place(0, 0) }
    }

@Preview(name = "ProPercentRing", showBackground = true)
@Composable
private fun ProPercentRingPreview() {
    ProExpenseTheme {
        ProPercentRing(
            fraction = 0.38f,
            label = "38%",
            ringColor = ProExpenseTheme.colors.primary,
            trackColor = ProExpenseTheme.colors.primaryTint,
        )
    }
}

@Preview(name = "ProPercentRing — large with caption", showBackground = true)
@Composable
private fun ProPercentRingLargePreview() {
    ProExpenseTheme {
        ProPercentRing(
            fraction = 1f,
            label = "111%",
            ringColor = ProExpenseTheme.colors.danger,
            trackColor = ProExpenseTheme.colors.dangerTint,
            size = 88.dp,
            stroke = 9.dp,
            caption = "Spent",
        )
    }
}
