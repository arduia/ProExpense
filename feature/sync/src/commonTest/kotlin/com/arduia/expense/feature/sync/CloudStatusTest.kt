package com.arduia.expense.feature.sync

import kotlin.test.Test
import kotlin.test.assertEquals

/** REQ-SYNC-4 R2–R7: every rule of TD-SYNC-5, in its order. */
class CloudStatusTest {
    private val done = DriveItem(on = true, line = DriveLine.DONE)
    private val on = GoogleDriveUiState.SignedIn("maya@example.com", done, done, hasRecordSettings = true)
    private val off = DriveItem(on = false, line = DriveLine.NONE)
    private val nothing = Pending(isWaiting = false, run = 0)
    private val something = Pending(isWaiting = true, run = 0)

    private fun records(line: DriveLine) = on.copy(records = DriveItem(on = true, line = line))

    private fun status(
        state: GoogleDriveUiState,
        pending: Pending? = nothing,
        ended: Int = 0,
        isHandling: Boolean = false,
    ) = cloudStatus(state, pending, SyncProgress(ended, isHandling))

    // C13, C14
    @Test
    fun notKnownYet_orNoGoogle_isUnknown() {
        assertEquals(CloudStatus.Unknown, status(GoogleDriveUiState.Loading))
        assertEquals(CloudStatus.Unknown, status(GoogleDriveUiState.Unavailable))
        assertEquals(CloudStatus.Unknown, status(on, pending = null))
    }

    // C1
    @Test
    fun everythingSent_isSynced() = assertEquals(CloudStatus.Synced, status(on))

    @Test
    fun syncedAgain_onceTheQuestionAfterTheSyncIsAnswered() {
        assertEquals(CloudStatus.Syncing, status(on, nothing, ended = 1))
        assertEquals(CloudStatus.Syncing, status(on, pending = null, ended = 1))
        assertEquals(CloudStatus.Synced, status(on, nothing.copy(run = 1), ended = 1))
    }

    // C2, C15: and it says what the change waits for.
    @Test
    fun aChange_waits_forTheNextSync_aTap_orWifi() {
        assertEquals(CloudStatus.Waiting(WaitReason.NEXT_SYNC), status(on, something))
        assertEquals(CloudStatus.Waiting(WaitReason.TAP), status(on.copy(autoEnabled = false, wifiOnly = true), something))
        assertEquals(CloudStatus.Waiting(WaitReason.WIFI), status(on.copy(wifiOnly = true), something))
    }

    // R3
    @Test
    fun neverSynced_orFailed_isWaiting_evenWithNothingToSend() {
        assertEquals(CloudStatus.Waiting(WaitReason.NEXT_SYNC), status(records(DriveLine.NOT_YET)))
        assertEquals(CloudStatus.Waiting(WaitReason.NO_CONNECTION), status(records(DriveLine.NO_CONNECTION)))
        assertEquals(CloudStatus.Waiting(WaitReason.REFUSED), status(records(DriveLine.REFUSED), pending = null))
    }

    // R4: the profile copy alone does not turn the arrows.
    @Test
    fun onlyTheRecords_countAsSyncing() {
        assertEquals(CloudStatus.Syncing, status(records(DriveLine.WORKING), something))
        assertEquals(CloudStatus.Syncing, status(on, isHandling = true))
        assertEquals(CloudStatus.Synced, status(on.copy(profile = done.copy(line = DriveLine.WORKING))))
    }

    // R5
    @Test
    fun whatOnlyTheUserCanDo_isSaid_alsoWhileATapIsHandled() {
        val pin = records(DriveLine.PIN_NEEDED).copy(pinNeeded = true)
        assertEquals(CloudStatus.NeedsUser(UserNeed.PIN), status(pin, isHandling = true))
        assertEquals(CloudStatus.NeedsUser(UserNeed.APP_UPDATE), status(records(DriveLine.NEWER_APP)))
        assertEquals(CloudStatus.NeedsUser(UserNeed.UNREADABLE), status(records(DriveLine.UNREADABLE)))
    }

    // C9, C19
    @Test
    fun permission_comesFirst_alsoWhenOnlyTheProfileLacksIt() {
        val permission = CloudStatus.NeedsUser(UserNeed.PERMISSION)
        assertEquals(permission, status(records(DriveLine.ACCESS_NEEDED).copy(accessNeeded = true, pinNeeded = true)))
        val profile = done.copy(line = DriveLine.ACCESS_NEEDED)
        assertEquals(permission, status(on.copy(profile = profile, records = off, hasRecordSettings = false, accessNeeded = true)))
    }

    // C10, C11, C12
    @Test
    fun off_whenNotConnected_withoutRecords_orPaused() {
        assertEquals(CloudStatus.Off(OffReason.NOT_CONNECTED), status(GoogleDriveUiState.SignedOut()))
        val profileOnly = on.copy(records = off, hasRecordSettings = false)
        assertEquals(CloudStatus.Off(OffReason.RECORDS_OFF), status(profileOnly, pending = null))
        val paused = records(DriveLine.PAUSED).copy(offline = true, accessNeeded = true, pinNeeded = true)
        assertEquals(CloudStatus.Off(OffReason.PAUSED), status(paused, something, isHandling = true))
    }
}
