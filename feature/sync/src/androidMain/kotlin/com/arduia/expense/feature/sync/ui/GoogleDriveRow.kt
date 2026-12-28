package com.arduia.expense.feature.sync.ui

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.arduia.expense.feature.sync.CloudStatus
import com.arduia.expense.feature.sync.DriveLine
import com.arduia.expense.feature.sync.GoogleDriveUiState
import com.arduia.expense.feature.sync.LastSync
import com.arduia.expense.feature.sync.R
import java.util.Date

/** Something only the user can do before the cloud goes on; [action] is null when Cloud sync itself holds it. */
data class CloudReminderUi(
    val isPin: Boolean,
    val message: String,
    val action: String?,
)

/** The one cloud row in More (REQ-SYNC-3 R37, R40). */
data class CloudSyncRowUi(
    val label: String,
    /** At the end of the row, while there is nothing to pause. */
    val value: String? = null,
    /** Under the name, beside the switch. */
    val status: String? = null,
    /** What may be looked at some time. */
    val detail: String? = null,
    /** The Online mode switch; null while no account is connected or nothing is kept. */
    val online: Boolean? = null,
    val onlineLabel: String = "",
    val reminder: CloudReminderUi? = null,
)

/** Null without Google on this phone (REQ-SYNC-2 R12). */
@Composable
fun cloudSyncRow(
    state: GoogleDriveUiState,
    cloud: CloudStatus,
): CloudSyncRowUi? {
    val label = stringResource(R.string.drive_title)
    return when (state) {
        GoogleDriveUiState.Unavailable -> null
        GoogleDriveUiState.Loading -> CloudSyncRowUi(label)
        is GoogleDriveUiState.SignedOut -> CloudSyncRowUi(label, value = stringResource(R.string.drive_row_signed_out))
        is GoogleDriveUiState.SignedIn ->
            if (state.isOn) {
                CloudSyncRowUi(
                    label = label,
                    status = signedInRowStatus(state, cloud),
                    detail = toCheckLine(state),
                    online = !state.offline,
                    onlineLabel = stringResource(R.string.cloud_online_mode),
                    reminder = cloudReminder(state),
                )
            } else {
                CloudSyncRowUi(label, value = stringResource(R.string.drive_row_off))
            }
    }
}

@Composable
private fun toCheckLine(state: GoogleDriveUiState.SignedIn): String? =
    if (state.toCheck > 0) pluralStringResource(R.plurals.drive_row_check, state.toCheck, state.toCheck) else null

/** Never while Online mode is off: that is a choice, and it stops everything a reminder could ask for. */
@Composable
private fun cloudReminder(state: GoogleDriveUiState.SignedIn): CloudReminderUi? =
    when {
        state.offline -> null
        state.isWaitingForAccess ->
            CloudReminderUi(isPin = false, stringResource(R.string.cloud_permission_needed), action = null)
        state.pinNeeded ->
            CloudReminderUi(
                isPin = true,
                message = stringResource(R.string.cloud_pin_required),
                action = stringResource(R.string.cloud_enter_pin),
            )
        else -> null
    }

private val GoogleDriveUiState.SignedIn.isWaitingForAccess: Boolean get() = accessNeeded && !isAsking

@Composable
private fun signedInRowStatus(
    state: GoogleDriveUiState.SignedIn,
    cloud: CloudStatus,
): String {
    val line = if (state.records.on) state.records.line else state.profile.line
    val lastSync = state.lastSync
    return when {
        state.offline -> stringResource(R.string.drive_line_paused)
        state.isWaitingForAccess -> stringResource(R.string.cloud_row_waiting_permission)
        // Through every sync that is tried without it, so the row stays still.
        state.pinNeeded -> stringResource(R.string.cloud_row_waiting_pin)
        state.isAsking || state.isWorking -> stringResource(R.string.drive_line_syncing)
        !state.isOnline -> stringResource(R.string.cloud_row_no_connection)
        line == DriveLine.DONE && !state.records.on -> stringResource(R.string.drive_row_profile_only)
        line == DriveLine.DONE && lastSync != null -> doneStatus(cloud, lastSync)
        else -> stringResource(R.string.drive_row_not_synced)
    }
}

/** "Synced" only while nothing newer waits on this phone (REQ-SYNC-4 R17). */
@Composable
private fun doneStatus(
    cloud: CloudStatus,
    lastSync: LastSync,
): String {
    val time = shortSyncTime(LocalContext.current, lastSync.atEpochMillis)
    return when (cloud) {
        CloudStatus.Synced -> stringResource(R.string.drive_line_synced, time)
        CloudStatus.Syncing -> stringResource(R.string.drive_line_syncing)
        is CloudStatus.Waiting -> stringResource(R.string.cloud_row_waiting)
        else -> stringResource(R.string.drive_last_synced, time)
    }
}

/** The More row has little room: the time today, the day before that. */
private fun shortSyncTime(
    context: Context,
    atEpochMillis: Long,
): String {
    if (daysAgo(atEpochMillis) > 0) return syncDay(atEpochMillis)
    return DateFormat.getTimeFormat(context).format(Date(atEpochMillis))
}
