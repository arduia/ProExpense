package com.arduia.expense.ui.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

private val PillHeight = 34.dp

/**
 * Compact read-out of two choices (a [label] and a [trailingGlyph]) that opens a card. The visible
 * pill is 34dp tall inside a 48dp touch area, so the target is large without a heavy pill.
 */
@Composable
fun ProChoicePill(
    label: String,
    leadingGlyph: ProIconGlyph,
    trailingGlyph: ProIconGlyph,
    description: String,
    expanded: Boolean,
    expandedStateLabel: String,
    collapsedStateLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = RoundedCornerShape(PillHeight / 2)
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier =
            modifier
                .defaultMinSize(minHeight = dimens.touchTargetMin)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ).semantics(mergeDescendants = true) {
                    contentDescription = description
                    stateDescription = if (expanded) expandedStateLabel else collapsedStateLabel
                },
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier =
                Modifier
                    .height(PillHeight)
                    .clip(shape)
                    .border(
                        BorderStroke(1.dp, if (expanded) colors.primary else colors.lineStrong),
                        shape,
                    ).background(if (expanded) colors.primaryTint else colors.surface)
                    .indication(interactionSource, proBoundedRipple())
                    .padding(horizontal = dimens.space12),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimens.space6),
        ) {
            ProIcon(leadingGlyph, contentDescription = null, tint = colors.primary, size = dimens.iconInline)
            Text(text = label, style = typography.bodySemiBold, color = colors.onSurface)
            Box(
                Modifier
                    .padding(horizontal = dimens.space2)
                    .width(1.dp)
                    .height(dimens.iconInline)
                    .background(colors.line),
            )
            ProIcon(trailingGlyph, contentDescription = null, tint = colors.primary, size = dimens.iconInline)
            ProIcon(
                ProIconGlyph.ChevronDown,
                contentDescription = null,
                tint = colors.onSurfaceMuted,
                size = dimens.iconInline,
            )
        }
    }
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun ProChoicePillPreview() {
    ProExpenseTheme {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ProChoicePill(
                label = "EN",
                leadingGlyph = ProIconGlyph.Globe,
                trailingGlyph = ProIconGlyph.HalfCircle,
                description = "Language English, theme System",
                expanded = false,
                expandedStateLabel = "Expanded",
                collapsedStateLabel = "Collapsed",
                onClick = {},
            )
            ProChoicePill(
                label = "EN",
                leadingGlyph = ProIconGlyph.Globe,
                trailingGlyph = ProIconGlyph.Moon,
                description = "Language English, theme Dark",
                expanded = true,
                expandedStateLabel = "Expanded",
                collapsedStateLabel = "Collapsed",
                onClick = {},
            )
        }
    }
}
