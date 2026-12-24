package com.arduia.expense.feature.reports.ui.download

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.feature.reports.DownloadContent
import com.arduia.expense.feature.reports.R
import com.arduia.expense.feature.reports.ReportOrder
import com.arduia.expense.feature.reports.toggle
import com.arduia.expense.feature.reports.ui.label
import com.arduia.expense.feature.reports.words.categoryChoice
import com.arduia.expense.feature.reports.words.label
import com.arduia.expense.ui.design.ProFoldCard
import kotlinx.coroutines.flow.map

@Composable
internal fun CardScope.EntriesCard() {
    val all = content.categories
    val on = DownloadContent.kept(all, options.withoutCategories)
    val isAll = on.size == all.size
    val without = options.withoutCategories
    val some = stringResource(R.string.reports_count_of, "${on.size}", "${all.size}")
    val order = stringResource(options.order.label)
    val which =
        if (isAll) {
            stringResource(R.string.reports_categories_every)
        } else {
            stringResource(R.string.reports_categories_some, "${on.size}", "${all.size}")
        }
    ProFoldCard(
        title = stringResource(R.string.reports_entries),
        summary = "$which · ${order.replaceFirstChar { it.lowercase() }}",
        open = DownloadCard.Entries in folds.cards,
        onToggle = { folds.toggle(DownloadCard.Entries) },
    ) {
        Column {
            RowLine()
            ValueRow(
                label = stringResource(R.string.reports_categories_title),
                value = if (isAll) stringResource(R.string.reports_all) else some,
                onClick = { folds.toggle(DownloadRow.Categories) }.takeIf { all.isNotEmpty() },
            )
            AnimatedVisibility(folds.row == DownloadRow.Categories && all.isNotEmpty()) {
                Column {
                    CountedTicks(
                        everything = stringResource(R.string.reports_categories_every),
                        choices = all,
                        on = on,
                        label = words::categoryChoice,
                        onAll = {
                            change(options.copy(withoutCategories = DownloadContent.toggleAll(all, without)))
                        },
                        onOne = {
                            change(options.copy(withoutCategories = DownloadContent.toggle(all, without, it)))
                        },
                    )
                }
            }
            RowLine()
            ChoiceRow(
                DownloadRow.Order,
                stringResource(R.string.reports_order),
                ReportOrder.entries.map { stringResource(it.label) },
                options.order.ordinal,
            ) { change(options.copy(order = ReportOrder.entries[it])) }
        }
    }
}

@Composable
internal fun CardScope.PrivacyCard() {
    val summary =
        when {
            options.hidesNotes && options.hidesNames -> R.string.reports_both_hidden
            options.hidesNotes -> R.string.reports_notes_hidden
            options.hidesNames -> R.string.reports_names_hidden
            else -> R.string.reports_hide_nothing
        }
    ProFoldCard(
        title = stringResource(R.string.reports_privacy),
        summary = stringResource(summary),
        open = DownloadCard.Privacy in folds.cards,
        onToggle = { folds.toggle(DownloadCard.Privacy) },
    ) {
        Column {
            TickRow(
                label = stringResource(R.string.reports_hide_notes),
                state = tick(options.hidesNotes),
                onClick = { change(options.copy(hidesNotes = !options.hidesNotes)) },
            )
            TickRow(
                label = stringResource(R.string.reports_hide_names),
                state = tick(options.hidesNames),
                onClick = { change(options.copy(hidesNames = !options.hidesNames)) },
            )
        }
    }
}

@Preview(name = "Builder card — entries", widthDp = 332)
@Composable
private fun EntriesCardPreview() = CardPreview { EntriesCard() }

@Preview(name = "Builder card — privacy", widthDp = 332)
@Composable
private fun PrivacyCardPreview() = CardPreview { PrivacyCard() }
