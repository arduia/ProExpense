package com.arduia.expense.feature.reports.ui.download

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.feature.reports.MissingPart
import com.arduia.expense.feature.reports.R
import com.arduia.expense.feature.reports.ReportFilePart
import com.arduia.expense.feature.reports.ReportFormat
import com.arduia.expense.feature.reports.ReportPartGroup
import com.arduia.expense.feature.reports.toggle
import com.arduia.expense.feature.reports.ui.label
import com.arduia.expense.feature.reports.words.label
import com.arduia.expense.feature.reports.words.missing
import com.arduia.expense.ui.design.ProFoldCard

@Composable
internal fun CardScope.IncludeCard() {
    val missing = content.missingFor(options)
    val parts = state.parts
    val isCsv = options.format == ReportFormat.Csv
    ProFoldCard(
        title = stringResource(R.string.reports_include),
        summary =
            if (isCsv) {
                "${stringResource(R.string.reports_part_entries)} · ${stringResource(R.string.reports_csv_only)}"
            } else {
                stringResource(R.string.reports_parts_of, "${parts.size}", "${ReportFilePart.entries.size}")
            },
        open = DownloadCard.Include in folds.cards,
        onToggle = { folds.toggle(DownloadCard.Include) },
    ) {
        Column {
            ReportPartGroup.entries.forEach { group ->
                RowLine()
                PartGroup(group, parts, missing)
            }
        }
    }
}

@Composable
private fun CardScope.PartGroup(
    group: ReportPartGroup,
    parts: Set<ReportFilePart>,
    missing: Map<ReportFilePart, MissingPart>,
) {
    val all = ReportFilePart.of(group)
    val offered = all.filter { it !in missing }
    val name = stringResource(group.label)
    val reason = all.mapNotNull { missing[it] }.distinct().singleOrNull()
    if (offered.isEmpty() && reason != null) {
        TickRow(name, ToggleableState.Off, {}, note = words.missing(reason), isBold = true, enabled = false)
        return
    }
    val on = all.count { it in parts }
    val isCsv = options.format == ReportFormat.Csv
    GroupRow(
        label = name,
        count = stringResource(R.string.reports_count_of, "$on", "${all.size}"),
        state = tick(on, offered.size.coerceAtLeast(1)),
        isOpen = group in folds.groups,
        onTick = { if (!isCsv) change(options.toggle(group, missing)) },
        onOpen = { folds.toggle(group) },
    )
    AnimatedVisibility(group in folds.groups) {
        Column {
            all.forEach { part ->
                val why = missing[part]
                TickRow(
                    label = stringResource(part.label),
                    state = tick(part in parts),
                    onClick = { if (!isCsv) change(options.toggle(part)) },
                    note = if (why != null) words.missing(why) else part.warning?.let { stringResource(it) },
                    isIndented = true,
                    enabled = why == null,
                )
            }
        }
    }
}

private val ReportFilePart.warning: Int?
    get() =
        when (this) {
            ReportFilePart.Debts -> R.string.reports_holds_names_today
            ReportFilePart.SharedBills -> R.string.reports_holds_names
            else -> null
        }

@Preview(name = "Builder card — what to include", widthDp = 332)
@Composable
private fun IncludeCardPreview() = CardPreview { IncludeCard() }
