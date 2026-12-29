package com.arduia.expense.feature.sync

import com.arduia.expense.data.GoogleSignInProblem
import com.arduia.expense.data.ProfileCopyStatus
import com.arduia.expense.data.SyncFailureKind
import com.arduia.expense.data.SyncStatus
import com.arduia.expense.feature.sync.profile.copyStatusOf

/** What the state line of the profile or the records says; one cause has one line for both (REQ-SYNC-2 R8). */
enum class DriveLine {
    NONE,
    DONE,
    NOT_YET,
    ASKING,
    WORKING,
    ACCESS_NEEDED,
    NO_CONNECTION,
    REFUSED,
    NEWER_APP,
    UNREADABLE,
    PIN_NEEDED,
    PAUSED,
    ;

    val isBusy: Boolean get() = this == ASKING || this == WORKING
}

data class DriveItem(
    val on: Boolean,
    val line: DriveLine,
)

/** The last sync that worked; it stays on screen while a new one runs or fails. */
data class LastSync(
    val atEpochMillis: Long,
    val sent: Int,
    val received: Int,
    val isFirst: Boolean,
)

/** The one source for the Google Drive screen, the More row, Your profile's card and Data security. */
sealed interface GoogleDriveUiState {
    /** No Google on this phone or in this build: Google Drive is not mentioned anywhere (R12). */
    data object Unavailable : GoogleDriveUiState

    /** Not read yet, so neither "signed out" nor "off" may be shown (R15). */
    data object Loading : GoogleDriveUiState

    data class SignedOut(
        val signingIn: Boolean = false,
        val problem: GoogleSignInProblem? = null,
        val offline: Boolean = false,
    ) : GoogleDriveUiState

    data class SignedIn(
        val email: String,
        val profile: DriveItem,
        val records: DriveItem,
        /** Records are kept in Drive, so their settings are shown. Not yet true while permission is asked for. */
        val hasRecordSettings: Boolean = records.on,
        val accessNeeded: Boolean = false,
        val lastSync: LastSync? = null,
        val autoEnabled: Boolean = true,
        val wifiOnly: Boolean = false,
        val offline: Boolean = false,
        /** The records are on their way to this phone for the first time. */
        val restore: RestoreProgress? = null,
        /** The copy is being moved to the encrypted files. */
        val updatePercent: Int? = null,
        /** Files in Drive that wait for the phone that wrote them. */
        val damagedFiles: Int = 0,
        /** How the copy is locked; null while this phone has no key for it. */
        val lock: LockInfo? = null,
        /** Pairs of entries that may be one expense, typed on two phones. */
        val toCheck: Int = 0,
        /** Kept through other failures; false while Drive access is missing, because no PIN can be tried then. */
        val pinNeeded: Boolean = false,
        /** Another phone deleted the copy (REQ-MORE-5 R16). */
        val isCopyDeleted: Boolean = false,
        /** This phone began to delete the copy, and a part of it may be left (REQ-MORE-5 R15). */
        val isDeletionOpen: Boolean = false,
    ) : GoogleDriveUiState {
        val isAsking: Boolean get() = profile.line == DriveLine.ASKING || records.line == DriveLine.ASKING
        val isWorking: Boolean get() = profile.line == DriveLine.WORKING || records.line == DriveLine.WORKING
        val isOn: Boolean get() = profile.on || records.on

        /** False also when Drive could not be reached (REQ-SYNC-3 R38). */
        val isOnline: Boolean
            get() = !offline && profile.line != DriveLine.NO_CONNECTION && records.line != DriveLine.NO_CONNECTION
    }
}

/** What the user's last tap is doing, while the stored choice does not say it yet. */
internal enum class DriveStep { NONE, ASKING, STARTING, STOPPING }

internal data class DriveSteps(
    val profile: DriveStep = DriveStep.NONE,
    val records: DriveStep = DriveStep.NONE,
    /** Shown while the account is being removed, so it never appears with everything off. */
    val frozen: GoogleDriveUiState.SignedIn? = null,
)

internal data class SyncNow(
    val status: SyncStatus,
    /** Null while no sync runs. */
    val running: SyncPhase.Running?,
    val offline: Boolean,
    val lock: LockInfo? = null,
    val toCheck: Int = 0,
)

internal fun googleDriveUiState(
    connection: DriveConnectionState,
    copy: ProfileCopyStatus?,
    steps: DriveSteps,
    sync: SyncNow,
): GoogleDriveUiState =
    when (connection) {
        DriveConnectionState.Unavailable -> GoogleDriveUiState.Unavailable
        DriveConnectionState.Loading -> GoogleDriveUiState.Loading
        is DriveConnectionState.SignedOut ->
            GoogleDriveUiState.SignedOut(connection.signingIn, connection.problem, sync.offline)
        is DriveConnectionState.SignedIn -> steps.frozen ?: signedIn(connection, copy, steps, sync)
    }

