package com.arduia.expense.feature.sync

import com.arduia.expense.data.FoundProfile
import com.arduia.expense.data.GoogleProfile
import com.arduia.expense.data.GoogleProfileState
import com.arduia.expense.data.ProfileChoices
import com.arduia.expense.data.ProfileCopyStatus
import com.arduia.expense.feature.sync.profile.GoogleProfileController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The sign-in of the profile step: the same path as the Google Drive screen, with one card for both parts. */
class GoogleSetup(
    private val scope: CoroutineScope,
    private val profile: GoogleProfileController,
    private val drive: GoogleDriveController,
) : GoogleProfile {
    /** Records were wanted, but Drive access was not given. */
    private val recordsRefused = MutableStateFlow(false)
    private var job: Job? = null

    override val state: StateFlow<GoogleProfileState> =
        combine(profile.state, drive.state, recordsRefused, ::stateOf)
            // The two follow the same account, but not in the same moment.
            .filterNotNull()
            .stateIn(scope, SharingStarted.Eagerly, GoogleProfileState.Unavailable)

    override val found: StateFlow<FoundProfile> get() = profile.found
    override val online: StateFlow<Boolean> get() = profile.online
    override val copyMissed: SharedFlow<ProfileCopyStatus> get() = profile.copyMissed

    override fun signIn(
        keepProfile: Boolean,
        keepRecords: Boolean,
    ) = once {
        recordsRefused.value = false
        drive.signIn(keepProfile, keepRecords, fill = true) { refuse(keepProfile, keepRecords) }
    }

    override fun tryAgain() {
        val shown = state.value as? GoogleProfileState.SignedIn ?: return
        val keepProfile = shown.copy in CAN_TRY_AGAIN
        val keepRecords = shown.records in CAN_TRY_AGAIN
        if (keepProfile || keepRecords) {
            once { drive.keep(keepProfile, keepRecords) { refuse(keepProfile, keepRecords) } }
        }
    }

    override fun profileSaved(choices: ProfileChoices) = profile.profileSaved(choices)

    private suspend fun refuse(
        keepProfile: Boolean,
        keepRecords: Boolean,
    ) {
        if (keepRecords) recordsRefused.value = true
        if (keepProfile) profile.refuseCopy()
    }

    /** A second tap while the first is still running does nothing. */
    private fun once(block: suspend () -> Unit) {
        if (job?.isActive == true) return
        job = scope.launch { block() }
    }

    private companion object {
        val CAN_TRY_AGAIN =
            setOf(ProfileCopyStatus.NEEDS_PERMISSION, ProfileCopyStatus.OFFLINE, ProfileCopyStatus.FAILED)
    }
}

private fun stateOf(
    profile: GoogleProfileState,
    drive: GoogleDriveUiState,
    recordsRefused: Boolean,
): GoogleProfileState? =
    when (profile) {
        is GoogleProfileState.SignedIn ->
            (drive as? GoogleDriveUiState.SignedIn)?.let {
                val records = recordsStatusOf(it)
                val isRefused = recordsRefused && records == ProfileCopyStatus.OFF
                profile.copy(records = if (isRefused) ProfileCopyStatus.NEEDS_PERMISSION else records)
            }
        else -> profile
    }

private fun recordsStatusOf(drive: GoogleDriveUiState.SignedIn): ProfileCopyStatus =
    when (drive.records.line) {
        DriveLine.NONE -> ProfileCopyStatus.OFF
        DriveLine.ASKING, DriveLine.WORKING -> ProfileCopyStatus.CHECKING
        DriveLine.DONE -> {
            val cameBack = drive.lastSync?.let { it.isFirst && it.received > 0 } == true
            if (cameBack) ProfileCopyStatus.RESTORED else ProfileCopyStatus.ON
        }
        DriveLine.NOT_YET -> ProfileCopyStatus.ON
        DriveLine.ACCESS_NEEDED -> ProfileCopyStatus.NEEDS_PERMISSION
        DriveLine.PIN_NEEDED -> ProfileCopyStatus.PIN_NEEDED
        DriveLine.NO_CONNECTION, DriveLine.PAUSED -> ProfileCopyStatus.OFFLINE
        DriveLine.REFUSED, DriveLine.UNREADABLE -> ProfileCopyStatus.FAILED
        DriveLine.NEWER_APP -> ProfileCopyStatus.NEWER_VERSION
    }
