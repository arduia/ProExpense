package com.arduia.expense.ui.design

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/**
 * Makes a whole settings row the switch's target (REQ-UI-2 R2): one tap anywhere toggles it, the
 * ripple covers the row, and TalkBack reads the row's text with the switch state as one control.
 * Pair it with [ProSwitch], which then draws the state only.
 */
@Composable
fun Modifier.proSwitchRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
): Modifier =
    toggleable(
        value = checked,
        onValueChange = onCheckedChange,
        enabled = enabled,
        role = Role.Switch,
        interactionSource = remember { MutableInteractionSource() },
        indication = proBoundedRipple(),
    )

/** The app's switch look. Not clickable on its own: its row carries [proSwitchRow]. */
@Composable
fun ProSwitch(
    checked: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = ProExpenseTheme.colors
    Switch(
        checked = checked,
        onCheckedChange = null,
        modifier = modifier,
        enabled = enabled,
        colors =
            SwitchDefaults.colors(
                checkedThumbColor = colors.onPrimaryWarm,
                checkedTrackColor = colors.primary,
                uncheckedThumbColor = colors.surface,
                uncheckedTrackColor = colors.lineStrong,
                uncheckedBorderColor = colors.lineStrong,
            ),
    )
}

@Preview(showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun ProSwitchRowPreview() {
    ProExpenseTheme {
        Column {
            listOf(true, false).forEach { on ->
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .proSwitchRow(checked = on, onCheckedChange = {})
                            .proOptionRowPadding(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(text = if (on) "On" else "Off", style = ProExpenseTheme.typography.bodyMedium)
                    ProSwitch(checked = on)
                }
            }
        }
    }
}
