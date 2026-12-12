package com.arduia.expense.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

enum class ProAlertTone { Info, Warning, Danger }

/** Font scale from which the action moves under the message instead of squeezing it (spec 03 stress). */
internal const val ALERT_BANNER_STACK_FONT_SCALE = 1.3f

/** A toned one-message banner with a single text action (the budget banner, REQ-PRD-1 R21). */
@Composable
fun ProAlertBanner(
    message: String,
    tone: ProAlertTone,
    actionLabel: String?,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    val (background, foreground) = alertToneColors(tone)
    val stacked = LocalDensity.current.fontScale >= ALERT_BANNER_STACK_FONT_SCALE
    val boxModifier =
        modifier
            .fillMaxWidth()
            .background(background, ProExpenseTheme.shapes.card)
            .padding(horizontal = dimens.space16, vertical = dimens.space10)
            .semantics { liveRegion = LiveRegionMode.Polite }
    val icon: @Composable () -> Unit = {
        ProIcon(
            glyph =
                if (tone ==
                    ProAlertTone.Info
                ) {
                    ProIconGlyph.People
                } else {
                    ProIconGlyph.Warning
                },
            contentDescription = null,
            tint = foreground,
        )
    }
    val text: @Composable (Modifier) -> Unit = { textModifier ->
        Text(
            text = message,
            style = ProExpenseTheme.typography.bodyMedium,
            color = foreground,
            modifier = textModifier,
        )
    }
    // A banner without an action is a plain notice; the screen's own button carries the action.
    val action: @Composable () -> Unit = {
        actionLabel?.let { ProTextAction(text = it, onClick = onAction, color = ProExpenseTheme.colors.primary) }
    }
    if (stacked) {
        Column(modifier = boxModifier, verticalArrangement = Arrangement.spacedBy(dimens.space4)) {
            Row(horizontalArrangement = Arrangement.spacedBy(dimens.space12)) {
                icon()
                text(Modifier.weight(1f))
            }
            if (actionLabel != null) action()
        }
    } else {
        Row(
            modifier = boxModifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimens.space12),
        ) {
            icon()
            text(Modifier.weight(1f))
            action()
        }
    }
}

@Composable
private fun alertToneColors(tone: ProAlertTone): Pair<Color, Color> {
    val colors = ProExpenseTheme.colors
    return when (tone) {
        ProAlertTone.Info -> colors.primaryTint to colors.primaryText
        ProAlertTone.Warning -> colors.warningTint to colors.warning
        ProAlertTone.Danger -> colors.dangerTint to colors.danger
    }
}

@Preview(name = "Alert banner — warning", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun AlertBannerWarningPreview() {
    ProExpenseTheme {
        ProAlertBanner(
            message = "You've used 85% of this month's budget",
            tone = ProAlertTone.Warning,
            actionLabel = "View",
            onAction = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(name = "Alert banner — info", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun AlertBannerInfoPreview() {
    ProExpenseTheme {
        ProAlertBanner(
            message = "Sounds like a split between 4 people",
            tone = ProAlertTone.Info,
            actionLabel = "Split it",
            onAction = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(name = "Alert banner — danger", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun AlertBannerDangerPreview() {
    ProExpenseTheme {
        ProAlertBanner(
            message = "This month's budget is used up: $142.00 of $130.00",
            tone = ProAlertTone.Danger,
            actionLabel = "View",
            onAction = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(
    name = "Alert banner — 130% font",
    showBackground = true,
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    fontScale = 1.3f,
)
@Composable
private fun AlertBannerLargeFontPreview() {
    ProExpenseTheme {
        ProAlertBanner(
            message = "You've used 85% of this month's budget",
            tone = ProAlertTone.Warning,
            actionLabel = "View",
            onAction = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
