package com.arduia.expense.feature.history.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.domain.RecordKindFilter
import com.arduia.expense.feature.history.JournalFilter
import com.arduia.expense.feature.history.R
import com.arduia.expense.feature.history.ui.preview.JournalFilterUi
import com.arduia.expense.feature.history.ui.preview.journalFilters
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProFilterChoice
import com.arduia.expense.ui.design.verticalFadingEdge
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/**
 * Kind (one), categories (any) and currency (one), for the Journal's filter (REQ-HIS-2 R7). [filter] is the
 * choice being made; [matchCount] is how many entries it would show, null while that is not known.
 */
@Composable
fun JournalFilterSheetContent(
    filter: JournalFilter,
    categories: List<JournalFilterUi>,
    currencies: List<String>,
    matchCount: Int?,
    inWeek: Boolean,
    onFilterChange: (JournalFilter) -> Unit,
    onShow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    val scroll = rememberScrollState()
    Column(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.weight(1f, fill = false).verticalFadingEdge(scroll).verticalScroll(scroll),
            verticalArrangement = Arrangement.spacedBy(dimens.space18),
        ) {
            FilterSection(title = stringResource(R.string.journal_filter_kind)) {
                ProFilterChoice(
                    label = stringResource(R.string.journal_filter_all),
                    selected = filter.kind == null,
                    onClick = { onFilterChange(filter.copy(kind = null)) },
                )
                RecordKindFilter.entries.forEach { kind ->
                    ProFilterChoice(
                        label = kindLabel(kind),
                        selected = filter.kind == kind,
                        onClick = { onFilterChange(filter.copy(kind = kind)) },
                    )
                }
            }
            // Splits and loans have no category to choose.
            if (filter.kind?.ignoresCategories != true) {
                FilterSection(title = stringResource(R.string.journal_filter_category)) {
                    categories.forEach { category ->
                        val chosen = category.id in filter.categoryIds
                        val next = if (chosen) filter.categoryIds - category.id else filter.categoryIds + category.id
                        ProFilterChoice(
                            label = category.label,
                            selected = chosen,
                            onClick = { onFilterChange(filter.copy(categoryIds = next)) },
                        )
                    }
                }
            }
            if (currencies.size > 1) {
                FilterSection(title = stringResource(R.string.journal_filter_currency)) {
                    ProFilterChoice(
                        label = stringResource(R.string.journal_filter_all),
                        selected = filter.currency == null,
                        onClick = { onFilterChange(filter.copy(currency = null)) },
                    )
                    currencies.forEach { code ->
                        ProFilterChoice(
                            label = code,
                            selected = filter.currency == code,
                            onClick = { onFilterChange(filter.copy(currency = code)) },
                        )
                    }
                }
            }
        }
        ProButton(
            text =
                when {
                    matchCount == null -> stringResource(R.string.journal_filter_show_unknown)
                    inWeek -> pluralStringResource(R.plurals.journal_filter_show_week, matchCount, matchCount)
                    else -> pluralStringResource(R.plurals.journal_filter_show, matchCount, matchCount)
                },
            onClick = onShow,
            size = ProButtonSize.Lg,
            fillMaxWidth = true,
            modifier = Modifier.padding(top = dimens.space18),
        )
    }
}

@Composable
private fun kindLabel(kind: RecordKindFilter): String =
    stringResource(
        when (kind) {
            RecordKindFilter.SPENT -> R.string.journal_kind_spent
            RecordKindFilter.INCOME -> R.string.journal_kind_income
            RecordKindFilter.SPLIT -> R.string.journal_kind_splits
            RecordKindFilter.LOAN -> R.string.journal_kind_loans
        },
    )

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterSection(
    title: String,
    choices: @Composable () -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    Column(verticalArrangement = Arrangement.spacedBy(dimens.space10)) {
        Text(
            text = title,
            style = ProExpenseTheme.typography.bodySemiBold,
            color = ProExpenseTheme.colors.onSurfaceVariant,
            modifier = Modifier.semantics { heading() },
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(dimens.space8),
            verticalArrangement = Arrangement.spacedBy(dimens.space8),
        ) { choices() }
    }
}

@Preview(name = "Filter — two categories", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun JournalFilterSheetPreview() = FilterPreviewHost(JournalFilter(categoryIds = setOf("food", "transport")))

@Preview(name = "Filter — loans", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun JournalFilterSheetLoansPreview() = FilterPreviewHost(JournalFilter(kind = RecordKindFilter.LOAN))

@Composable
private fun FilterPreviewHost(filter: JournalFilter) {
    ProExpenseTheme {
        JournalFilterSheetContent(
            filter = filter,
            categories = journalFilters,
            currencies = listOf("USD", "THB"),
            matchCount = 3,
            inWeek = true,
            onFilterChange = {},
            onShow = {},
        )
    }
}
