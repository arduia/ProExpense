package com.arduia.expense.feature.sync.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.sync.DriveItem
import com.arduia.expense.feature.sync.DriveLine
import com.arduia.expense.feature.sync.LastSync
import com.arduia.expense.feature.sync.R
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProSwitch
import com.arduia.expense.ui.design.proSwitchRow
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** Profile and Records, each with its own switch; the same card before and after signing in (REQ-SYNC-2 R3). */
@Composable
internal fun DriveItemsCard(
    profile: DriveItem,
    records: DriveItem,
    onProfile: (Boolean) -> Unit,
    onRecords: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    lastSync: LastSync? = null,
    enabled: Boolean = true,
) {
    ProCard(modifier = modifier.fillMaxWidth(), padding = 0.dp) {
        Column {
            SwitchRow(
                title = R.string.drive_item_profile,
                subtitle = R.string.drive_item_profile_line,
                checked = profile.on,
                onChange = onProfile,
                enabled = enabled,
                glyph = ProIconGlyph.User,
                modifier = Modifier.testTag("drive-profile"),
            ) { StateLine(profile.line, profileLineText(profile.line), detail = null) }
            RowDivider()
            SwitchRow(
                title = R.string.drive_item_records,
                subtitle = R.string.drive_item_records_line,
                checked = records.on,
                onChange = onRecords,
                enabled = enabled,
                glyph = ProIconGlyph.Journal,
                modifier = Modifier.testTag("drive-records"),
            ) { StateLine(records.line, recordsLineText(records.line, lastSync), recordsDetailText(records, lastSync)) }
        }
    }
}

/** When records are sent; only shown while records are kept in Drive. */
@Composable
internal fun RecordSettingsCard(
    autoEnabled: Boolean,
    wifiOnly: Boolean,
    onAuto: (Boolean) -> Unit,
    onWifiOnly: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    ProCard(modifier = modifier.fillMaxWidth(), padding = 0.dp) {
        Column {
            SwitchRow(
                title = R.string.drive_auto,
                subtitle = R.string.drive_auto_line,
                checked = autoEnabled,
                onChange = onAuto,
                modifier = Modifier.testTag("drive-auto"),
            )
            if (autoEnabled) {
                RowDivider()
                SwitchRow(
                    title = R.string.drive_wifi,
                    subtitle = R.string.drive_wifi_line,
                    checked = wifiOnly,
                    onChange = onWifiOnly,
                    modifier = Modifier.testTag("drive-wifi"),
                )
            }
        }
    }
}

@Composable
private fun RowDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(ProExpenseTheme.colors.line),
    )
}

@Composable
private fun SwitchRow(
    @StringRes title: Int,
    @StringRes subtitle: Int,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    glyph: ProIconGlyph? = null,
    state: @Composable () -> Unit = {},
) {
    val dimens = ProExpenseTheme.dimensions
    val colors = ProExpenseTheme.colors
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .proSwitchRow(checked = checked, onCheckedChange = onChange, enabled = enabled)
                .padding(dimens.space14),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        glyph?.let { ItemTile(it) }
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), style = ProExpenseTheme.typography.bodySemiBold, color = colors.onSurface)
            Text(stringResource(subtitle), style = ProExpenseTheme.typography.caption, color = colors.onSurfaceMuted)
            state()
        }
        // Drawn as chosen while Google opens; greyed out, a switch that is on looks off.
        ProSwitch(checked = checked)
    }
}

@Composable
private fun ItemTile(glyph: ProIconGlyph) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Box(
        modifier = Modifier.size(dimens.cardIconTile).background(colors.primaryTint, ProExpenseTheme.shapes.tileSmall),
        contentAlignment = Alignment.Center,
    ) {
        ProIcon(glyph = glyph, contentDescription = null, tint = colors.onPrimaryTint, size = dimens.iconBrand)
    }
}

/** The one place a row says how it goes; its colour never says anything the words do not. */
@Composable
private fun StateLine(
    line: DriveLine,
    text: String?,
    detail: String?,
) {
    if (text == null) return
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val ink = line.ink
    Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimens.space6),
        ) {
            if (line.isBusy) {
                CircularProgressIndicator(Modifier.size(dimens.iconChipLeading), color = ink, strokeWidth = 2.dp)
            }
            Text(text = text, style = typography.captionSemiBold, color = ink)
        }
        detail?.let { Text(it, style = typography.caption, color = ProExpenseTheme.colors.onSurfaceMuted) }
    }
}

private val DriveLine.ink: Color
    @Composable
    get() =
        when (this) {
            DriveLine.DONE -> ProExpenseTheme.colors.success
            DriveLine.ASKING, DriveLine.WORKING -> ProExpenseTheme.colors.primaryText
            DriveLine.NONE, DriveLine.NOT_YET, DriveLine.PAUSED -> ProExpenseTheme.colors.onSurfaceVariant
            else -> ProExpenseTheme.colors.warning
        }

@Preview(name = "Drive items — every line", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun DriveItemsPreview() {
    ProExpenseTheme {
        Column(
            Modifier.padding(ProExpenseTheme.dimensions.screenPadding),
            verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space12),
        ) {
            DriveLine.entries.forEach {
                val item = DriveItem(on = it != DriveLine.NONE, line = it)
                val lastSync = LastSync(System.currentTimeMillis(), sent = 1, received = 2, isFirst = false)
                DriveItemsCard(item, item, {}, {}, lastSync = lastSync)
            }
            RecordSettingsCard(autoEnabled = true, wifiOnly = true, onAuto = {}, onWifiOnly = {})
        }
    }
}
