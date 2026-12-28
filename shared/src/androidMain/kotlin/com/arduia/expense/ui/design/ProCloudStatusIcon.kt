package com.arduia.expense.ui.design

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.rememberProReduceMotion

/** What the cloud says; each has its own shape, so color is never the only difference (REQ-SYNC-4 R19). */
enum class ProCloudSign(
    internal val mark: String,
) {
    SYNCED("M9 12.9l2.2 2.2 4-4.2"),
    WAITING("M12 15.6v-5M9.7 12.7l2.3-2.3 2.3 2.3"),
    SYNCING(
        "M14.9 11.6a3.1 3.1 0 0 0-5.7-.3M9.1 13.4a3.1 3.1 0 0 0 5.7.3" +
            "M15.1 9.5v2.2h-2.2M8.9 15.5v-2.2h2.2",
    ),
    NEEDS_USER("M12 9.8v3.2M12 15.5v.1"),
    OFF("M4 3.8l16 16.4"),
}

private const val CLOUD = "M7 18.4a4.2 4.2 0 0 1-.6-8.36a5.8 5.8 0 0 1 11.2 0A4.2 4.2 0 0 1 17 18.4Z"
private const val VIEWPORT = 24f
private const val LINE = 1f
private const val SLASH_GAP = 3.6f
private const val HALF_TURN = 180f
private const val ARROWS_X = 12f
private const val ARROWS_Y = 12.5f

/** The cloud with its sign. It has no words of its own: whoever shows it says what it means. */
@Composable
fun ProCloudStatusIcon(
    sign: ProCloudSign,
    modifier: Modifier = Modifier,
    size: Dp = ProExpenseTheme.dimensions.cloudSign,
) {
    val color = sign.color
    val cloud = remember { path(CLOUD) }
    val mark = remember(sign) { path(sign.mark) }
    val turn = if (sign == ProCloudSign.SYNCING) rememberTurn() else remember { mutableFloatStateOf(0f) }
    Canvas(
        modifier
            .size(size)
            // On its own layer, so the slash can leave a gap whatever is behind it.
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
    ) {
        scale(this.size.width / VIEWPORT, pivot = Offset.Zero) {
            drawPath(cloud, color, style = line(LINE))
            if (sign == ProCloudSign.OFF) {
                drawPath(mark, Color.Black, style = line(SLASH_GAP), blendMode = BlendMode.Clear)
            }
            rotate(turn.value, pivot = Offset(ARROWS_X, ARROWS_Y)) { drawPath(mark, color, style = line(LINE)) }
        }
    }
}

/** With reduced motion the arrows rest; the words beside or behind them say that a sync runs. */
@Composable
private fun rememberTurn(): State<Float> {
    if (rememberProReduceMotion()) return remember { mutableFloatStateOf(0f) }
    val half = ProExpenseTheme.motion.syncTurnDurationMillis
    // The two arrows are the same turned around, so half a turn repeats without a jump.
    return rememberInfiniteTransition(label = "cloudSync").animateFloat(
        initialValue = 0f,
        targetValue = HALF_TURN,
        animationSpec = infiniteRepeatable(tween(half, easing = LinearEasing)),
        label = "cloudSyncTurn",
    )
}

private fun path(data: String): Path = PathParser().parsePathString(data).toPath()

private fun line(width: Float) = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)

private val ProCloudSign.color: Color
    @Composable
    get() =
        when (this) {
            ProCloudSign.SYNCED, ProCloudSign.SYNCING -> ProExpenseTheme.colors.primaryText
            ProCloudSign.WAITING, ProCloudSign.OFF -> ProExpenseTheme.colors.onSurfaceMuted
            ProCloudSign.NEEDS_USER -> ProExpenseTheme.colors.highlightDeep
        }

@Composable
internal fun CloudSignsSample() {
    val gap = ProExpenseTheme.dimensions.space12
    Row(Modifier.padding(gap), horizontalArrangement = Arrangement.spacedBy(gap)) {
        ProCloudSign.entries.forEach { ProCloudStatusIcon(it) }
    }
}

@Preview(name = "Cloud signs", showBackground = true)
@Composable
private fun ProCloudStatusIconPreview() {
    ProExpenseTheme { CloudSignsSample() }
}
