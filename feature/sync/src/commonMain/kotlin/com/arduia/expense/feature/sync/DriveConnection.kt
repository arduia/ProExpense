package com.arduia.expense.feature.sync

import com.arduia.expense.data.GoogleSignInProblem
import com.arduia.expense.data.Result
import com.arduia.expense.feature.sync.profile.DriveAccessResult
import com.arduia.expense.feature.sync.profile.GoogleAccess
import com.arduia.expense.feature.sync.profile.GoogleAccountStore
import com.arduia.expense.feature.sync.profile.GoogleIdentity
import com.arduia.expense.feature.sync.profile.IdentityResult
import com.arduia.expense.feature.sync.profile.SignInStep
import com.arduia.expense.feature.sync.profile.StoredGoogleAccount
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

sealed interface DriveConnectionState {
    /** No Google services on the phone, or a build without a client ID. */
    data object Unavailable : DriveConnectionState

    /** Not read yet, which is not the same as signed out. */
    data object Loading : DriveConnectionState

    data class SignedOut(
        val signingIn: Boolean = false,
        val problem: GoogleSignInProblem? = null,
    ) : DriveConnectionState

    data class SignedIn(
        val account: StoredGoogleAccount,
    ) : DriveConnectionState
}

/** The app's one Google account and Drive permission, shared by the profile copy and record sync (REQ-SYNC-2 R1). */
class DriveConnection(
    scope: CoroutineScope,
    private val access: GoogleAccess,
    private val accounts: GoogleAccountStore,
    val online: StateFlow<Boolean>,
    conversion: AccountConversion,
    isSetUp: suspend () -> Boolean,
) {
    private val mutableState =
        MutableStateFlow(DriveConnectionState.Loading.takeIf { access.available } ?: DriveConnectionState.Unavailable)
    val state: StateFlow<DriveConnectionState> = mutableState.asStateFlow()

    val account: StoredGoogleAccount?
        get() = (mutableState.value as? DriveConnectionState.SignedIn)?.account

    private val asking = Mutex()
    private val storing = Mutex()

    init {
        if (access.available) {
            scope.launch {
                val stored = conversion.read()?.takeIf { it.step != SignInStep.ASKED }
                // Setup that was not finished starts over, and what Drive offered was only in memory.
                val resumed = if (stored == null || isSetUp()) stored else stored.copy(checked = false)
                if (stored == null && accounts.read() != null) {
                    // The question was still open when the app was closed: as if nobody had signed in.
                    accounts.clear()
                    access.forgetSignIn()
                }
                mutableState.value = resumed?.let(DriveConnectionState::SignedIn) ?: DriveConnectionState.SignedOut()
            }
        }
    }

    suspend fun ready(): DriveConnectionState = state.first { it != DriveConnectionState.Loading }

    suspend fun recordsOn(): Boolean = (ready() as? DriveConnectionState.SignedIn)?.account?.recordsOn == true

    /**
     * Signs the whole app in; null when it did not, or when a sign-in is already open. Records stay off until
     * Drive's permission was given. [beforeShown] runs once the account is kept and before anyone sees it.
     */
    suspend fun signIn(
        keepProfile: Boolean,
        beforeShown: suspend (GoogleIdentity) -> Unit = {},
    ): GoogleIdentity? {
        val current = mutableState.value
        val opened =
            current is DriveConnectionState.SignedOut &&
                !current.signingIn &&
                mutableState.compareAndSet(current, DriveConnectionState.SignedOut(signingIn = true))
        return if (opened) finishSignIn(keepProfile, beforeShown) else null
    }

    private suspend fun finishSignIn(
        keepProfile: Boolean,
        beforeShown: suspend (GoogleIdentity) -> Unit,
    ): GoogleIdentity? {
        val result = if (online.value) access.identify() else IdentityResult.Stopped(GoogleSignInProblem.OFFLINE)
        val identity = (result as? IdentityResult.Success)?.identity
        val signedIn =
            identity?.let {
                StoredGoogleAccount(
                    email = it.email,
                    id = it.id,
                    copyOn = keepProfile,
                    pending = keepProfile,
                    step = SignInStep.NEW,
                )
            }
        val problem =
            when {
                result is IdentityResult.Stopped -> result.problem.orOffline()
                signedIn == null || accounts.write(signedIn) is Result.Error -> GoogleSignInProblem.NOT_KEPT
                else -> null
            }
        if (problem != null || signedIn == null) {
            mutableState.value = DriveConnectionState.SignedOut(problem = problem)
            return null
        }
        beforeShown(identity)
        mutableState.value = DriveConnectionState.SignedIn(signedIn)
        return identity
    }

    /** Google does not always say that it could not be reached. */
    private fun GoogleSignInProblem.orOffline() =
        if (this == GoogleSignInProblem.FAILED && !online.value) GoogleSignInProblem.OFFLINE else this

    /** One question to Google at a time. [mayAsk] false never opens a window. */
    suspend fun access(mayAsk: Boolean): DriveAccessResult =
        asking.withLock {
            val email = account?.email
            when {
                email == null -> DriveAccessResult.NotGiven
                !online.value -> DriveAccessResult.Offline
                else -> access.driveAccess(email, mayAsk)
            }
        }

    suspend fun discard(token: String) = access.discard(token)

    suspend fun update(change: (StoredGoogleAccount) -> StoredGoogleAccount) {
        withContext(NonCancellable) {
            storing.withLock {
                val changed = account?.let(change) ?: return@withLock
                mutableState.value = DriveConnectionState.SignedIn(changed)
                accounts.write(changed)
            }
        }
    }

    /** For the sync itself: another phone deleted the copy (REQ-MORE-5 R16). */
    val recordsSwitch =
        object : RecordsSwitch {
            override suspend fun isOn() = recordsOn()

            override suspend fun turnOff() = setRecordsOn(false)
        }

    /** The user's own choice, so an older record connection no longer decides anything. */
    suspend fun setRecordsOn(on: Boolean) = update { it.copy(recordsOn = on, converted = true) }

    suspend fun forget() {
        withContext(NonCancellable) {
            storing.withLock {
                accounts.clear()
                mutableState.value = DriveConnectionState.SignedOut()
            }
            access.forgetSignIn()
        }
    }
}
