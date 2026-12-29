package com.arduia.expense.data

import com.arduia.expense.domain.ProfilePicture
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/** How a sign-in that did not go through ended; every ending has its own words (REQ-ONB-2 R24). */
enum class GoogleSignInProblem {
    /** Google's window was closed or interrupted; nothing is wrong. */
    CLOSED,

    /** Google could not be reached. */
    OFFLINE,
    NO_ACCOUNT,

    /** Google Play services is missing, outdated or cannot do it. */
    PLAY_SERVICES,

    /** Google agreed, but the phone could not keep the account. */
    NOT_KEPT,

    /** Google refused, and does not say why. */
    FAILED,
}

/** Where the profile or the records in the user's own Google Drive stand (REQ-ONB-2 R7–R11, REQ-SYNC-2 R4). */
enum class ProfileCopyStatus {
    /** Signed in, nothing is kept in Drive. */
    OFF,

    /** Drive is being read; the result is not known yet. */
    CHECKING,

    /** On, and something from before was found. */
    RESTORED,
    ON,

    /** Google's Drive permission was refused, only partly given, or taken back later. */
    NEEDS_PERMISSION,

    /** Drive could not be reached; the copy is sent when it can. */
    OFFLINE,

    /** Drive answered, but did not take or give the copy. */
    FAILED,

    /** The file was written by a newer app: never read, never overwritten. */
    NEWER_VERSION,

    /** Records only: the copy waits for the Drive PIN, and nothing of it is shown before that. */
    PIN_NEEDED,
}

sealed interface GoogleProfileState {
    /** No Google services on the phone, or a build without a client ID: nothing is offered. */
    data object Unavailable : GoogleProfileState

    data class SignedOut(
        val signingIn: Boolean = false,
        val problem: GoogleSignInProblem? = null,
    ) : GoogleProfileState

    data class SignedIn(
        val email: String,
        val copy: ProfileCopyStatus,
        val records: ProfileCopyStatus = ProfileCopyStatus.OFF,
        /** The name or picture is being fetched, so setup waits; false again when that takes too long (R9). */
        val profileComing: Boolean = copy == ProfileCopyStatus.CHECKING,
    ) : GoogleProfileState
}

/** What Google or the Drive copy offers for the profile. Blank, none and null mean "nothing offered". */
data class FoundProfile(
    val name: String = "",
    val picture: ProfilePicture = ProfilePicture.None,
    val currencyCode: String? = null,
)

/** What the user decided themselves; an emptied name and a removed picture count too. */
data class ProfileChoices(
    val name: Boolean = false,
    val picture: Boolean = false,
)

/**
 * Optional Google sign-in as the profile step offers it: fills in the profile, and keeps the profile and the
 * records in the user's own Drive when they are chosen (REQ-ONB-2, REQ-SYNC-2 R4).
 */
interface GoogleProfile {
    val state: StateFlow<GoogleProfileState>
    val found: StateFlow<FoundProfile>

    /** False without a connection, or with the app's offline switch on. */
    val online: StateFlow<Boolean>

    /** A profile was saved on the phone and its copy newly failed to reach Drive (REQ-ONB-2 R25). */
    val copyMissed: SharedFlow<ProfileCopyStatus>

    /** With neither chosen it only fills in the name and the picture. */
    fun signIn(
        keepProfile: Boolean,
        keepRecords: Boolean,
    )

    /** Tries again whatever did not work; may show Google's Drive permission. */
    fun tryAgain()

    /** The profile was saved on the phone: fills what is still empty and updates the copy when it is on. */
    fun profileSaved(choices: ProfileChoices = ProfileChoices())
}
