package com.arduia.expense.feature.sync.ui

import androidx.compose.foundation.layout.Arrangement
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
import com.arduia.expense.ui.design.ProDriveChoiceCard
import com.arduia.expense.ui.design.ProItemDivider
import com.arduia.expense.ui.design.ProSwitchItem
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
    ProDriveChoiceCard(
        profile = profile.on,
        records = records.on,
        onProfile = onProfile,
        onRecords = onRecords,
        modifier = modifier,
        enabled = enabled,
        profileState = { StateLine(profile.line, profileLineText(profile.line), detail = null) },
        recordsState = {
            StateLine(records.line, recordsLineText(records.line, lastSync), recordsDetailText(records, lastSync))
        },
    )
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
            ProSwitchItem(
                title = stringResource(R.string.drive_auto),
                subtitle = stringResource(R.string.drive_auto_line),
                checked = autoEnabled,
                onChange = onAuto,
                modifier = Modifier.testTag("drive-auto"),
            )
            if (autoEnabled) {
                ProItemDivider()
                ProSwitchItem(
                    title = stringResource(R.string.drive_wifi),
                    subtitle = stringResource(R.string.drive_wifi_line),
                    checked = wifiOnly,
                    onChange = onWifiOnly,
                    modifier = Modifier.testTag("drive-wifi"),
                )
            }
        }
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
