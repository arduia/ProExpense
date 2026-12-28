package com.arduia.expense.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.shared.R
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

enum class ProAlertTone {
    Info,

    /** Something is left to do and nothing is wrong: the look of a card, only its icon is amber. */
    Reminder,
    Warning,
    Danger,
}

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
    onDismiss: (() -> Unit)? = null,
) {
    val dimens = ProExpenseTheme.dimensions
    val shape = ProExpenseTheme.shapes.card
    val look = alertLook(tone)
    val stacked = LocalDensity.current.fontScale >= ALERT_BANNER_STACK_FONT_SCALE
    val boxModifier =
        modifier
            .fillMaxWidth()
            .background(look.background, shape)
            .then(look.outline?.let { Modifier.border(1.dp, it, shape) } ?: Modifier)
            .padding(start = dimens.space16, end = if (onDismiss == null) dimens.space16 else dimens.space4)
            .padding(vertical = dimens.space10)
            .semantics { liveRegion = LiveRegionMode.Polite }
    val messageRow: @Composable (Modifier) -> Unit = { BannerMessage(message, tone, look, it) }
    // A banner without an action is a plain notice; the screen's own button carries the action.
    val action: @Composable () -> Unit = {
        actionLabel?.let { ProTextAction(text = it, onClick = onAction, style = look.actionStyle, color = look.action) }
    }
    if (stacked) {
        Column(modifier = boxModifier, verticalArrangement = Arrangement.spacedBy(dimens.space4)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                messageRow(Modifier.weight(1f))
                onDismiss?.let { BannerClose(it) }
            }
            // The label of a reminder's action starts where its message starts; the action has its own space8 inside.
            val textStart = dimens.iconNav + dimens.space12 - dimens.space8
            val actionStart = if (tone == ProAlertTone.Reminder) textStart else 0.dp
            if (actionLabel != null) Box(Modifier.padding(start = actionStart)) { action() }
        }
    } else {
        Row(modifier = boxModifier, verticalAlignment = Alignment.CenterVertically) {
            messageRow(Modifier.weight(1f).padding(end = if (actionLabel == null) 0.dp else dimens.space12))
            action()
            onDismiss?.let { BannerClose(it) }
        }
    }
}

@Composable
private fun BannerMessage(
    text: String,
    tone: ProAlertTone,
    look: AlertLook,
    modifier: Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space12),
    ) {
        ProIcon(
            glyph = if (tone == ProAlertTone.Info) ProIconGlyph.People else ProIconGlyph.Warning,
            contentDescription = null,
            tint = look.icon,
        )
        Text(
            text = text,
            style = ProExpenseTheme.typography.bodyMedium,
            color = look.text,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun BannerClose(onDismiss: () -> Unit) {
    ProIcon(
        glyph = ProIconGlyph.Close,
        contentDescription = stringResource(R.string.close),
        tint = ProExpenseTheme.colors.muted,
        modifier = Modifier.proIconClickable(onClick = onDismiss),
    )
}

private class AlertLook(
    val background: Color,
    val text: Color,
    val action: Color,
    val actionStyle: TextStyle,
    val icon: Color = text,
    val outline: Color? = null,
)

@Composable
private fun alertLook(tone: ProAlertTone): AlertLook {
    val colors = ProExpenseTheme.colors
    val typography = ProExpenseTheme.typography
    return when (tone) {
        ProAlertTone.Info -> AlertLook(colors.primaryTint, colors.primaryText, colors.primary, typography.navAction)
        ProAlertTone.Reminder ->
            AlertLook(
                background = colors.surface,
                text = colors.onSurface,
                action = colors.primaryText,
                actionStyle = typography.bodyBold,
                icon = colors.warning,
                outline = colors.line,
            )
        ProAlertTone.Warning -> AlertLook(colors.warningTint, colors.warning, colors.primary, typography.navAction)
        ProAlertTone.Danger -> AlertLook(colors.dangerTint, colors.danger, colors.primary, typography.navAction)
    }
}

/**
 * A reminder set into the row it belongs to. All of it is one target; [action] names what a tap does, and
 * without one an arrow says that the row's own screen opens.
 */
@Composable
fun ProReminderStrip(
    message: String,
    action: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val stacked = LocalDensity.current.fontScale >= ALERT_BANNER_STACK_FONT_SCALE
    val actionText: @Composable () -> Unit = {
        action?.let { Text(it, style = typography.captionBold, color = colors.primaryText) }
    }
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(ProExpenseTheme.shapes.tileSmall)
                .background(colors.surfaceInset)
                .proClickable(onClick = onClick, shape = ProExpenseTheme.shapes.tileSmall, role = Role.Button)
                .padding(horizontal = dimens.space12, vertical = dimens.space14),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space8),
    ) {
        ProIcon(ProIconGlyph.Warning, null, tint = colors.warning, size = dimens.iconInline)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(dimens.space4)) {
            Text(message, style = typography.caption, color = colors.onSurface)
            if (stacked) actionText()
        }
        when {
            action == null -> ProIcon(ProIconGlyph.ChevronRight, null, tint = colors.muted, size = dimens.iconInline)
            !stacked -> actionText()
        }
    }
}

@Preview(name = "Reminder strip", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Preview(name = "Reminder strip — 200% font", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, fontScale = 2f)
@Composable
private fun ReminderStripPreview() {
    ProExpenseTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ProReminderStrip("Cloud drive requires PIN", "Enter PIN", {})
            ProReminderStrip("Cloud drive needs permission", null, {})
        }
    }
}

@Preview(name = "Alert banner — reminder", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Preview(name = "Alert banner — reminder, 200% font", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, fontScale = 2f)
@Composable
private fun AlertBannerReminderPreview() {
    ProExpenseTheme {
        ProAlertBanner(
            message = "Cloud drive requires PIN",
            tone = ProAlertTone.Reminder,
            actionLabel = "Enter PIN",
            onAction = {},
            modifier = Modifier.padding(16.dp),
            onDismiss = {},
        )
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
