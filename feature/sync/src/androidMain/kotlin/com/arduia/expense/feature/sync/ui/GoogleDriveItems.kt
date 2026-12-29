package com.arduia.expense.feature.sync.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.sync.CloudStatus
import com.arduia.expense.feature.sync.DriveItem
import com.arduia.expense.feature.sync.DriveLine
import com.arduia.expense.feature.sync.GoogleDriveUiState
import com.arduia.expense.feature.sync.LastSync
import com.arduia.expense.feature.sync.LockInfo
import com.arduia.expense.feature.sync.R
import com.arduia.expense.feature.sync.settledCloudStatus
import com.arduia.expense.ui.design.ProActionItem
import com.arduia.expense.ui.design.ProBar
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProDriveChoiceCard
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProInlineTextAction
import com.arduia.expense.ui.design.ProItemDivider
import com.arduia.expense.ui.design.ProSwitchItem
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** The records as Drive has them, and whether that is everything on this phone. */
internal data class SignedInRecords(
    val drive: GoogleDriveUiState.SignedIn,
    val cloud: CloudStatus,
)

/** Profile and Records, each with its own switch; the same card before and after signing in (REQ-SYNC-2 R3). */
@Composable
internal fun DriveItemsCard(
    profile: DriveItem,
    records: DriveItem,
    onProfile: (Boolean) -> Unit,
    onRecords: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    /** How the records go; null before there is an account. */
    signedIn: SignedInRecords? = null,
    onPin: () -> Unit = {},
) {
    ProDriveChoiceCard(
        profile = profile.on,
        records = records.on,
        onProfile = onProfile,
        onRecords = onRecords,
        modifier = modifier,
        enabled = enabled,
        profileState = { StateLine(profile.line, profileLineText(profile.line), detail = null) },
        recordsState = { signedIn?.let { RecordsState(it) } },
        below = signedIn?.drive?.lockRow?.let { row -> { ProtectedRow(row, onPin) } },
    )
}

/** While the copy is on its way or being moved, one bar says so and nothing else turns (REQ-SYNC-3 R8). */
@Composable
private fun RecordsState(records: SignedInRecords) {
    val state = records.drive
    val restore = state.restore
    val percent = state.updatePercent
    val colors = ProExpenseTheme.colors
    val text = recordsText(state) ?: return
    when {
        percent != null ->
            BarState(text, colors.onSurfaceMuted, percent / PERCENT, stringResource(R.string.drive_update_once))
        restore != null ->
            BarState(
                text = text,
                ink = if (restore.ready.isEmpty()) colors.onSurfaceMuted else colors.success,
                fraction = restore.ready.size / restore.total.coerceAtLeast(1).toFloat(),
                detail = stringResource(R.string.drive_restore_older, restore.ready.size, restore.total),
            )
        // "Synced" would not be true for what was changed since (REQ-SYNC-4 R17).
        state.records.line == DriveLine.DONE && !state.hasDamage && records.cloud != CloudStatus.Synced ->
            lastSyncedText(state.lastSync)?.let {
                Text(it, style = ProExpenseTheme.typography.caption, color = colors.onSurfaceMuted)
            }
        else -> {
            val line = if (state.hasDamage) DriveLine.UNREADABLE else state.records.line
            StateLine(line, text, recordsDetailText(state.records, state.lastSync, state.hasDamage))
        }
    }
}

@Composable
private fun BarState(
    text: String,
    ink: Color,
    fraction: Float,
    detail: String,
) {
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(dimens.space6)) {
        Text(
            text = text,
            style = typography.captionSemiBold,
            color = ink,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        ProBar(fraction = fraction, height = dimens.space6)
        Text(detail, style = typography.caption, color = ProExpenseTheme.colors.onSurfaceMuted)
    }
}

/** What keeps the records shut, and what can be done about it now. */
internal enum class LockRow(
    @StringRes val line: Int,
    @StringRes val action: Int?,
) {
    ACCOUNT(R.string.drive_protected_account, R.string.drive_protected_add),
    PIN(R.string.drive_protected_pin, R.string.drive_protected_change),
    PIN_NEEDED(R.string.drive_protected_waiting, null),
    WORKING(R.string.drive_protected_working, null),
}

