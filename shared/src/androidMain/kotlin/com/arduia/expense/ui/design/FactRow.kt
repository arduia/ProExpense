package com.arduia.expense.ui.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** The recorded facts of one entry as rows in a single card (REQ-HIS-3 R1); fill it with [ProFactRow]. */
@Composable
fun ProFactCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val shape = ProExpenseTheme.shapes.card
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .border(BorderStroke(1.dp, colors.line), shape)
                .background(colors.surface),
        content = content,
    )
}

/**
 * One fact: icon, small label, value. With [onClick] the whole row opens its editor and shows a pencil;
 * a null [label] marks a fact not recorded yet, whose [value] then reads as the action that adds it.
 */
@Composable
fun ProFactRow(
    glyph: ProIconGlyph,
    label: String?,
    value: String,
    modifier: Modifier = Modifier,
    showDivider: Boolean = true,
    onClickLabel: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val isAction = label == null

    if (showDivider) HorizontalDivider(color = colors.line)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .then(
                    if (onClick != null) {
                        Modifier
                            .semantics { onClick(label = onClickLabel, action = null) }
                            .proClickable(onClick = onClick, shape = RectangleShape, scaleOnPress = false)
                    } else {
                        Modifier.semantics(mergeDescendants = true) {}
                    },
                ).heightIn(min = dimens.space44 + dimens.space14)
                .proListRowPadding(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        ProIcon(
            glyph = glyph,
            contentDescription = null,
            tint = if (isAction) colors.primaryText else colors.onSurfaceMuted,
            size = dimens.space20,
        )
        Column(modifier = Modifier.weight(1f)) {
            if (label != null) Text(text = label, style = typography.caption, color = colors.onSurfaceMuted)
            Text(
                text = value,
                style = typography.bodySemiBold,
                color = if (isAction) colors.primaryText else colors.onSurface,
                modifier = if (isAction) Modifier else Modifier.padding(top = dimens.space2),
            )
        }
        if (onClick != null && !isAction) {
            ProIcon(
                glyph = ProIconGlyph.Edit,
                contentDescription = null,
                tint = colors.primaryText,
                size = dimens.space18,
            )
        }
    }
}

@Composable
private fun FactCardSample() {
    ProFactCard(modifier = Modifier.padding(ProExpenseTheme.dimensions.screenPadding)) {
        ProFactRow(ProIconGlyph.Calendar, "Date", "Wed · May 20 · 12:30 PM", showDivider = false)
        ProFactRow(ProIconGlyph.Note, "Note", "Lunch with M.", onClick = {})
        ProFactRow(ProIconGlyph.Note, null, "Add a note", onClick = {})
    }
}

@Preview(name = "ProFactCard", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun ProFactCardPreview() {
    ProExpenseTheme { FactCardSample() }
}

@Preview(name = "ProFactCard — dark", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun ProFactCardDarkPreview() {
    ProExpenseTheme(darkTheme = true) { FactCardSample() }
}
