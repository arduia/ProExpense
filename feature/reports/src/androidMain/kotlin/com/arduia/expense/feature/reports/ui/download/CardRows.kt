package com.arduia.expense.feature.reports.ui.download

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.feature.reports.CountedChoice
import com.arduia.expense.feature.reports.R
import com.arduia.expense.feature.reports.toggle
import com.arduia.expense.feature.reports.ui.label
import com.arduia.expense.feature.reports.words.label

/** A setting whose options open in place and fold after a choice. */
@Composable
internal fun CardScope.ChoiceRow(
    row: DownloadRow,
    label: String,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    Column {
        ValueRow(label, options[selected]) { folds.toggle(row) }
        OptionsInPlace(folds.row == row, options, selected) {
            onSelect(it)
            folds.toggle(row)
        }
    }
}

/** "All …" over one tick each, with how many entries each one holds. */
@Composable
internal fun CardScope.CountedTicks(
    everything: String,
    choices: List<CountedChoice>,
    on: Set<String>,
    label: (String) -> String,
    onAll: () -> Unit,
    onOne: (String) -> Unit,
) {
    TickRow(
        label = everything,
        state = tick(on.size, choices.size),
        onClick = onAll,
        end = words.count(R.plurals.reports_entry_count, choices.sumOf { it.entries }),
        isBold = true,
        enabled = choices.isNotEmpty(),
    )
    choices.forEach { choice ->
        TickRow(
            label = label(choice.key),
            state = tick(choice.key in on),
            onClick = { onOne(choice.key) },
            end = words.count(R.plurals.reports_entry_count, choice.entries),
            isIndented = true,
        )
    }
}

@Preview(name = "Builder card — rows that open in place", widthDp = 332)
@Composable
private fun CardRowsPreview() = CardPreview { ChoiceRow(DownloadRow.Paper, "Paper", listOf("A4", "Letter"), 0) {} }
