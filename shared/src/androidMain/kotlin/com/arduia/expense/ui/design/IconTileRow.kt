package com.arduia.expense.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** One tile of [ProIconTileRow]. */
data class ProIconTile(
    val label: String,
    val glyph: ProIconGlyph,
)

/** Equal-width tiles with a leading icon and a label; the selected tile is tinted in the primary colour. */
@Composable
fun ProIconTileRow(
    tiles: List<ProIconTile>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val shape = ProExpenseTheme.shapes.searchField

    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(dimens.space8)) {
        tiles.forEachIndexed { index, tile ->
            val selected = index == selectedIndex
            val ink = if (selected) colors.primary else colors.onSurfaceVariant
            Row(
                modifier =
                    Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = dimens.touchTargetMin)
                        .clip(shape)
                        .background(if (selected) colors.primaryTint else colors.paperAlt)
                        .proSelectableClip(
                            selected = selected,
                            onClick = { onSelected(index) },
                            shape = shape,
                            role = Role.RadioButton,
                        ).padding(horizontal = dimens.space8, vertical = dimens.space8),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                ProIcon(glyph = tile.glyph, contentDescription = null, tint = ink)
                Text(
                    text = tile.label,
                    style = ProExpenseTheme.typography.bodySemiBold,
                    color = ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(start = dimens.space4),
                )
            }
        }
    }
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun ProIconTileRowPreview() {
    ProExpenseTheme {
        ProIconTileRow(
            tiles =
                listOf(
                    ProIconTile("Light", ProIconGlyph.Sun),
                    ProIconTile("Dark", ProIconGlyph.Moon),
                    ProIconTile("System", ProIconGlyph.HalfCircle),
                ),
            selectedIndex = 2,
            onSelected = {},
            modifier = Modifier.padding(16.dp).width(360.dp),
        )
    }
}
