package com.arduia.expense.feature.reports.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.reports.REPORT_LENT_KEY
import com.arduia.expense.feature.reports.REPORT_SHARED_KEY
import com.arduia.expense.feature.reports.ReportTab
import com.arduia.expense.feature.reports.ui.preview.ReportSample
import com.arduia.expense.feature.reports.words.ReportCategoryLook
import com.arduia.expense.feature.reports.words.ReportRow
import com.arduia.expense.feature.reports.words.rows
import com.arduia.expense.ui.design.LogCategoryBadge
import com.arduia.expense.ui.design.ProBar
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProRowArrow
import com.arduia.expense.ui.design.ProRowKind
import com.arduia.expense.ui.design.proRippleClickable
import com.arduia.expense.ui.design.rowKindBadgeOverride
import com.arduia.expense.ui.theme.ProExpenseTheme

private const val NAME_LINES = 2

/** The rows under the calendar; each one opens what is behind it (R7). */
@Composable
internal fun ReportDetails(
    rows: List<ReportRow>,
    categories: ReportCategoryLook,
    onEvent: (ReportEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    ProCard(modifier = modifier.fillMaxWidth(), padding = 0.dp) {
        Column(Modifier.padding(vertical = dimens.space4)) {
            rows.forEachIndexed { index, row ->
                val isCategory = row.categoryKey != null
                if (index > 0 && !isCategory) {
                    HorizontalDivider(
                        color = ProExpenseTheme.colors.line,
                        modifier = Modifier.padding(horizontal = dimens.space14),
                    )
                }
                DetailRow(row, categories, onClick = { onEvent(ReportEvent.Open(row.target)) })
            }
        }
    }
}

@Composable
private fun DetailRow(
    row: ReportRow,
    categories: ReportCategoryLook,
    onClick: () -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    // A category's bar belongs to its name; the bar of a budget or plan runs under the whole row.
    val isCategory = row.categoryKey != null
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .proRippleClickable(onClick = onClick, role = Role.Button)
                .heightIn(min = dimens.touchTargetMin)
                .padding(horizontal = dimens.space14, vertical = dimens.space6),
        verticalArrangement = Arrangement.spacedBy(dimens.space6, Alignment.CenterVertically),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimens.space10),
        ) {
            row.categoryKey?.let { CategoryBadge(it, categories) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(dimens.space6)) {
                NameAndAmount(row)
                if (isCategory) RowBar(row)
            }
            ProRowArrow()
        }
        if (!isCategory) RowBar(row)
    }
}

@Composable
private fun RowBar(row: ReportRow) {
    val colors = ProExpenseTheme.colors
    row.bar?.let {
        ProBar(
            fraction = it,
            modifier = Modifier.fillMaxWidth(),
            fill = if (row.isOver) colors.danger else colors.primary,
            height = ProExpenseTheme.dimensions.space6,
        )
    }
}

@Composable
private fun CategoryBadge(
    key: String,
    categories: ReportCategoryLook,
) {
    val kind =
        when (key) {
            REPORT_LENT_KEY -> ProRowKind.DEBT_LENT
            REPORT_SHARED_KEY -> ProRowKind.SPLIT
            else -> ProRowKind.EXPENSE
        }
    val own = rowKindBadgeOverride(kind, ProExpenseTheme.colors)
    LogCategoryBadge(
        categoryId = key,
        size = ProExpenseTheme.dimensions.space32,
        iconId = categories.iconIds[key],
        colorId = categories.colorIds[key],
        overrideGlyph = own?.first,
        overrideColors = own?.second,
    )
}

@Composable
private fun NameAndAmount(row: ReportRow) {
    val colors = ProExpenseTheme.colors
    val typography = ProExpenseTheme.typography
    val isLink = row.amount == null
    val plain: (TextStyle) -> TextStyle = { it.copy(textDirection = TextDirection.Content) }
    NameThenAmount(
        stacked = isLargeText(),
        name = {
            Column {
                Text(
                    text = row.title,
                    style = plain(typography.rowLabel),
                    color = if (isLink) colors.primaryText else colors.onSurface,
                    maxLines = NAME_LINES,
                    overflow = TextOverflow.Ellipsis,
                )
                row.detail?.takeIf(String::isNotEmpty)?.let {
                    Text(text = it, style = plain(typography.caption), color = colors.onSurfaceMuted)
                }
            }
        },
        amount = {
            row.amount?.let {
                Text(
                    text = it,
                    style = plain(typography.rowAmount),
                    color = if (row.isOver) colors.danger else colors.onSurface,
                )
            }
        },
    )
}

/**
 * The amount beside its name, or under it when it needs more than half the row or [stacked] asks for it: an
 * amount is never cut and never squeezes the name into a column of letters.
 */
@Composable
private fun NameThenAmount(
    stacked: Boolean,
    name: @Composable () -> Unit,
    amount: @Composable () -> Unit,
) {
    val gap = ProExpenseTheme.dimensions.space8
    Layout(contents = listOf(name, amount)) { (names, amounts), constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val value = amounts.firstOrNull()
        val width = value?.maxIntrinsicWidth(constraints.maxHeight) ?: 0
        val under = value != null && (stacked || width > constraints.maxWidth / 2)
        val second = value?.measure(loose)
        val room = if (second == null || under) constraints.maxWidth else constraints.maxWidth - second.width - gap.roundToPx()
        val first = names.first().measure(loose.copy(maxWidth = room))
        val height =
            when {
                second == null -> first.height
                under -> first.height + second.height
                else -> maxOf(first.height, second.height)
            }
        layout(constraints.maxWidth, height) {
            first.placeRelative(0, if (under) 0 else (height - first.height) / 2)
            if (under) {
                second?.placeRelative(0, first.height)
            } else {
                second?.placeRelative(constraints.maxWidth - second.width, (height - second.height) / 2)
            }
        }
    }
}

@Preview(name = "Details — spending", widthDp = 328, showBackground = true)
@Composable
private fun ReportDetailsSpendingPreview() {
    ProExpenseTheme { ReportDetailsPreviewHost(ReportTab.Spending) }
}

@Preview(name = "Details — money", widthDp = 328, showBackground = true)
@Composable
private fun ReportDetailsMoneyPreview() {
    ProExpenseTheme { ReportDetailsPreviewHost(ReportTab.Money) }
}

@Composable
private fun ReportDetailsPreviewHost(tab: ReportTab) {
    val words = rememberReportWords(ReportSample.Today)
    ReportDetails(words.rows(ReportSample.page(ReportSample.May).report, tab), words.categories, {})
}
