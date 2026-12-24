package com.arduia.expense.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/**
 * A flat amount bar: a tinted track with the used part filled, and an optional [second] part after a
 * hairline gap. Purely visual; the figures sit beside it.
 */
@Composable
fun ProBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    fill: Color = ProExpenseTheme.colors.primary,
    track: Color = ProExpenseTheme.colors.primaryTint,
    second: Float = 0f,
    secondFill: Color = ProExpenseTheme.colors.highlight,
    height: Dp = ProExpenseTheme.dimensions.space8,
) {
    val first = fraction.coerceIn(0f, 1f)
    val both = (first + second.coerceAtLeast(0f)).coerceAtMost(1f)
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(height)
                .clip(CircleShape)
                .background(track),
    ) {
        if (both > first) {
            ProBarPart(both, secondFill)
            if (first > 0f) {
                // The gap between the two parts, cut out of the second one.
                Row(Modifier.fillMaxWidth().fillMaxHeight()) {
                    Box(Modifier.fillMaxWidth(first).fillMaxHeight().background(track))
                    Box(Modifier.width(ProExpenseTheme.dimensions.space2).fillMaxHeight().background(track))
                }
            }
        }
        ProBarPart(first, fill, if (both > first) RectangleShape else CircleShape)
    }
}

@Composable
private fun ProBarPart(
    fraction: Float,
    color: Color,
    shape: Shape = CircleShape,
) {
    Box(
        Modifier
            .fillMaxWidth(fraction)
            .fillMaxHeight()
            .clip(shape)
            .background(color),
    )
}

@Preview(name = "ProBar", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun ProBarPreview() {
    ProExpenseTheme {
        Column(
            modifier = Modifier.padding(ProExpenseTheme.dimensions.screenPadding),
            verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space12),
        ) {
            ProBar(0f)
            ProBar(0.4f)
            ProBar(1f, fill = ProExpenseTheme.colors.danger)
            ProBar(0.43f, second = 0.47f)
            ProBar(0f, second = 0.3f)
        }
    }
}
