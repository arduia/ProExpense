package com.arduia.expense.feature.sync.profile

import com.arduia.expense.data.CurrencySettingsRepository
import com.arduia.expense.data.FoundProfile
import com.arduia.expense.data.GoogleProfile
import com.arduia.expense.data.GoogleProfileState
import com.arduia.expense.data.GoogleSignInProblem
import com.arduia.expense.data.ProfileChoices
import com.arduia.expense.data.ProfileCopyStatus
import com.arduia.expense.data.ProfileRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.ProfilePicture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** The Google side of [GoogleProfileController]. */
class GoogleServices(
    val access: GoogleAccess,
    val drive: DriveFolder,
    val photos: GooglePhotoSource,
    val cipher: ProfileCipher,
    val accounts: GoogleAccountStore,
)

/** The phone's own profile, always the source of truth. */
class LocalProfile(
    private val profile: ProfileRepository,
    private val currency: CurrencySettingsRepository,
) {
    suspend fun isSetUp(): Boolean = (profile.isOnboardingComplete() as? Result.Success)?.data ?: false

    suspend fun read(): FoundProfile? {
        val name = profile.getDisplayName() as? Result.Success ?: return null
        val code = (currency.getHomeCurrency() as? Result.Success)?.data?.code
        return FoundProfile(name.data, profile.observePicture().first(), code)
    }

    suspend fun fillEmpty(
        found: FoundProfile,
        choices: ProfileChoices,
    ): Boolean {
        val name = if (choices.name) "" else found.name
        val picture = if (choices.picture) ProfilePicture.None else found.picture
        return (profile.fillEmpty(name, picture) as? Result.Success)?.data ?: false
    }
}

/**
 * Sign-in, Google's Drive permission and the encrypted profile copy (REQ-ONB-2). It lives as long as the
 * app, so leaving the profile step never loses an answer. Drive is always read before it is written.
 */
