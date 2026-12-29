package com.arduia.expense.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/**
 * Lays buttons out side by side in equal widths while every label fits on one line; otherwise
 * stacks them full width, the last (primary) button on top, so no label is ever cut to "Contin…".
 * Children must not carry `Modifier.weight` — the row sizes them itself.
 */
@Composable
fun ProButtonRow(
    modifier: Modifier = Modifier,
    spacing: Dp = ProExpenseTheme.dimensions.space8,
    isStacked: Boolean = false,
    content: @Composable () -> Unit,
) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val gap = spacing.roundToPx()
        val width = constraints.maxWidth
        val count = measurables.size.coerceAtLeast(1)
        val slot = ((width - gap * (count - 1)) / count).coerceAtLeast(0)
        val fitsInRow = !isStacked && measurables.all { it.maxIntrinsicWidth(Constraints.Infinity) <= slot }
        if (fitsInRow) {
            val rowHeight = measurables.maxOfOrNull { it.minIntrinsicHeight(slot) } ?: 0
            val placeables =
                measurables.map {
                    it.measure(Constraints.fixed(slot, maxOf(rowHeight, it.minIntrinsicHeight(slot))))
                }
            val height = placeables.maxOfOrNull { it.height } ?: 0
            layout(width, height) {
                placeables.forEachIndexed { index, placeable -> placeable.placeRelative(index * (slot + gap), 0) }
            }
        } else {
            val fullWidth = Constraints(minWidth = width, maxWidth = width)
            val placeables = measurables.map { it.measure(fullWidth) }.asReversed()
            val height = placeables.sumOf { it.height } + gap * (placeables.size - 1).coerceAtLeast(0)
            layout(width, height) {
                var y = 0
                placeables.forEach { placeable ->
                    placeable.placeRelative(0, y)
                    y += placeable.height + gap
                }
            }
        }
    }
}

@Composable
private fun ButtonRowSamples() {
    val dimens = ProExpenseTheme.dimensions
    Column(
        modifier =
            Modifier
                .background(ProExpenseTheme.colors.paper)
                .padding(dimens.screenPadding),
        verticalArrangement = Arrangement.spacedBy(dimens.space16),
    ) {
        ProButtonRow {
            ProButton(text = "Edit", onClick = {}, variant = ProButtonVariant.Secondary, fillMaxWidth = true)
            ProButton(text = "Mark as settled", onClick = {}, variant = ProButtonVariant.Success, fillMaxWidth = true)
        }
        ProButtonRow {
            ProButton(text = "Cancel", onClick = {}, variant = ProButtonVariant.Secondary, fillMaxWidth = true)
            ProButton(text = "Continue", onClick = {}, fillMaxWidth = true)
        }
    }
}

@Preview(name = "ProButtonRow", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun ProButtonRowPreview() {
    ProExpenseTheme { ButtonRowSamples() }
}

@Preview(name = "ProButtonRow — 200% text, stacked", widthDp = 360)
@Composable
private fun ProButtonRowStackedPreview() {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
        ProExpenseTheme { ButtonRowSamples() }
    }
}
