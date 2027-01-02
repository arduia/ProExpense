package com.arduia.expense.ui.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** From here on a text beside the title leaves it too little room. */
private const val LARGE_TEXT = 1.3f

/** What starts a [ProStatusRow]. */
data class ProRowTile(
    val glyph: ProIconGlyph,
    val tone: ProGlyphTone = ProGlyphTone.Info,
)

/** The one thing to do about a row; it is a text, so the row itself does nothing. */
data class ProRowAction(
    val text: String,
    val onClick: () -> Unit,
    val modifier: Modifier = Modifier,
)

/**
 * How something stands, as a row in a card: tile, title and one line. It ends with a chevron when the whole row
 * leads somewhere ([onClick]), or with one blue [action], never with both.
 */
@Composable
fun ProStatusRow(
    title: String,
    line: String?,
    modifier: Modifier = Modifier,
    tile: ProRowTile? = null,
    action: ProRowAction? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val dimens = ProExpenseTheme.dimensions
    val isActionBelow = LocalDensity.current.fontScale >= LARGE_TEXT
    val asButton =
        if (onClick == null) {
            Modifier.semantics(mergeDescendants = action == null) {}
        } else {
            Modifier.proClickable(onClick = onClick, shape = RectangleShape, role = Role.Button)
        }
    Row(
        modifier = modifier.fillMaxWidth().then(asButton).padding(dimens.space14),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        tile?.let { ProGlyphTile(it.glyph, it.tone) }
        Column(Modifier.weight(1f)) {
            Text(title, style = ProExpenseTheme.typography.bodySemiBold, color = ProExpenseTheme.colors.onSurface)
            line?.let {
                Text(it, style = ProExpenseTheme.typography.caption, color = ProExpenseTheme.colors.onSurfaceMuted)
            }
            if (action != null && isActionBelow) RowAction(action, Modifier.padding(top = dimens.space8))
        }
        if (action != null && !isActionBelow) RowAction(action)
        trailing?.invoke()
        if (onClick != null) {
            ProIcon(
                glyph = ProIconGlyph.ChevronRight,
                contentDescription = null,
                tint = ProExpenseTheme.colors.primaryText,
                size = dimens.iconBrand,
            )
        }
    }
}

@Composable
private fun RowAction(
    action: ProRowAction,
    modifier: Modifier = Modifier,
) {
    ProInlineTextAction(action.text, action.onClick, modifier.then(action.modifier))
}

/** The card around one or more rows, under its small blue [label]. */
@Composable
fun ProRowSection(
    label: String?,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space8)) {
        label?.let {
            Text(it, style = ProExpenseTheme.typography.eyebrow, color = ProExpenseTheme.colors.primaryText)
        }
        ProCard(Modifier.fillMaxWidth(), padding = 0.dp) { Column(content = content) }
    }
}

@Composable
private fun StatusRowsSample() {
    Column(
        Modifier.padding(ProExpenseTheme.dimensions.screenPadding),
        verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space16),
    ) {
        ProRowSection("KEEP IT SAFE") {
            ProStatusRow(
                "Only on this phone",
                "Save a backup to keep it",
                tile = ProRowTile(ProIconGlyph.Exclaim, ProGlyphTone.Attention),
                onClick = {},
            )
            ProItemDivider()
            ProStatusRow(
                "Enter your Drive PIN",
                "It opens your saved account",
                tile = ProRowTile(ProIconGlyph.Exclaim, ProGlyphTone.Attention),
                action = ProRowAction("Enter", {}),
            )
            ProItemDivider()
            ProStatusRow("Kept", "Saved just now", tile = ProRowTile(ProIconGlyph.Check, ProGlyphTone.Good), onClick = {})
        }
        ProRowSection(null) { ProStatusRow("Sign out", "maya@example.com", onClick = {}) }
    }
}

@Preview(name = "Status rows", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun StatusRowsPreview() {
    ProExpenseTheme { StatusRowsSample() }
}

@Preview(name = "Status rows, large text", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, fontScale = 2f)
@Composable
private fun StatusRowsLargePreview() {
    ProExpenseTheme { StatusRowsSample() }
}
