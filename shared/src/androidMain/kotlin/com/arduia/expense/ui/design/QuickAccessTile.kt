package com.arduia.expense.ui.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arduia.expense.ui.theme.ProExpenseTheme

private const val TILE_LABEL_MIN_SP = 8f

@Composable
fun QuickAccessTile(
    label: String,
    icon: ProIconGlyph,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color? = null,
    iconBackground: Color? = null,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val shapes = ProExpenseTheme.shapes
    val typography = ProExpenseTheme.typography
    val interactionSource = remember { MutableInteractionSource() }
    val tileShape = ProExpenseTheme.shapes.tile
    val resolvedIconTint = iconTint ?: colors.onSurfaceVariant
    val resolvedIconBackground = iconBackground ?: colors.primaryTint

    Column(
        modifier =
            modifier
                .defaultMinSize(minHeight = dimens.touchTargetMin)
                .proPressScale(interactionSource)
                .clip(tileShape)
                .border(BorderStroke(1.dp, colors.line), tileShape)
                .background(colors.surface)
                .proRippleClickable(onClick = onClick, interactionSource = interactionSource)
                .padding(horizontal = dimens.space4, vertical = dimens.space12),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(dimens.space7),
    ) {
        Box(
            modifier =
                Modifier
                    .size(dimens.quickAccessIconSize)
                    .clip(shapes.quickAccessChip)
                    .background(resolvedIconBackground),
            contentAlignment = Alignment.Center,
        ) {
            ProIcon(
                glyph = icon,
                contentDescription = null,
                tint = resolvedIconTint,
                size = dimens.quickAccessIconGlyph,
            )
        }
        // One line that shrinks to fit the quarter-width tile, so large text never breaks "Reports"
        // mid-word.
        val labelStyle = typography.captionMedium.copy(fontSize = 11.sp)
        BasicText(
            text = label,
            style = labelStyle.copy(color = colors.onSurfaceVariant, textAlign = TextAlign.Center),
            maxLines = 1,
            autoSize =
                TextAutoSize.StepBased(
                    minFontSize = TILE_LABEL_MIN_SP.sp,
                    maxFontSize = labelStyle.fontSize,
                ),
        )
    }
}
