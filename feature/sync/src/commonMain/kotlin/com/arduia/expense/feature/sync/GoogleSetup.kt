package com.arduia.expense.feature.sync

import com.arduia.expense.data.FoundProfile
import com.arduia.expense.data.GoogleProfile
import com.arduia.expense.data.GoogleProfileState
import com.arduia.expense.data.ProfileChoices
import com.arduia.expense.data.ProfileCopyStatus
import com.arduia.expense.domain.ProfilePicture
import com.arduia.expense.feature.sync.profile.GoogleProfileController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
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

    /** The part of fetching the profile that took too long; setup no longer waits for it. */
    private val givenUp = MutableStateFlow<Fetching?>(null)

    init {
        scope.launch {
            combine(profile.state, drive.state, profile.isPhotoComing, ::fetchingOf)
                .distinctUntilChanged()
                .collectLatest { fetching ->
                    givenUp.value = null
                    if (fetching != null) {
                        delay(LONGEST_WAIT_MILLIS)
                        givenUp.value = fetching
                    }
                }
        }
    }

    override val state: StateFlow<GoogleProfileState> =
        combine(profile.state, drive.state, recordsRefused, profile.isPhotoComing, givenUp, ::stateOf)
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

    /** What the profile step waits for; null once the name and the picture are settled. */
    private fun fetchingOf(
        profile: GoogleProfileState,
        drive: GoogleDriveUiState,
        isPhotoComing: Boolean,
    ): Fetching? {
        if (profile !is GoogleProfileState.SignedIn) return null
        val isAsking = (drive as? GoogleDriveUiState.SignedIn)?.profile?.line == DriveLine.ASKING
        return when {
            profile.copy == ProfileCopyStatus.CHECKING -> if (isAsking) Fetching.PERMISSION else Fetching.COPY
            // The picture kept in Drive wins, so Google's is not waited for.
            isPhotoComing && found.value.picture == ProfilePicture.None -> Fetching.PHOTO
            else -> null
        }
    }

    private fun stateOf(
        profile: GoogleProfileState,
        drive: GoogleDriveUiState,
        recordsRefused: Boolean,
        isPhotoComing: Boolean,
        givenUp: Fetching?,
    ): GoogleProfileState? =
        when (profile) {
            is GoogleProfileState.SignedIn ->
                (drive as? GoogleDriveUiState.SignedIn)?.let {
                    val records = recordsStatusOf(it)
                    val isRefused = recordsRefused && records == ProfileCopyStatus.OFF
                    val fetching = fetchingOf(profile, drive, isPhotoComing)
                    profile.copy(
                        records = if (isRefused) ProfileCopyStatus.NEEDS_PERMISSION else records,
                        profileComing = fetching != null && fetching != givenUp,
                    )
                }
            else -> profile
        }

    private enum class Fetching { PERMISSION, COPY, PHOTO }

    private companion object {
        const val LONGEST_WAIT_MILLIS = 15_000L
        val CAN_TRY_AGAIN =
            setOf(ProfileCopyStatus.NEEDS_PERMISSION, ProfileCopyStatus.OFFLINE, ProfileCopyStatus.FAILED)
    }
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