private fun signedIn(
    connection: DriveConnectionState.SignedIn,
    copy: ProfileCopyStatus?,
    steps: DriveSteps,
    sync: SyncNow,
): GoogleDriveUiState.SignedIn {
    val account = connection.account
    val profileSettled = profileLine(copyStatusOf(account, copy))
    val recordsSettled = recordsLine(sync.status)
    val recordsNow = if (sync.running != null) DriveLine.WORKING else recordsSettled
    val profile = item(account.copyOn, steps.profile, profileSettled, sync.offline)
    val records = item(account.recordsOn, steps.records, recordsNow, sync.offline)
    val hasRecordSettings = records.on && account.recordsOn
    // Stays while Google is asked, because the answer may be no.
    val accessNeeded =
        needsAccess(profile, account.copyOn, profileSettled) || needsAccess(records, account.recordsOn, recordsSettled)
    return GoogleDriveUiState.SignedIn(
        email = account.email,
        profile = profile,
        records = records,
        hasRecordSettings = hasRecordSettings,
        accessNeeded = accessNeeded,
        lastSync =
            sync.status.lastSuccessAtEpochMillis?.let {
                LastSync(it, sync.status.lastSent, sync.status.lastReceived, sync.status.lastWasFirstSync)
            },
        autoEnabled = sync.status.autoEnabled,
        wifiOnly = sync.status.wifiOnly,
        offline = sync.offline,
        restore = sync.running?.restore?.takeIf { records.line == DriveLine.WORKING },
        updatePercent = sync.running?.updatePercent?.takeIf { records.line == DriveLine.WORKING },
        damagedFiles = sync.status.damagedFiles,
        lock = sync.lock,
        toCheck = sync.toCheck,
        pinNeeded = hasRecordSettings && sync.status.pinNeeded && !accessNeeded,
        isCopyDeleted = !records.on && sync.status.isCopyDeleted,
        isDeletionOpen = !records.on && sync.status.isDeletionOpen,
    )
}

private fun needsAccess(
    item: DriveItem,
    isStored: Boolean,
    settled: DriveLine,
): Boolean {
    val isStillAsked = item.line == DriveLine.ACCESS_NEEDED || item.line == DriveLine.ASKING
    return isStored && settled == DriveLine.ACCESS_NEEDED && isStillAsked
}

private fun item(
    isStored: Boolean,
    step: DriveStep,
    settled: DriveLine,
    offline: Boolean,
): DriveItem {
    val line =
        when {
            step == DriveStep.ASKING -> DriveLine.ASKING
            step == DriveStep.STARTING || settled == DriveLine.WORKING -> DriveLine.WORKING
            offline -> DriveLine.PAUSED
            else -> settled
        }
    val isOn = step != DriveStep.STOPPING && (isStored || step != DriveStep.NONE)
    return DriveItem(isOn, if (isOn) line else DriveLine.NONE)
}

private fun profileLine(copy: ProfileCopyStatus): DriveLine =
    when (copy) {
        ProfileCopyStatus.ON, ProfileCopyStatus.RESTORED -> DriveLine.DONE
        // Off here means that turning on has only just been stored.
        ProfileCopyStatus.CHECKING, ProfileCopyStatus.OFF -> DriveLine.WORKING
        ProfileCopyStatus.NEEDS_PERMISSION -> DriveLine.ACCESS_NEEDED
        ProfileCopyStatus.OFFLINE -> DriveLine.NO_CONNECTION
        ProfileCopyStatus.FAILED -> DriveLine.REFUSED
        ProfileCopyStatus.NEWER_VERSION -> DriveLine.NEWER_APP
        ProfileCopyStatus.PIN_NEEDED -> DriveLine.PIN_NEEDED
    }

private fun recordsLine(status: SyncStatus): DriveLine =
    when (status.lastFailure) {
        SyncFailureKind.OFFLINE -> DriveLine.NO_CONNECTION
        SyncFailureKind.ACCESS_NEEDED -> DriveLine.ACCESS_NEEDED
        SyncFailureKind.DRIVE_ERROR -> DriveLine.REFUSED
        SyncFailureKind.UNREADABLE -> DriveLine.UNREADABLE
        SyncFailureKind.NEWER_VERSION -> DriveLine.NEWER_APP
        SyncFailureKind.PIN_NEEDED -> DriveLine.PIN_NEEDED
        SyncFailureKind.COPY_DELETED -> DriveLine.NOT_YET
        null -> if (status.lastSuccessAtEpochMillis == null) DriveLine.NOT_YET else DriveLine.DONE
    }

/** Never while Online mode is off: that is the user's choice, and no PIN could be tried (REQ-SYNC-3 R36). */
val GoogleDriveUiState.asksForPin: Boolean
    get() = this is GoogleDriveUiState.SignedIn && pinNeeded && !offline
