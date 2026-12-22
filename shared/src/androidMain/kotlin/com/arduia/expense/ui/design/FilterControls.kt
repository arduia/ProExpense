package com.arduia.expense.ui.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProExpenseTheme

/** Sits the number on the circle's edge while staying inside the round 48dp target. */
private val CountBadgeShift = 1.dp

/** Round button at the start of a chip row; [count] shows how many filters are on, 0 hides it. */
@Composable
fun ProFilterButton(
    count: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Box(modifier = modifier.proIconClickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Box(
            modifier =
                Modifier
                    .size(dimens.chipButtonHeight)
                    .background(colors.surface, CircleShape)
                    .border(BorderStroke(1.dp, colors.lineStrong), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            ProIcon(
                glyph = ProIconGlyph.Filter,
                contentDescription = contentDescription,
                tint = colors.onSurfaceVariant,
                size = dimens.iconInline,
            )
        }
        if (count > 0) {
            // The number is part of the button's description.
            Text(
                text = count.toString(),
                style = ProExpenseTheme.typography.captionMedium,
                color = colors.onPrimary,
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = CountBadgeShift, y = -CountBadgeShift)
                        .defaultMinSize(minWidth = dimens.countBadge, minHeight = dimens.countBadge)
                        .background(colors.primary, CircleShape)
                        .padding(horizontal = dimens.space4)
                        .clearAndSetSemantics {},
            )
        }
    }
}

/** One choice in a filter sheet: an outlined pill, light blue with a tick once chosen. */
@Composable
fun ProFilterChoice(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val shape = ProExpenseTheme.shapes.chip
    val interactionSource = remember { MutableInteractionSource() }
    val contentColor = if (selected) colors.onPrimaryTint else colors.onSurfaceVariant
    Row(
        modifier =
            modifier
                .clip(shape)
                .background(if (selected) colors.primaryTint else colors.surface)
                .border(BorderStroke(1.dp, if (selected) colors.primary else colors.lineStrong), shape)
                .proSelectableClickable(selected = selected, onClick = onClick, interactionSource = interactionSource)
                .heightIn(min = dimens.space44)
                .padding(horizontal = dimens.space14, vertical = dimens.space8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space6),
    ) {
        if (selected) {
            ProIcon(ProIconGlyph.Check, contentDescription = null, tint = contentColor, size = dimens.iconInline)
        }
        Text(text = label, style = ProExpenseTheme.typography.bodySemiBold, color = contentColor)
    }
}

@Preview(name = "Filter button and choices", showBackground = true)
@Composable
private fun FilterControlsPreview() {
    ProExpenseTheme {
        Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ProFilterButton(count = 0, contentDescription = "Filter", onClick = {})
            ProFilterButton(count = 2, contentDescription = "Filter, 2 on", onClick = {})
            ProFilterChoice(label = "Food", selected = true, onClick = {})
            ProFilterChoice(label = "Bills", selected = false, onClick = {})
        }
    }
}