class GoogleProfileController(
    private val scope: CoroutineScope,
    private val google: GoogleServices,
    private val local: LocalProfile,
    override val online: StateFlow<Boolean>,
) : GoogleProfile {
    private val _state = MutableStateFlow<GoogleProfileState>(GoogleProfileState.Unavailable)
    override val state: StateFlow<GoogleProfileState> = _state.asStateFlow()

    private val _found = MutableStateFlow(FoundProfile())
    override val found: StateFlow<FoundProfile> = _found.asStateFlow()

    private val _copyMissed = MutableSharedFlow<ProfileCopyStatus>(extraBufferCapacity = 1)
    override val copyMissed: SharedFlow<ProfileCopyStatus> = _copyMissed.asSharedFlow()

    private val account = MutableStateFlow<StoredGoogleAccount?>(null)
    private val fromGoogle = MutableStateFlow(FoundProfile())
    private val fromDrive = MutableStateFlow(FoundProfile())

    private val accountJobs = SupervisorJob(scope.coroutineContext[Job])
    private val accountScope = CoroutineScope(scope.coroutineContext + accountJobs)
    private val copying = Mutex()
    private val storing = Mutex()

    private val copyExchange =
        ProfileCopyExchange(
            google = google,
            local = local,
            account = account,
            onFirstRead = { saved ->
                fromDrive.value = saved
                offer()
                store { it.copy(checked = true) }
            },
            // A save made meanwhile has its own run waiting.
            onWritten = { store { it.copy(pending = false) } },
        )

    init {
        if (google.access.available) {
            scope.launch {
                resume()
                online.drop(1).collect { isOnline -> if (isOnline && isCopyDue()) forAccount { copy(mayAsk = false) } }
            }
        }
    }

    override fun signIn(keepCopy: Boolean) {
        val current = _state.value
        if (current !is GoogleProfileState.SignedOut || current.signingIn) return
        _state.value = GoogleProfileState.SignedOut(signingIn = true)
        forAccount {
            val offline = IdentityResult.Stopped(GoogleSignInProblem.OFFLINE)
            when (val result = if (online.value) google.access.identify() else offline) {
                is IdentityResult.Success -> signedIn(result.identity, keepCopy)
                is IdentityResult.Stopped -> {
                    val isRefusal = result.problem == GoogleSignInProblem.FAILED
                    signInStopped(if (isRefusal && !online.value) GoogleSignInProblem.OFFLINE else result.problem)
                }
            }
        }
    }

    override fun turnOnCopy() {
        val current = _state.value as? GoogleProfileState.SignedIn ?: return
        if (current.copy == ProfileCopyStatus.CHECKING) return
        show(ProfileCopyStatus.CHECKING)
        forAccount {
            store { it.copy(copyOn = true, pending = true) }
            copy(mayAsk = true)
        }
    }

    override fun profileSaved(choices: ProfileChoices) {
        val before = (_state.value as? GoogleProfileState.SignedIn)?.copy ?: return
        forAccount {
            store {
                val all = ProfileChoices(it.choices.name || choices.name, it.choices.picture || choices.picture)
                it.copy(pending = true, choices = all)
            }
            offer()
            copy(mayAsk = false)
            tellIfMissed(before)
        }
    }

    /** Only a new problem: one that was already on the card is not repeated with every save. */
    private fun tellIfMissed(before: ProfileCopyStatus) {
        val now = (_state.value as? GoogleProfileState.SignedIn)?.copy ?: return
        if (now in COPY_PROBLEMS && before !in COPY_PROBLEMS) _copyMissed.tryEmit(now)
    }

    override fun removeAccount() {
        if (_state.value !is GoogleProfileState.SignedIn) return
        scope.launch {
            val running = accountJobs.children.toList()
            accountJobs.cancelChildren()
            running.joinAll()
            google.accounts.clear()
            google.access.forgetSignIn()
            account.value = null
            fromGoogle.value = FoundProfile()
            fromDrive.value = FoundProfile()
            _found.value = FoundProfile()
            _state.value = GoogleProfileState.SignedOut()
        }
    }

    private suspend fun resume() {
        val stored = google.accounts.read()
        if (stored == null) {
            _state.value = GoogleProfileState.SignedOut()
            return
        }
        // Setup that was not finished starts over, and what Drive offered was only in memory.
        val resumed = if (local.isSetUp()) stored else stored.copy(checked = false)
        account.value = resumed
        val copy =
            when {
                !resumed.copyOn -> ProfileCopyStatus.OFF
                resumed.checked -> ProfileCopyStatus.ON
                else -> ProfileCopyStatus.CHECKING
            }
        _state.value = GoogleProfileState.SignedIn(resumed.email, copy)
        if (isCopyDue()) forAccount { copy(mayAsk = false) }
    }

    private suspend fun signedIn(
        identity: GoogleIdentity,
        keepCopy: Boolean,
    ) {
        val signedIn = StoredGoogleAccount(identity.email, identity.id, copyOn = keepCopy, pending = keepCopy)
        if (google.accounts.write(signedIn) is Result.Error) {
            signInStopped(GoogleSignInProblem.NOT_KEPT)
            return
        }
        account.value = signedIn
        fromGoogle.value = FoundProfile(name = profileNameFrom(identity))
        offer()
        val copy = if (keepCopy) ProfileCopyStatus.CHECKING else ProfileCopyStatus.OFF
        _state.value = GoogleProfileState.SignedIn(identity.email, copy)
        identity.photoUrl?.let { url -> forAccount { offerPhoto(url) } }
        copy(mayAsk = true)
    }

    private fun signInStopped(problem: GoogleSignInProblem) {
        _state.value = GoogleProfileState.SignedOut(problem = problem)
    }

    private suspend fun offerPhoto(url: String) {
        val jpeg = google.photos.fetch(url) ?: return
        fromGoogle.update { it.copy(picture = ProfilePicture.Photo(jpeg)) }
        if (offer()) {
            store { it.copy(pending = true) }
            copy(mayAsk = false)
        }
    }

    /** Drive's own copy wins over Google's name and photo. The phone is filled first, then it is shown. */
    private suspend fun offer(): Boolean {
        val drive = fromDrive.value
        val google = fromGoogle.value
        val best =
            FoundProfile(
                name = drive.name.ifBlank { google.name },
                picture = drive.picture.takeIf { it != ProfilePicture.None } ?: google.picture,
                currencyCode = drive.currencyCode,
            )
        val choices = account.value?.choices ?: ProfileChoices()
        val filled = local.isSetUp() && local.fillEmpty(best, choices)
        _found.value = best
        return filled
    }

    private suspend fun copy(mayAsk: Boolean) {
        copying.withLock {
            when {
                account.value?.copyOn != true -> Unit
                online.value -> show(copyExchange.update(mayAsk))
                else -> show(ProfileCopyStatus.OFFLINE)
            }
        }
    }

    private fun show(copy: ProfileCopyStatus) {
        _state.update { if (it is GoogleProfileState.SignedIn) it.copy(copy = copy) else it }
    }

    private suspend fun store(change: (StoredGoogleAccount) -> StoredGoogleAccount) =
        storing.withLock {
            val changed = account.value?.let(change) ?: return@withLock
            account.value = changed
            google.accounts.write(changed)
            Unit
        }

    private fun isCopyDue(): Boolean = account.value?.let { it.copyOn && (it.pending || !it.checked) } ?: false

    private fun forAccount(block: suspend () -> Unit) {
        accountScope.launch { block() }
    }

    private companion object {
        val COPY_PROBLEMS =
            setOf(
                ProfileCopyStatus.NEEDS_PERMISSION,
                ProfileCopyStatus.OFFLINE,
                ProfileCopyStatus.FAILED,
                ProfileCopyStatus.NEWER_VERSION,
            )
    }
}
