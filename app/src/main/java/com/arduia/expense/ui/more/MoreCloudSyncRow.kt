package com.arduia.expense.ui.more

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.feature.sync.ui.CloudReminderUi
import com.arduia.expense.feature.sync.ui.CloudSyncRowUi
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProReminderStrip
import com.arduia.expense.ui.design.ProSwitch
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.design.proOptionRowPadding
import com.arduia.expense.ui.design.proSwitchRow
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/**
 * Cloud sync once an account is connected (REQ-SYNC-3 R37, R40): the row opens the screen, the switch beside it
 * only pauses, and what waits for the user sits under both.
 */
@Composable
internal fun MoreCloudSyncRow(
    icon: ProIconGlyph,
    row: CloudSyncRowUi,
    onClick: () -> Unit,
    onOnlineChange: (Boolean) -> Unit,
    onEnterPin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .proClickable(onClick = onClick, shape = RectangleShape, role = Role.Button)
                        .testTag(CLOUD_SYNC_ROW_TAG)
                        .proOptionRowPadding(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(dimens.space12),
            ) {
                SettingRowIcon(icon)
                Column(Modifier.weight(1f)) {
                    Text(
                        text = row.label,
                        style = ProExpenseTheme.typography.bodyMedium,
                        color = ProExpenseTheme.colors.onSurface,
                    )
                    RowDetail(row.status)
                    RowDetail(row.detail)
                }
            }
            row.online?.let { online ->
                Box(
                    modifier =
                        Modifier
                            .fillMaxHeight()
                            .proSwitchRow(checked = online, onCheckedChange = onOnlineChange)
                            .semantics { contentDescription = row.onlineLabel }
                            .testTag(CLOUD_SYNC_SWITCH_TAG)
                            .padding(start = dimens.space12, end = dimens.space14),
                    contentAlignment = Alignment.Center,
                ) {
                    ProSwitch(checked = online)
                }
            }
        }
        row.reminder?.let { reminder ->
            ProReminderStrip(
                message = reminder.message,
                action = reminder.action,
                onClick = if (reminder.isPin) onEnterPin else onClick,
                modifier =
                    Modifier
                        .padding(start = dimens.space14, end = dimens.space14, bottom = dimens.space14)
                        .testTag(CLOUD_SYNC_REMINDER_TAG),
            )
        }
    }
}

internal const val CLOUD_SYNC_ROW_TAG = "cloud-sync-row"
internal const val CLOUD_SYNC_SWITCH_TAG = "cloud-sync-switch"
internal const val CLOUD_SYNC_REMINDER_TAG = "cloud-sync-reminder"

internal val previewCloudSynced =
    CloudSyncRowUi("Cloud sync", status = "Synced 9:12 AM", online = true, onlineLabel = "Online mode")
internal val previewCloudPaused = previewCloudSynced.copy(status = "Paused", online = false)
internal val previewCloudPin =
    previewCloudSynced.copy(
        status = "Waiting for PIN",
        reminder = CloudReminderUi(isPin = true, message = "Cloud drive requires PIN", action = "Enter PIN"),
    )
internal val previewCloudPermission =
    previewCloudSynced.copy(
        status = "Waiting for permission",
        reminder = CloudReminderUi(isPin = false, message = "Cloud drive needs permission", action = null),
    )

@Preview(name = "Cloud sync row", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Preview(name = "Cloud sync row, 200% font", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, fontScale = 2f)
@Composable
private fun MoreCloudSyncRowPreview() {
    ProExpenseTheme {
        MoreGroupCard(listOf(previewCloudSynced, previewCloudPaused, previewCloudPin, previewCloudPermission)) {
            MoreCloudSyncRow(ProIconGlyph.CloudDrive, it, onClick = {}, onOnlineChange = {}, onEnterPin = {})
        }
    }
}
