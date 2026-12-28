package com.arduia.expense.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProExpenseTheme

/** Icon plus word, never colour alone: green check when [positive], warning cross otherwise. */
@Composable
fun ProStatePill(
    label: String,
    positive: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val background = if (positive) colors.successTint else colors.warningTint
    val content = if (positive) colors.success else colors.warning
    Row(
        modifier =
            modifier
                .clip(ProExpenseTheme.shapes.chip)
                .background(background)
                .padding(horizontal = dimens.space10, vertical = dimens.space4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space4),
    ) {
        ProIcon(
            glyph = if (positive) ProIconGlyph.Check else ProIconGlyph.Close,
            contentDescription = null,
            tint = content,
            size = dimens.iconInline,
        )
        Text(text = label, style = ProExpenseTheme.typography.captionMedium, color = content)
    }
}

@Preview(showBackground = true)
@Composable
private fun ProStatePillPreview() {
    ProExpenseTheme {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ProStatePill("Online", positive = true)
            ProStatePill("Offline", positive = false)
        }
    }
}
