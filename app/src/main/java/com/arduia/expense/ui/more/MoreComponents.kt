package com.arduia.expense.ui.more

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.design.GlitchText
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.proBoundedRipple
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.design.proOptionRowPadding
import com.arduia.expense.ui.preview.MoreFeatureRowUi
import com.arduia.expense.ui.preview.MoreProfileUi
import com.arduia.expense.ui.preview.MoreSettingKind
import com.arduia.expense.ui.preview.MoreSettingRowUi
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.centeredGlyph

private const val LABEL_MAX_LINES = 2
private const val STACKED_VALUE_FONT_SCALE = 1.5f

/**
 * [glass] renders the canvas's on-gradient treatment (translucent white surface, white text) for
 * placement inside [com.arduia.expense.ui.design.ProGradientHeader] — the only current call site
 * (More hub). Default (card) styling is kept for any future non-gradient placement.
 */
@Composable
fun MoreProfileCard(
    profile: MoreProfileUi,
    modifier: Modifier = Modifier,
    glass: Boolean = false,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val surfaceColor = if (glass) Color.White.copy(alpha = 0.12f) else colors.surface
    val borderColor = if (glass) Color.White.copy(alpha = 0.18f) else colors.line
    val avatarBg = if (glass) Color.White else colors.primaryTint
    val nameColor = if (glass) Color.White else colors.onSurface
    val subtitleColor = if (glass) Color.White.copy(alpha = 0.75f) else colors.onSurfaceMuted

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(ProExpenseTheme.shapes.card)
                .border(BorderStroke(1.dp, borderColor), ProExpenseTheme.shapes.card)
                .background(surfaceColor)
                .padding(dimens.space14),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        Box(
            modifier =
                Modifier
                    .size(dimens.iconBadge)
                    .clip(CircleShape)
                    .background(avatarBg),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = profile.initial,
                style = typography.bodySemiBold.centeredGlyph(),
                color = colors.primaryText,
                textAlign = TextAlign.Center,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            GlitchText(
                text = profile.name,
                style = typography.bodySemiBold,
                color = nameColor,
                playbackKey = profile.name,
            )
            Text(
                text = profile.subtitle,
                style = typography.caption,
                color = subtitleColor,
                modifier = Modifier.padding(top = dimens.space2),
            )
        }
    }
}

@Composable
fun <T> MoreGroupCard(
    items: List<T>,
    modifier: Modifier = Modifier,
    row: @Composable (T) -> Unit,
) {
    val colors = ProExpenseTheme.colors

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(ProExpenseTheme.shapes.card)
                .border(BorderStroke(1.dp, colors.line), ProExpenseTheme.shapes.card)
                .background(colors.surface),
    ) {
        items.forEachIndexed { index, item ->
            if (index > 0) MoreRowDivider()
            row(item)
        }
    }
}

@Composable
private fun MoreRowDivider() {
    val colors = ProExpenseTheme.colors
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.lineSoft),
    )
}

@Composable
fun MoreFeatureRow(
    feature: MoreFeatureRowUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .proClickable(onClick = onClick, shape = androidx.compose.ui.graphics.RectangleShape)
                .padding(dimens.space14),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        Box(
            modifier =
                Modifier
                    .size(dimens.quickAccessIconSize)
                    .clip(ProExpenseTheme.shapes.tile)
                    .background(colors.primaryTint),
            contentAlignment = Alignment.Center,
        ) {
            ProIcon(
                glyph = feature.icon,
                contentDescription = null,
                tint = colors.primary,
                size = dimens.iconInline + 4.dp,
            )
        }
        Text(
            text = feature.label,
            style = typography.bodySemiBold,
            color = colors.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        ProIcon(
            glyph = ProIconGlyph.ChevronRight,
            contentDescription = null,
            tint = colors.muted,
            size = dimens.iconInline,
        )
    }
}

@Composable
fun MoreSettingRow(
    setting: MoreSettingRowUi,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val isNav = setting.kind == MoreSettingKind.Nav
    // A disabled Toggle row (e.g. Biometric on a device without biometric hardware) still needs
    // to catch a tap so it can explain why it's blocked — Switch(enabled = false) swallows touches.
    val isRowClickable = isNav || !setting.enabled

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .then(
                    when {
                        isRowClickable ->
                            Modifier.proClickable(
                                onClick = onClick,
                                shape = androidx.compose.ui.graphics.RectangleShape,
                            )
                        // The whole row is the switch's target, so the Switch itself needs no 48dp
                        // floor and the row keeps its siblings' height (REQ-NOTIF-1 R3).
                        setting.kind == MoreSettingKind.Toggle ->
                            Modifier.toggleable(
                                value = setting.toggleOn,
                                onValueChange = onToggle,
                                role = Role.Switch,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = proBoundedRipple(),
                            )
                        else -> Modifier
                    },
                ).proOptionRowPadding()
                .alpha(if (setting.enabled) 1f else 0.5f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        Box(
            modifier =
                Modifier
                    .size(dimens.quickAccessIconSize)
                    .clip(CircleShape)
                    .background(colors.paperAlt),
            contentAlignment = Alignment.Center,
        ) {
            ProIcon(
                glyph = setting.icon,
                contentDescription = null,
                tint = colors.onSurfaceMuted,
                size = dimens.iconInline,
            )
        }
        // At large text the value can't share the line, so it moves under the label instead of
        // squeezing it to an ellipsis ("Goo…"); the label may wrap to keep its meaning.
        val stackValue = setting.value != null && LocalDensity.current.fontScale >= STACKED_VALUE_FONT_SCALE
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = setting.label,
                style = typography.bodyMedium,
                color = colors.onSurface,
                maxLines = LABEL_MAX_LINES,
                overflow = TextOverflow.Ellipsis,
            )
            if (stackValue && setting.value != null) {
                Text(
                    text = setting.value,
                    style = typography.monoFigure,
                    color = colors.onSurfaceMuted,
                )
            }
        }
        when (setting.kind) {
            MoreSettingKind.Toggle ->
                Switch(
                    checked = setting.toggleOn,
                    onCheckedChange = null,
                    enabled = setting.enabled,
                    colors =
                        SwitchDefaults.colors(
                            checkedThumbColor = colors.onPrimaryWarm,
                            checkedTrackColor = colors.primary,
                            uncheckedThumbColor = colors.surface,
                            uncheckedTrackColor = colors.lineStrong,
                            uncheckedBorderColor = colors.lineStrong,
                        ),
                )
            else -> {
                if (setting.value != null && !stackValue) {
                    Text(
                        text = setting.value,
                        style = typography.monoFigure,
                        color = colors.onSurfaceMuted,
                    )
                }
                if (isNav) {
                    ProIcon(
                        glyph = ProIconGlyph.ChevronRight,
                        contentDescription = null,
                        tint = colors.muted,
                        size = dimens.iconInline,
                    )
                }
            }
        }
    }
}
