package com.arduia.expense.ui.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProExpenseTheme

/**
 * A square checkbox with rounded corners: a 22dp mark with a 48dp target around it. Checked fills with
 * success and shows a check. With [onCheckedChange] null it only draws the state (read-only rows).
 */
@Composable
fun ProCheckbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val shape = ProExpenseTheme.shapes.checkbox
    val target =
        if (onCheckedChange == null) {
            Modifier
        } else {
            // The target overflows the 22dp mark, so ticked and unticked rows stay aligned.
            Modifier
                .proOverflowTarget()
                .toggleable(
                    value = checked,
                    onValueChange = onCheckedChange,
                    role = Role.Checkbox,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = proIconRipple(),
                ).wrapContentSize()
        }
    Box(
        modifier =
            modifier
                .then(target)
                .semantics { contentDescription?.let { this.contentDescription = it } },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .size(dimens.checkbox)
                    .clip(shape)
                    .border(BorderStroke(CHECKBOX_BORDER.dp, if (checked) colors.success else colors.lineStrong), shape)
                    .background(if (checked) colors.success else colors.surface),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                ProIcon(
                    glyph = ProIconGlyph.Check,
                    contentDescription = null,
                    tint = colors.surface,
                    size = dimens.iconInline,
                )
            }
        }
    }
}

private const val CHECKBOX_BORDER = 1.5f

@Preview(name = "Checkbox — checked and not", widthDp = 160, showBackground = true)
@Composable
private fun ProCheckboxPreview() {
    ProExpenseTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space12)) {
            ProCheckbox(checked = true, onCheckedChange = {}, contentDescription = "Bought")
            ProCheckbox(checked = false, onCheckedChange = {}, contentDescription = "Not bought yet")
            ProCheckbox(checked = true, onCheckedChange = null, contentDescription = "Bought")
        }
    }
}
