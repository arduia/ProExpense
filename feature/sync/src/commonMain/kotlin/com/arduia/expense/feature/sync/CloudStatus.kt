package com.arduia.expense.feature.sync

/** Whether the records on this phone are in the user's cloud: one answer for every screen (REQ-SYNC-4). */
sealed interface CloudStatus {
    /** Not known yet, or no Google on this phone: nothing is shown. */
    data object Unknown : CloudStatus

    data object Synced : CloudStatus

    data class Waiting(
        val reason: WaitReason,
    ) : CloudStatus

    data object Syncing : CloudStatus

    data class NeedsUser(
        val need: UserNeed,
    ) : CloudStatus

    data class Off(
        val reason: OffReason,
    ) : CloudStatus
}

enum class WaitReason { NEXT_SYNC, TAP, WIFI, NO_CONNECTION, REFUSED }

enum class UserNeed { PERMISSION, PIN, APP_UPDATE, UNREADABLE }

enum class OffReason { NOT_CONNECTED, RECORDS_OFF, PAUSED }

/** Whether something on this phone is not sent yet, as asked after [run] syncs had ended. */
internal data class Pending(
    val isWaiting: Boolean,
    val run: Int,
)

internal data class SyncProgress(
    /** Syncs that have ended since the app started. */
    val ended: Int = 0,
    /** Something the user started is still being handled. */
    val isHandling: Boolean = false,
)

/** The status of [state] while no sync runs; for previews and tests of the screens. */
fun settledCloudStatus(
    state: GoogleDriveUiState,
    isWaiting: Boolean = false,
): CloudStatus = cloudStatus(state, Pending(isWaiting, run = 0), SyncProgress())

/** The first rule that fits wins (TD-SYNC-5). */
internal fun cloudStatus(
    state: GoogleDriveUiState,
    pending: Pending?,
    progress: SyncProgress,
): CloudStatus =
    when (state) {
        GoogleDriveUiState.Unavailable, GoogleDriveUiState.Loading -> CloudStatus.Unknown
        is GoogleDriveUiState.SignedOut -> CloudStatus.Off(OffReason.NOT_CONNECTED)
        is GoogleDriveUiState.SignedIn -> state.blocked() ?: state.progressing(pending, progress)
    }

/** What no sync could change. */
private fun GoogleDriveUiState.SignedIn.blocked(): CloudStatus? =
    when {
        offline -> CloudStatus.Off(OffReason.PAUSED)
        accessNeeded -> CloudStatus.NeedsUser(UserNeed.PERMISSION)
        !hasRecordSettings -> CloudStatus.Off(OffReason.RECORDS_OFF)
        pinNeeded -> CloudStatus.NeedsUser(UserNeed.PIN)
        else -> null
    }

private fun GoogleDriveUiState.SignedIn.progressing(
    pending: Pending?,
    progress: SyncProgress,
): CloudStatus {
    // Until the question after the last sync is answered, "waiting" would flash before "synced" (R8).
    val isUnanswered = progress.ended > 0 && (pending == null || pending.run < progress.ended)
    return when {
        records.line.isBusy || progress.isHandling || isUnanswered -> CloudStatus.Syncing
        records.line == DriveLine.NEWER_APP -> CloudStatus.NeedsUser(UserNeed.APP_UPDATE)
        records.line == DriveLine.UNREADABLE -> CloudStatus.NeedsUser(UserNeed.UNREADABLE)
        records.line == DriveLine.NO_CONNECTION -> CloudStatus.Waiting(WaitReason.NO_CONNECTION)
        records.line == DriveLine.REFUSED -> CloudStatus.Waiting(WaitReason.REFUSED)
        records.line != DriveLine.DONE -> CloudStatus.Waiting(nextSync())
        pending == null -> CloudStatus.Unknown
        pending.isWaiting -> CloudStatus.Waiting(nextSync())
        else -> CloudStatus.Synced
    }
}

private fun GoogleDriveUiState.SignedIn.nextSync(): WaitReason =
    when {
        !autoEnabled -> WaitReason.TAP
        wifiOnly -> WaitReason.WIFI
        else -> WaitReason.NEXT_SYNC
    }
