package com.arduia.expense.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.shared.R
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** One choice in a card: what it is, what it means, and its switch. The whole row is the switch. */
@Composable
fun ProSwitchItem(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    glyph: ProIconGlyph? = null,
    state: @Composable () -> Unit = {},
    leading: (@Composable () -> Unit)? = glyph?.let { { ProGlyphTile(it) } },
    /** False where turning it on is not possible, so it looks like that. */
    isAvailable: Boolean = true,
) {
    val dimens = ProExpenseTheme.dimensions
    val colors = ProExpenseTheme.colors
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .proSwitchRow(checked = checked, onCheckedChange = onChange, enabled = enabled && isAvailable)
                .padding(dimens.space14),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f)) {
            Text(title, style = ProExpenseTheme.typography.bodySemiBold, color = colors.onSurface)
            Text(subtitle, style = ProExpenseTheme.typography.caption, color = colors.onSurfaceMuted)
            state()
        }
        // Drawn as chosen while Google opens; greyed out, a switch that is on looks off.
        ProSwitch(checked = checked, enabled = isAvailable)
    }
}

/** The same row with something to do instead of a switch: a [trailing] action, or the whole row with [onClick]. */
@Composable
fun ProActionItem(
    title: String,
    subtitle: String,
    glyph: ProIconGlyph,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    val dimens = ProExpenseTheme.dimensions
    val colors = ProExpenseTheme.colors
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .then(
                    if (onClick == null) {
                        Modifier
                    } else {
                        Modifier.proClickable(onClick = onClick, shape = RectangleShape, role = Role.Button)
                    },
                ).padding(dimens.space14),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        ProGlyphTile(glyph)
        Column(Modifier.weight(1f)) {
            Text(title, style = ProExpenseTheme.typography.bodySemiBold, color = colors.onSurface)
            Text(subtitle, style = ProExpenseTheme.typography.caption, color = colors.onSurfaceMuted)
        }
        trailing()
    }
}

@Composable
fun ProItemDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(ProExpenseTheme.colors.line),
    )
}

enum class ProGlyphTone { Info, Good, Attention, Danger }

/** The tinted square with an icon that starts a row in a card. */
@Composable
fun ProGlyphTile(
    glyph: ProIconGlyph,
    tone: ProGlyphTone = ProGlyphTone.Info,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val (fill, ink) =
        when (tone) {
            ProGlyphTone.Info -> colors.primaryTint to colors.onPrimaryTint
            ProGlyphTone.Good -> colors.successTint to colors.success
            ProGlyphTone.Attention -> colors.warningTint to colors.warning
            ProGlyphTone.Danger -> colors.dangerTint to colors.danger
        }
    Box(
        modifier = Modifier.size(dimens.cardIconTile).background(fill, ProExpenseTheme.shapes.tileSmall),
        contentAlignment = Alignment.Center,
    ) {
        ProIcon(glyph = glyph, contentDescription = null, tint = ink, size = dimens.iconBrand)
    }
}

/** What to keep in Google Drive: the same card at first launch and on the Google Drive screen (REQ-SYNC-2 R3, R4). */
@Composable
fun ProDriveChoiceCard(
    profile: Boolean,
    records: Boolean,
    onProfile: (Boolean) -> Unit,
    onRecords: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    profileState: @Composable () -> Unit = {},
    recordsState: @Composable () -> Unit = {},
    /** One more row under the two. */
    below: (@Composable () -> Unit)? = null,
) {
    ProCard(modifier = modifier.fillMaxWidth(), padding = 0.dp) {
        Column {
            ProSwitchItem(
                title = stringResource(R.string.drive_item_profile),
                subtitle = stringResource(R.string.drive_item_profile_line),
                checked = profile,
                onChange = onProfile,
                enabled = enabled,
                glyph = ProIconGlyph.User,
                modifier = Modifier.testTag("drive-profile"),
                state = profileState,
            )
            ProItemDivider()
            ProSwitchItem(
                title = stringResource(R.string.drive_item_records),
                subtitle = stringResource(R.string.drive_item_records_line),
                checked = records,
                onChange = onRecords,
                enabled = enabled,
                glyph = ProIconGlyph.Journal,
                modifier = Modifier.testTag("drive-records"),
                state = recordsState,
            )
            below?.let {
                ProItemDivider()
                it()
            }
        }
    }
}

@Preview(name = "Drive choices", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun DriveChoiceCardPreview() {
    ProExpenseTheme {
        Column(
            Modifier.padding(ProExpenseTheme.dimensions.screenPadding),
            verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space12),
        ) {
            ProDriveChoiceCard(profile = true, records = true, onProfile = {}, onRecords = {}, below = {
                ProActionItem("Protected", "Locked with your Google account", ProIconGlyph.Lock) {
                    ProInlineTextAction(text = "Add PIN", onClick = {})
                }
            })
            ProDriveChoiceCard(profile = false, records = true, onProfile = {}, onRecords = {}, enabled = false)
        }
    }
}
