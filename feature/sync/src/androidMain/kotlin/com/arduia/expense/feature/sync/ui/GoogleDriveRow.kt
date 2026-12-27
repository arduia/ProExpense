package com.arduia.expense.feature.sync.ui

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.arduia.expense.feature.sync.DriveLine
import com.arduia.expense.feature.sync.GoogleDriveUiState
import com.arduia.expense.feature.sync.R
import java.util.Date

/** The More row's value; null while the state is not known yet or there is no Google on this phone. */
@Composable
fun googleDriveRowValue(state: GoogleDriveUiState): String? =
    when (state) {
        GoogleDriveUiState.Unavailable, GoogleDriveUiState.Loading -> null
        is GoogleDriveUiState.SignedOut -> stringResource(R.string.drive_row_signed_out)
        is GoogleDriveUiState.SignedIn -> signedInRowValue(state)
    }

/** What waits for the user, under the More row's name. */
@Composable
fun googleDriveRowNotice(state: GoogleDriveUiState): String? {
    val signedIn = state as? GoogleDriveUiState.SignedIn ?: return null
    return if (signedIn.records.line == DriveLine.PIN_NEEDED) stringResource(R.string.drive_row_pin) else null
}

/** What may be looked at some time, also under the name but quieter. */
@Composable
fun googleDriveRowDetail(state: GoogleDriveUiState): String? {
    val count = (state as? GoogleDriveUiState.SignedIn)?.toCheck ?: 0
    return if (count > 0) pluralStringResource(R.plurals.drive_row_check, count, count) else null
}

@Composable
private fun signedInRowValue(state: GoogleDriveUiState.SignedIn): String? {
    val line = if (state.records.on) state.records.line else state.profile.line
    val lastSync = state.lastSync
    return when {
        !state.isOn -> stringResource(R.string.drive_row_off)
        state.accessNeeded && !state.isAsking -> stringResource(R.string.drive_allow_access)
        state.isAsking || state.isWorking -> stringResource(R.string.drive_line_syncing)
        line == DriveLine.PAUSED || line == DriveLine.NO_CONNECTION -> stringResource(R.string.drive_line_paused)
        line == DriveLine.DONE && !state.records.on -> stringResource(R.string.drive_row_profile_only)
        line == DriveLine.DONE && lastSync != null ->
            stringResource(R.string.drive_line_synced, shortSyncTime(LocalContext.current, lastSync.atEpochMillis))
        line == DriveLine.PIN_NEEDED -> null
        else -> stringResource(R.string.drive_row_not_synced)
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
