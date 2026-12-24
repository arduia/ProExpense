package com.arduia.expense.feature.reports.ui.download

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.feature.reports.DownloadContent
import com.arduia.expense.feature.reports.R
import com.arduia.expense.feature.reports.toggle
import com.arduia.expense.feature.reports.ui.label
import com.arduia.expense.feature.reports.words.label
import com.arduia.expense.ui.design.ProFoldCard
import com.arduia.expense.ui.design.SegmentedToggle
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.coroutines.flow.map

@Composable
internal fun CardScope.CurrenciesCard() {
    val all = content.currencies
    val on = DownloadContent.kept(all, options.withoutCurrencies)
    val foreign = content.foreignFor(options)
    val codes = all.map { it.key }.filter { it in on }.joinToString()
    val isAll = on.size == all.size && all.size > 1
    val which = if (isAll) stringResource(R.string.reports_currencies_all_of, codes) else codes
    val without = options.withoutCurrencies
    val totals = stringResource(R.string.reports_totals_in_line, content.report.homeCurrency)
    ProFoldCard(
        title = stringResource(R.string.reports_currencies),
        summary = listOf(which, totals).filter { it.isNotEmpty() }.joinToString(" · "),
        open = DownloadCard.Currencies in folds.cards,
        onToggle = { folds.toggle(DownloadCard.Currencies) },
    ) {
        Column {
            CountedTicks(
                everything = stringResource(R.string.reports_currencies_all),
                choices = all,
                on = on,
                label = { it },
                onAll = {
                    change(options.copy(withoutCurrencies = DownloadContent.toggleAll(all, without)))
                },
                onOne = {
                    change(options.copy(withoutCurrencies = DownloadContent.toggle(all, without, it)))
                },
            )
            if (foreign != null) TotalsIn(foreign, isPossible = on == setOf(foreign))
            TickRow(
                label = stringResource(R.string.reports_originals),
                state = tick(options.showsOriginals),
                onClick = { change(options.copy(showsOriginals = !options.showsOriginals)) },
            )
        }
    }
}

@Composable
private fun CardScope.TotalsIn(
    foreign: String,
    isPossible: Boolean,
) {
    val colors = ProExpenseTheme.colors
    val typography = ProExpenseTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space6)) {
        val label = stringResource(R.string.reports_totals_in).uppercase()
        Text(label, style = typography.eyebrow, color = colors.onSurfaceMuted)
        SegmentedToggle(
            options = listOf(stringResource(R.string.reports_currency_home, content.homeCurrency), foreign),
            selectedIndex = if (content.report.homeCurrency == foreign) 1 else 0,
            onSelected = { change(options.copy(totalsInHome = it == 0)) },
            usePrimarySelection = true,
            isEnabled = { it == 0 || isPossible },
        )
        if (!isPossible) {
            Text(
                text = stringResource(R.string.reports_totals_need, foreign),
                style = typography.captionMedium,
                color = colors.onSurfaceMuted,
            )
        }
    }
}

@Preview(name = "Builder card — currencies", widthDp = 332)
@Composable
private fun CurrenciesCardPreview() = CardPreview { CurrenciesCard() }
