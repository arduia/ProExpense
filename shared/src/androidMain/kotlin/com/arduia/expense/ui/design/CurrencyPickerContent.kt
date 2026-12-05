package com.arduia.expense.ui.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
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
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(dimens.space8),
    ) {
        options.forEach { option ->
            val selected = option.code == selectedCode
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(ProExpenseTheme.shapes.searchField)
                        .border(
                            BorderStroke(1.dp, if (selected) colors.primary else Color.Transparent),
                            ProExpenseTheme.shapes.searchField,
                        ).background(if (selected) colors.primaryTint else colors.surface)
                        .proClickable(onClick = { onSelected(option.code) }, shape = ProExpenseTheme.shapes.searchField)
                        .padding(horizontal = dimens.space14, vertical = dimens.space12),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = option.code,
                        style = typography.bodySemiBold,
                        color = colors.onSurface,
                    )
                    Text(
                        text = option.label,
                        style = typography.caption,
                        color = colors.onSurfaceMuted,
                    )
                }
                if (selected) {
                    ProIcon(
                        glyph = ProIconGlyph.Check,
                        contentDescription = null,
                        tint = colors.primary,
                    )
                }
            }
        }
    }
}
