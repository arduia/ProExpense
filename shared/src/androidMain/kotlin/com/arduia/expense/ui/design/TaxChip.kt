package com.arduia.expense.ui.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

enum class ProTaxChipState {
    /** There, but nothing to include yet; it takes no tap. */
    Waiting,
    Offered,
    Chosen,

    /** What was chosen no longer fits. */
    Problem,
}

private data class TaxChipColors(
    val background: Color,
    val border: Color,
    val content: Color,
)

/**
 * The small switch at the end of the amount line that includes a tax in the amount (REQ-LOG-2 R7). The pill is
 * 34dp in a 48dp target; [description] names it for a screen reader, which adds on or off.
 */
@Composable
fun ProTaxChip(
    text: String,
    state: ProTaxChipState,
    checked: Boolean,
    description: String,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val shape = ProExpenseTheme.shapes.chip
    val interactionSource = remember { MutableInteractionSource() }
    val isEnabled = state != ProTaxChipState.Waiting
    val look =
        when (state) {
            ProTaxChipState.Waiting -> TaxChipColors(Color.Transparent, colors.lineStrong, colors.onSurfaceMuted)
            ProTaxChipState.Offered -> TaxChipColors(colors.surface, colors.primaryText, colors.primaryText)
            ProTaxChipState.Chosen -> TaxChipColors(colors.primary, colors.primary, colors.onPrimary)
            ProTaxChipState.Problem -> TaxChipColors(colors.dangerTint, colors.danger, colors.danger)
        }
    Row(
        modifier =
            modifier
                .toggleable(
                    value = checked,
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = isEnabled,
                    role = Role.Switch,
                    onValueChange = { onToggle() },
                ).semantics { contentDescription = description }
                .heightIn(min = dimens.touchTargetMin)
                .wrapContentHeight()
                .proPressScale(interactionSource)
                .alpha(if (isEnabled) 1f else ProExpenseTheme.motion.keypadDisabledOpacity)
                .clip(shape)
                .background(look.background)
                .border(BorderStroke(dimens.chipBorderWidth, look.border), shape)
                .indication(interactionSource, proBoundedRipple())
                .heightIn(min = dimens.taxChipHeight)
                .padding(horizontal = dimens.space12, vertical = dimens.space4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space6),
    ) {
        if (state == ProTaxChipState.Chosen) {
            ProIcon(
                glyph = ProIconGlyph.Check,
                contentDescription = null,
                tint = look.content,
                size = dimens.iconChipLeading,
            )
        }
        Text(
            text = text,
            style = ProExpenseTheme.typography.chipLabel,
            color = look.content,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

@Composable
private fun TaxChipSamples() {
    Column(Modifier.background(ProExpenseTheme.colors.paper).padding(ProExpenseTheme.dimensions.screenPadding)) {
        ProTaxChip("Incl. 8% tax", ProTaxChipState.Waiting, false, "Include 8% tax", {})
        ProTaxChip("Incl. 8% tax", ProTaxChipState.Offered, false, "Include 8% tax", {})
        ProTaxChip("Incl. $4 tax", ProTaxChipState.Chosen, true, "Include $4 tax", {})
        ProTaxChip("Tax is over amount", ProTaxChipState.Problem, true, "Tax is over amount", {})
    }
}

@Preview(name = "ProTaxChip", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun ProTaxChipPreview() {
    ProExpenseTheme { TaxChipSamples() }
}

@Preview(name = "ProTaxChip — dark", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun ProTaxChipDarkPreview() {
    ProExpenseTheme(darkTheme = true) { TaxChipSamples() }
}
