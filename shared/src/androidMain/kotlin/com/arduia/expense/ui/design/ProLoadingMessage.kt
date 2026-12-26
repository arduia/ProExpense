package com.arduia.expense.ui.design

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.rememberProReduceMotion

private val RingSize = 48.dp
private val RingWidth = 5.dp
private const val TURN_MILLIS = 1_000
private const val FULL_TURN = 360f
private const val QUARTER_TURN = 90f

/** The turning ring with what is being prepared: on its own in a page, or inside [ProLoadingOverlay]. */
@Composable
fun ProLoadingMessage(
    title: String,
    detail: String?,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        ProLoadingRing()
        Text(
            text = title,
            style = typography.messageTitle,
            color = colors.onSurface,
            textAlign = TextAlign.Center,
            modifier =
                Modifier
                    .padding(top = dimens.space14)
                    .semantics { liveRegion = LiveRegionMode.Assertive },
        )
        if (detail != null) {
            Text(
                text = detail,
                style = typography.captionMedium,
                color = colors.onSurfaceMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = dimens.space4),
            )
        }
    }
}

@Composable
fun ProLoadingRing(modifier: Modifier = Modifier) {
    val colors = ProExpenseTheme.colors
    // With reduced motion the ring rests; the words say that work is under way.
    val turn =
        if (rememberProReduceMotion()) {
            0f
        } else {
            val angle by rememberInfiniteTransition(label = "loadingRing").animateFloat(
                initialValue = 0f,
                targetValue = FULL_TURN,
                animationSpec = infiniteRepeatable(tween(TURN_MILLIS, easing = LinearEasing)),
                label = "loadingRingAngle",
            )
            angle
        }
    Canvas(modifier.size(RingSize)) {
        val stroke = Stroke(RingWidth.toPx(), cap = StrokeCap.Round)
        val inset = stroke.width / 2
        val arc = Size(size.width - stroke.width, size.height - stroke.width)
        drawArc(colors.primaryTint, 0f, FULL_TURN, false, Offset(inset, inset), arc, style = stroke)
        drawArc(colors.primaryText, turn - QUARTER_TURN, QUARTER_TURN, false, Offset(inset, inset), arc, style = stroke)
    }
}

@Preview(name = "Loading message", widthDp = 360, showBackground = true)
@Composable
private fun ProLoadingMessagePreview() {
    ProExpenseTheme { ProLoadingMessage("Loading your report", "This month") }
}
