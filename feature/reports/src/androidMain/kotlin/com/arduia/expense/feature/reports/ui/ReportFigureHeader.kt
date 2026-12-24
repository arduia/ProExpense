package com.arduia.expense.feature.reports.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.arduia.expense.feature.reports.words.FigureWords
import com.arduia.expense.ui.theme.ProExpenseTheme

/** The large amount with its short lines at the end of the row, or under it when they do not fit. */
@Composable
internal fun ReportFigureHeader(
    figure: FigureWords,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    FigureLayout(
        gap = dimens.space10,
        modifier =
            modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        Column {
            Text(
                text = figure.label,
                style = typography.captionMedium.copy(textDirection = TextDirection.Content),
                color = colors.onSurfaceMuted,
            )
            Text(
                text = figure.amount,
                style = typography.detailsAmount.copy(textDirection = TextDirection.Ltr),
                color = colors.onSurface,
            )
        }
        figure.lines.forEach { line ->
            Text(
                text = line,
                style = typography.captionMedium.copy(textDirection = TextDirection.Content),
                color = colors.onSurfaceMuted,
            )
        }
    }
}

/** The first child at the start, the lines after it at the end; when they do not fit, under it at the start. */
@Composable
private fun FigureLayout(
    gap: Dp,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    Layout(content, modifier) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val figure = measurables.first().measure(loose)
        val lines = measurables.drop(1).map { it.measure(loose) }
        val isBeside = figure.width + gap.roundToPx() + (lines.maxOfOrNull { it.width } ?: 0) <= constraints.maxWidth
        val linesHeight = lines.sumOf { it.height }
        val height = if (isBeside) maxOf(figure.height, linesHeight) else figure.height + linesHeight
        layout(constraints.maxWidth, height) {
            figure.placeRelative(0, if (isBeside) height - figure.height else 0)
            var y = height - linesHeight
            lines.forEach { line ->
                line.placeRelative(if (isBeside) constraints.maxWidth - line.width else 0, y)
                y += line.height
            }
        }
    }
}

@Preview(name = "Figure — beside", widthDp = 300, showBackground = true)
@Composable
private fun ReportFigureHeaderPreview() {
    ProExpenseTheme {
        ReportFigureHeader(FigureWords("Spent in May", "$1,247", listOf("$145 more than April", "$40.23 a day")))
    }
}

@Preview(name = "Figure — too long, below", widthDp = 300, showBackground = true)
@Composable
private fun ReportFigureHeaderLongPreview() {
    ProExpenseTheme {
        ReportFigureHeader(
            FigureWords("Spent in May", "K1,284,650,000", listOf("K145,200,000 more than April", "K41,440,322.58 a day")),
        )
    }
}