/** Null while there is nothing to say: records are off, or this phone does not know the copy yet. */
internal val GoogleDriveUiState.SignedIn.lockRow: LockRow?
    get() =
        when {
            !records.on || !hasRecordSettings -> null
            updatePercent != null -> LockRow.WORKING
            pinNeeded -> LockRow.PIN_NEEDED
            else -> lock?.let { if (it.hasPin) LockRow.PIN else LockRow.ACCOUNT }
        }

@Composable
private fun ProtectedRow(
    row: LockRow,
    onPin: () -> Unit,
) {
    ProActionItem(
        title = stringResource(R.string.drive_protected),
        subtitle = stringResource(row.line),
        glyph = ProIconGlyph.Lock,
        modifier = Modifier.testTag("drive-protected"),
    ) {
        row.action?.let {
            ProInlineTextAction(text = stringResource(it), onClick = onPin, modifier = Modifier.testTag("drive-pin"))
        }
    }
}

private const val PERCENT = 100f

/** Entries that may be one expense, typed on two phones (REQ-SYNC-3 R17). */
@Composable
internal fun ToCheckCard(
    count: Int,
    onCheck: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ProCard(modifier = modifier.fillMaxWidth(), padding = 0.dp) {
        ProActionItem(
            title = pluralStringResource(R.plurals.drive_check_title, count, count),
            subtitle = stringResource(R.string.drive_check_line),
            glyph = ProIconGlyph.Copy,
            modifier = Modifier.testTag("drive-to-check"),
        ) {
            ProInlineTextAction(
                stringResource(R.string.drive_check),
                onClick = onCheck,
                modifier = Modifier.testTag("drive-check"),
            )
        }
    }
}

/** When records are sent; only shown while records are kept in Drive. */
@Composable
internal fun RecordSettingsCard(
    state: GoogleDriveUiState.SignedIn,
    actions: GoogleDriveActions,
    modifier: Modifier = Modifier,
) {
    ProCard(modifier = modifier.fillMaxWidth(), padding = 0.dp) {
        Column {
            if (state.hasRecordSettings) {
                ProSwitchItem(
                    title = stringResource(R.string.drive_auto),
                    subtitle = stringResource(R.string.drive_auto_line),
                    checked = state.autoEnabled,
                    onChange = actions.onAuto,
                    modifier = Modifier.testTag("drive-auto"),
                )
                ProItemDivider()
            }
            if (state.hasRecordSettings && state.autoEnabled) {
                ProSwitchItem(
                    title = stringResource(R.string.drive_wifi),
                    subtitle = stringResource(R.string.drive_wifi_line),
                    checked = state.wifiOnly,
                    onChange = actions.onWifiOnly,
                    modifier = Modifier.testTag("drive-wifi"),
                )
                ProItemDivider()
            }
            DeleteCopyRow(actions.onDeleteCopy)
        }
    }
}

/** Only opens a page, so it is not red (REQ-MORE-5 R15). */
@Composable
private fun DeleteCopyRow(onClick: () -> Unit) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .testTag("drive-delete-copy")
                .padding(dimens.space14),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.drive_delete_copy), style = typography.bodySemiBold, color = colors.onSurface)
            Text(
                stringResource(R.string.drive_delete_copy_line),
                style = typography.caption,
                color = colors.onSurfaceMuted,
            )
        }
        ProIcon(
            glyph = ProIconGlyph.ChevronRight,
            contentDescription = null,
            tint = colors.onSurfaceMuted,
            size = dimens.iconFact,
        )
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
    val done = DriveItem(on = true, line = DriveLine.DONE)
    ProExpenseTheme {
        Column(
            Modifier.padding(ProExpenseTheme.dimensions.screenPadding),
            verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space12),
        ) {
            DriveLine.entries.forEach {
                val item = DriveItem(on = it != DriveLine.NONE, line = it)
                val lastSync = LastSync(System.currentTimeMillis(), sent = 1, received = 2, isFirst = false)
                val lock = LockInfo(hasPin = it == DriveLine.DONE, hint = null)
                val signedIn = GoogleDriveUiState.SignedIn("", item, item, lastSync = lastSync, lock = lock)
                val records = SignedInRecords(signedIn, settledCloudStatus(signedIn))
                DriveItemsCard(item, item, {}, {}, signedIn = records)
            }
            RecordSettingsCard(GoogleDriveUiState.SignedIn("", done, done), GoogleDriveActions())
        }
    }
}
