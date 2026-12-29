package com.arduia.expense.feature.onboarding.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import com.arduia.expense.feature.onboarding.R
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.theme.ProExpenseTheme

/** A public promise: a name may be added, never taken away, and never for a paid extra (REQ-ONB-1 R42, R43). */
private val lifetimeFreeFeatures =
    listOf(
        R.string.onboarding_quick_log_title,
        R.string.onboarding_journal_title,
        R.string.onboarding_free_budgets,
        R.string.onboarding_free_splits,
        R.string.onboarding_reports_title,
        R.string.onboarding_free_pin_backup,
    )

@Composable
internal fun LifetimeFreeCard(modifier: Modifier = Modifier) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Column(
        modifier =
            modifier
                .widthIn(max = dimens.introCardMaxWidth)
                .fillMaxWidth()
                .clip(ProExpenseTheme.shapes.weekCard)
                .background(colors.primaryTint)
                .padding(horizontal = dimens.space16, vertical = dimens.space14),
        verticalArrangement = Arrangement.spacedBy(dimens.space10),
    ) {
        Text(
            text = stringResource(R.string.onboarding_lifetime_free),
            style = ProExpenseTheme.typography.bodySemiBold,
            color = colors.primaryText,
        )
        OneOrTwoColumns {
            lifetimeFreeFeatures.forEach { FreeFeature(stringResource(it)) }
        }
    }
}

@Composable
private fun FreeFeature(name: String) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Row(
        horizontalArrangement = Arrangement.spacedBy(dimens.space8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProIcon(
            glyph = ProIconGlyph.Check,
            contentDescription = null,
            tint = colors.primaryText,
            size = dimens.iconInline,
        )
        Text(
            text = name,
            style = ProExpenseTheme.typography.navAction,
            color = colors.onSurface,
        )
    }
}

/** Fills row by row. Two columns only while every item keeps to one line; otherwise one. */
@Composable
private fun OneOrTwoColumns(content: @Composable () -> Unit) {
    val dimens = ProExpenseTheme.dimensions
    Layout(content = content, modifier = Modifier.fillMaxWidth()) { measurables, constraints ->
        val columnGap = dimens.space12.roundToPx()
        val rowGap = dimens.space8.roundToPx()
        val widths = measurables.map { it.maxIntrinsicWidth(Constraints.Infinity) }
        val first = widths.filterIndexed { index, _ -> index % 2 == 0 }.maxOrNull() ?: 0
        val second = widths.filterIndexed { index, _ -> index % 2 == 1 }.maxOrNull() ?: 0
        val spare = constraints.maxWidth - first - columnGap - second
        val columns = if (spare >= 0) 2 else 1
        val secondStart = first + columnGap + spare / 2

        val rows = measurables.map { it.measure(Constraints(maxWidth = constraints.maxWidth)) }.chunked(columns)
        val height = rows.sumOf { row -> row.maxOf { it.height } } + rowGap * (rows.size - 1).coerceAtLeast(0)
        layout(constraints.maxWidth, height) {
            var y = 0
            rows.forEach { row ->
                val rowHeight = row.maxOf { it.height }
                row.forEachIndexed { column, item ->
                    item.placeRelative(if (column == 0) 0 else secondStart, y + (rowHeight - item.height) / 2)
                }
                y += rowHeight + rowGap
            }
        }
    }
}

@Preview(name = "Lifetime free — two columns", widthDp = 350)
@Composable
private fun LifetimeFreeCardPreview() {
    ProExpenseTheme { LifetimeFreeCard() }
}

@Preview(name = "Lifetime free — one column, large text, dark", widthDp = 350, fontScale = 2f)
@Composable
private fun LifetimeFreeCardLargeTextPreview() {
    ProExpenseTheme(darkTheme = true) { LifetimeFreeCard() }
}
