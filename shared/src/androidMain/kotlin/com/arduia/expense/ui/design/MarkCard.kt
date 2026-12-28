package com.arduia.expense.ui.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.shared.R
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

enum class ProMark { GoogleDrive, Busy, Done, Warning, Lock }

/** One line of standing in a card: what it is or how it goes, in a mark, a title and a line. */
@Composable
fun ProMarkCard(
    mark: ProMark,
    title: String,
    line: String,
    modifier: Modifier = Modifier,
    /** Rows that belong to the same thing, under a divider of their own. */
    below: @Composable () -> Unit = {},
    trailing: @Composable () -> Unit = {},
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.card
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(BorderStroke(1.dp, colors.line), shape),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(dimens.space14),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimens.space12),
        ) {
            MarkTile(mark)
            Column(Modifier.weight(1f)) {
                Text(title, style = typography.bodySemiBold, color = colors.onSurface)
                Text(line, style = typography.caption, color = colors.onSurfaceMuted)
            }
            trailing()
        }
        below()
    }
}

@Composable
private fun MarkTile(mark: ProMark) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val shape = ProExpenseTheme.shapes.tileSmall
    val fill =
        when (mark) {
            // White in the dark theme too, as Google asks for its icon.
            ProMark.GoogleDrive -> Color.White
            ProMark.Busy, ProMark.Lock -> colors.primaryTint
            ProMark.Done -> colors.successTint
            ProMark.Warning -> colors.warningTint
        }
    val outline = if (mark == ProMark.GoogleDrive) Modifier.border(BorderStroke(1.dp, colors.line), shape) else Modifier
    Box(
        modifier = Modifier.size(dimens.cardIconTile).background(fill, shape).then(outline),
        contentAlignment = Alignment.Center,
    ) {
        when (mark) {
            ProMark.GoogleDrive ->
                Image(painterResource(R.drawable.ic_brand_google_drive), null, Modifier.size(dimens.iconNav))
            ProMark.Busy ->
                CircularProgressIndicator(
                    modifier = Modifier.size(dimens.iconInline),
                    color = colors.onPrimaryTint,
                    strokeWidth = 2.dp,
                )
            ProMark.Lock -> ProIcon(ProIconGlyph.Lock, null, tint = colors.onPrimaryTint, size = dimens.iconBrand)
            ProMark.Done -> ProIcon(ProIconGlyph.Check, null, tint = colors.success, size = dimens.iconNav)
            ProMark.Warning -> ProIcon(ProIconGlyph.Alert, null, tint = colors.warning, size = dimens.iconNav)
        }
    }
}

@Preview(name = "Mark card — every mark", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun ProMarkCardPreview() {
    ProExpenseTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ProMark.entries.forEach { ProMarkCard(it, title = "maya@example.com", line = "One line below") }
        }
    }
}
