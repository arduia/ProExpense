package com.arduia.expense.ui.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/**
 * One selectable option (language, theme): tinted and checked when selected, at least 48dp tall.
 * [detail] is a second, muted line. [neutral] marks the choice without blue, for a small menu.
 */
@Composable
fun ProOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    neutral: Boolean = false,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val shape = if (neutral) ProExpenseTheme.shapes.buttonSm else ProExpenseTheme.shapes.searchField
    val fill = if (neutral) colors.surfaceInset else colors.primaryTint
    val border = if (selected && !neutral) colors.primary else Color.Transparent

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = dimens.touchTargetMin)
                .clip(shape)
                .border(BorderStroke(1.dp, border), shape)
                .background(if (selected) fill else colors.surface)
                .proClickable(onClick = onClick, shape = shape, role = Role.RadioButton)
                .semantics { this.selected = selected }
                .proOptionRowPadding(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = label, style = ProExpenseTheme.typography.bodySemiBold, color = colors.onSurface)
            if (detail != null) {
                Text(text = detail, style = ProExpenseTheme.typography.caption, color = colors.onSurfaceMuted)
            }
        }
        val tickSize = if (neutral) dimens.iconInline else dimens.iconNav
        Box(modifier = Modifier.size(tickSize)) {
            if (selected) {
                ProIcon(
                    glyph = ProIconGlyph.Check,
                    contentDescription = null,
                    tint = if (neutral) colors.onSurface else colors.primary,
                    size = tickSize,
                )
            }
        }
    }
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun ProOptionRowPreview() {
    ProExpenseTheme {
        Box(Modifier.size(width = ProArtboard.PIXEL_9_PRO_WIDTH_DP.dp, height = 240.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ProOptionRow(label = "English", selected = true, onClick = {})
                ProOptionRow(label = "ไทย", selected = false, onClick = {})
                ProOptionRow(label = "Phone’s region", selected = true, onClick = {}, detail = "Now Monday")
                ProOptionRow(label = "English", selected = true, onClick = {}, neutral = true)
            }
        }
    }
}
