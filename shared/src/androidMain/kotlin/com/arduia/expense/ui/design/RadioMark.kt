package com.arduia.expense.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProExpenseTheme

/** Which one of several rows is chosen. The row itself is what is tapped, and what a screen reader names. */
@Composable
fun ProRadioMark(
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val ring =
        if (selected) {
            Modifier.background(colors.primary, CircleShape)
        } else {
            Modifier.border(dimens.space2, colors.onSurfaceMuted, CircleShape)
        }
    Box(modifier.size(dimens.checkbox).then(ring), contentAlignment = Alignment.Center) {
        if (selected) Box(Modifier.size(dimens.space8).background(colors.onPrimary, CircleShape))
    }
}

@Preview(showBackground = true)
@Composable
private fun ProRadioMarkPreview() {
    ProExpenseTheme {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ProRadioMark(selected = true)
            ProRadioMark(selected = false)
        }
    }
}
