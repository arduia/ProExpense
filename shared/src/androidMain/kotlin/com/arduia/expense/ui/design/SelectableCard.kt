package com.arduia.expense.ui.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProExpenseTheme

/**
 * One choice in a picker list (currencies, friends): tinted with a primary border and a check when
 * [selected]. An optional [leading] slot holds an avatar or symbol.
 */
@Composable
fun ProSelectableCard(
    title: String,
    caption: String?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    titleColor: Color = ProExpenseTheme.colors.onSurface,
    leading: (@Composable () -> Unit)? = null,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.searchField
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .border(BorderStroke(1.dp, if (selected) colors.primary else Color.Transparent), shape)
                .background(if (selected) colors.primaryTint else colors.surface)
                .proClickable(onClick = onClick, shape = shape)
                .semantics {
                    this.selected = selected
                    role = Role.Checkbox
                }.proOptionRowPadding(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f)) {
            Text(text = title, style = typography.bodySemiBold, color = titleColor)
            if (caption != null) Text(text = caption, style = typography.caption, color = colors.onSurfaceMuted)
        }
        if (selected) ProIcon(glyph = ProIconGlyph.Check, contentDescription = null, tint = colors.primary)
    }
}

@Preview(name = "Selectable card — selected and not", widthDp = 360, showBackground = true)
@Composable
private fun ProSelectableCardPreview() {
    ProExpenseTheme {
        Column(verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space8)) {
            ProSelectableCard("Min Thu", "Recent", selected = true, onClick = {}, leading = { ProAvatar(initial = "M") })
            ProSelectableCard("THB", "Thai Baht", selected = false, onClick = {})
        }
    }
}
