package com.arduia.expense.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProExpenseTheme

/** Icon plus word, never colour alone: green check when [positive], warning cross otherwise. */
@Composable
fun ProStatePill(
    label: String,
    positive: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val background = if (positive) colors.successTint else colors.warningTint
    val content = if (positive) colors.success else colors.warning
    Row(
        modifier =
            modifier
                .clip(ProExpenseTheme.shapes.chip)
                .background(background)
                .padding(horizontal = dimens.space10, vertical = dimens.space4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space4),
    ) {
        ProIcon(
            glyph = if (positive) ProIconGlyph.Check else ProIconGlyph.Close,
            contentDescription = null,
            tint = content,
            size = dimens.iconInline,
        )
        Text(text = label, style = ProExpenseTheme.typography.captionMedium, color = content)
    }
}

/** A tappable status card: lock-style tile, title, one-line description, state pill and chevron. */
@Composable
fun ProStatusBanner(
    title: String,
    description: String,
    pillLabel: String,
    pillPositive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    glyph: ProIconGlyph = ProIconGlyph.Lock,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    ProCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimens.space12),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(dimens.space38)
                        .clip(ProExpenseTheme.shapes.tile)
                        .background(colors.primaryTint),
                contentAlignment = Alignment.Center,
            ) {
                ProIcon(glyph = glyph, contentDescription = null, tint = colors.primary, size = dimens.iconInline)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = typography.bodySemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(text = description, style = typography.caption, color = colors.onSurfaceMuted, maxLines = 2)
            }
            ProStatePill(label = pillLabel, positive = pillPositive)
            ProIcon(
                glyph = ProIconGlyph.ChevronRight,
                contentDescription = null,
                tint = colors.onSurfaceMuted,
                size = dimens.iconInline,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun StatusBannerOnlinePreview() {
    ProExpenseTheme {
        ProStatusBanner("Local", "Everything stays on this device", "Online", true, {}, Modifier.padding(16.dp))
    }
}

@Preview(showBackground = true)
@Composable
private fun StatusBannerOfflineDarkPreview() {
    ProExpenseTheme(darkTheme = true) {
        ProStatusBanner("Local", "Offline: cloud sync is paused", "Offline", false, {}, Modifier.padding(16.dp))
    }
}
