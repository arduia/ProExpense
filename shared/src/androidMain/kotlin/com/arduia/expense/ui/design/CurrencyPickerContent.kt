package com.arduia.expense.ui.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.arduia.expense.shared.CurrencyCatalog
import com.arduia.expense.ui.theme.ProExpenseTheme

data class CurrencyOption(
    val code: String,
    val label: String,
)

val defaultCurrencyOptions = CurrencyCatalog.ALL.map { CurrencyOption(it.code, it.name) }

@Composable
fun CurrencyPickerContent(
    options: List<CurrencyOption>,
    selectedCode: String,
    onSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(dimens.space8),
    ) {
        options.forEach { option ->
            ProSelectableCard(
                title = option.code,
                caption = option.label,
                selected = option.code == selectedCode,
                onClick = { onSelected(option.code) },
            )
        }
    }
}
