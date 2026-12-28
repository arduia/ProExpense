package com.arduia.expense.feature.sync.ui

import android.content.Context
import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.arduia.expense.data.GoogleSignInProblem
import com.arduia.expense.feature.sync.DriveItem
import com.arduia.expense.feature.sync.DriveLine
import com.arduia.expense.feature.sync.GoogleDriveUiState
import com.arduia.expense.feature.sync.LastSync
import com.arduia.expense.feature.sync.R
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import com.arduia.expense.shared.R as SharedR

/** In calendar days of the phone's time zone, so a change to summer time does not shift "yesterday". */
internal fun daysAgo(
    atEpochMillis: Long,
    now: Long = System.currentTimeMillis(),
): Int {
    val day = Calendar.getInstance().apply { timeInMillis = now }
    val then = Calendar.getInstance().apply { timeInMillis = atEpochMillis }
    return (0..1).firstOrNull { back ->
        if (back > 0) day.add(Calendar.DAY_OF_YEAR, -1)
        day[Calendar.YEAR] == then[Calendar.YEAR] && day[Calendar.DAY_OF_YEAR] == then[Calendar.DAY_OF_YEAR]
    } ?: MORE_DAYS
}

private const val MORE_DAYS = 2

internal fun syncDay(atEpochMillis: Long): String {
    val locale = Locale.getDefault()
    return SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, "MMMd"), locale).format(Date(atEpochMillis))
}

/** "today, 9:41 AM", "yesterday, 9:41 AM" or "Dec 3, 9:41 AM", in the phone's language and clock. */
internal fun syncTime(
    context: Context,
    atEpochMillis: Long,
): String {
    val time = DateFormat.getTimeFormat(context).format(Date(atEpochMillis))
    return when (daysAgo(atEpochMillis)) {
        0 -> context.getString(R.string.drive_time_today, time)
        1 -> context.getString(R.string.drive_time_yesterday, time)
        else -> context.getString(R.string.drive_time_day, syncDay(atEpochMillis), time)
    }
}

@Composable
private fun timeText(
    @StringRes text: Int,
    sync: LastSync,
): String = stringResource(text, syncTime(LocalContext.current, sync.atEpochMillis))

@Composable
internal fun profileLineText(line: DriveLine): String? =
    when (line) {
        DriveLine.DONE -> stringResource(R.string.drive_line_up_to_date)
        DriveLine.WORKING -> stringResource(R.string.drive_line_checking)
        else -> sharedLineText(line)
    }

@Composable
internal fun recordsLineText(
    line: DriveLine,
    lastSync: LastSync?,
): String? =
    when (line) {
        DriveLine.DONE -> lastSync?.let { timeText(R.string.drive_line_synced, it) }
        DriveLine.WORKING -> stringResource(R.string.drive_line_syncing)
        else -> sharedLineText(line)
    }

/** The same cause has the same words for the profile and the records (REQ-SYNC-2 R8). */
@Composable
private fun sharedLineText(line: DriveLine): String? =
    when (line) {
        DriveLine.NOT_YET -> R.string.drive_line_not_yet
        DriveLine.ASKING -> R.string.drive_line_asking
        DriveLine.ACCESS_NEEDED -> R.string.drive_line_access
        DriveLine.NO_CONNECTION -> R.string.drive_line_no_connection
        DriveLine.REFUSED -> R.string.drive_line_refused
        DriveLine.NEWER_APP -> R.string.drive_line_newer
        DriveLine.UNREADABLE -> R.string.drive_line_unreadable
        DriveLine.PIN_NEEDED -> R.string.drive_line_pin_needed
        DriveLine.PAUSED -> R.string.drive_line_paused
        DriveLine.NONE, DriveLine.DONE, DriveLine.WORKING -> null
    }?.let { stringResource(it) }

/** What the records row says; a copy that is on its way or being moved goes before "Syncing…". */
@Composable
internal fun recordsText(state: GoogleDriveUiState.SignedIn): String? {
    val restore = state.restore
    return when {
        state.updatePercent != null -> stringResource(R.string.drive_update_line)
        restore != null -> restoreText(restore.ready)
        state.hasDamage -> stringResource(R.string.drive_line_damaged)
        else -> recordsLineText(state.records.line, state.lastSync)
    }
}

/** Synced, but a part of the copy waits for the phone that wrote it. */
internal val GoogleDriveUiState.SignedIn.hasDamage: Boolean
    get() = records.line == DriveLine.DONE && damagedFiles > 0

@Composable
private fun restoreText(ready: List<String>): String =
    when (ready.size) {
        0 -> stringResource(R.string.drive_restore_start)
        1 -> stringResource(R.string.drive_restore_one, monthName(ready[0]))
        2 -> stringResource(R.string.drive_restore_two, monthName(ready[0]), monthName(ready[1]))
        else -> stringResource(R.string.drive_restore_more, monthName(ready.last()), monthName(ready.first()))
    }

/** "December", or "December 2025" when it is not this year's. */
internal fun monthName(
    month: String,
    now: Calendar = Calendar.getInstance(),
): String {
    val locale = Locale.getDefault()
    val date = SimpleDateFormat("yyyy-MM", Locale.US).parse(month) ?: return month
    val isThisYear = month.startsWith("%04d-".format(Locale.US, now[Calendar.YEAR]))
    val pattern = if (isThisYear) "LLLL" else DateFormat.getBestDateTimePattern(locale, "yyyyLLLL")
    return SimpleDateFormat(pattern, locale).format(date)
}

@Composable
internal fun lastSyncedText(lastSync: LastSync?): String? = lastSync?.let { timeText(R.string.drive_last_synced, it) }

/** What came of the last sync, or when it was if something else is said above it. */
@Composable
internal fun recordsDetailText(
    item: DriveItem,
    lastSync: LastSync?,
    hasDamage: Boolean = false,
): String? =
    when {
        !item.on || lastSync == null -> null
        item.line == DriveLine.ASKING || item.line == DriveLine.PIN_NEEDED -> null
        hasDamage -> timeText(R.string.drive_last_synced, lastSync)
        item.line != DriveLine.DONE ->
            timeText(R.string.drive_last_synced, lastSync)
        lastSync.isFirst -> stringResource(R.string.drive_first_sync)
        else -> stringResource(R.string.drive_sync_counts, lastSync.sent, lastSync.received)
    }

@get:StringRes
internal val GoogleSignInProblem.message: Int
    get() =
        when (this) {
            GoogleSignInProblem.CLOSED -> SharedR.string.google_closed
            GoogleSignInProblem.OFFLINE -> SharedR.string.google_unreachable
            GoogleSignInProblem.NO_ACCOUNT -> SharedR.string.google_no_account
            GoogleSignInProblem.PLAY_SERVICES -> SharedR.string.google_play_services
            GoogleSignInProblem.NOT_KEPT -> SharedR.string.google_not_kept
            GoogleSignInProblem.FAILED -> SharedR.string.google_sign_in_failed
        }
