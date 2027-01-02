package com.arduia.expense.feature.sync.profile

import com.arduia.expense.data.CurrencySettingsRepository
import com.arduia.expense.data.FoundProfile
import com.arduia.expense.data.GoogleProfileState
import com.arduia.expense.data.ProfileChoices
import com.arduia.expense.data.ProfileCopyStatus
import com.arduia.expense.data.ProfileRepository
import com.arduia.expense.data.Result
import com.arduia.expense.data.SyncFailureKind
import com.arduia.expense.domain.ProfilePicture
import com.arduia.expense.feature.sync.AccountGate
import com.arduia.expense.feature.sync.DriveConnection
import com.arduia.expense.feature.sync.DriveConnectionState
import com.arduia.expense.feature.sync.SyncStopped
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** The Google side of [GoogleProfileController], besides the account itself. */
class GoogleServices(
    val drive: DriveFolder,
    val photos: GooglePhotoSource,
    val cipher: ProfileCipher,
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

/** The profile copy as the Google Drive screen steers it. Each call returns once it has settled. */
interface ProfileCopy {
    /** Null until something happened to the copy; [copyStatusOf] says what the account alone tells. */
    val copyStatus: StateFlow<ProfileCopyStatus?>

    /** For a new account. Only with [fill] is what Google knows about it offered to the profile. */
    suspend fun prepare(
        identity: GoogleIdentity,
        keepCopy: Boolean,
        fill: Boolean,
    )

    /** Turns the copy on, or brings it up to date when it is on already. */
    suspend fun startCopy()

    suspend fun stopCopy()

    /** Drive access was not given: the copy is off, and its status says why. */
    suspend fun refuseCopy()

    /** Stops the copy, runs [forget], then drops everything that belonged to the account. */
    suspend fun leave(forget: suspend () -> Unit)
}

fun copyStatusOf(
    account: StoredGoogleAccount,
    status: ProfileCopyStatus?,
): ProfileCopyStatus =
    status ?: when {
        !account.copyOn -> ProfileCopyStatus.OFF
        account.checked -> ProfileCopyStatus.ON
        else -> ProfileCopyStatus.CHECKING
    }

/**
 * The encrypted profile copy (REQ-ONB-2) on the app's one [connection]. It lives as long as the app, so
 * leaving the profile step never loses an answer. Drive is always read before it is written.
 */
class GoogleProfileController(
    private val scope: CoroutineScope,
    private val connection: DriveConnection,
    private val google: GoogleServices,
    private val local: LocalProfile,
    private val accountGate: AccountGate = AccountGate.Open,
) : ProfileCopy {
    private val status = MutableStateFlow<ProfileCopyStatus?>(null)
    override val copyStatus: StateFlow<ProfileCopyStatus?> = status.asStateFlow()

    val state: StateFlow<GoogleProfileState> =
        combine(connection.state, status) { connected, copy ->
            when (connected) {
                DriveConnectionState.Loading, DriveConnectionState.Unavailable -> GoogleProfileState.Unavailable
                is DriveConnectionState.SignedOut -> {
                    GoogleProfileState.SignedOut(connected.signingIn, connected.problem)
                }
                is DriveConnectionState.SignedIn ->
                    GoogleProfileState.SignedIn(connected.account.email, copyStatusOf(connected.account, copy))
            }
        }.stateIn(scope, SharingStarted.Eagerly, GoogleProfileState.Unavailable)

    val online: StateFlow<Boolean> get() = connection.online

    private val _found = MutableStateFlow(FoundProfile())
    val found: StateFlow<FoundProfile> = _found.asStateFlow()

    private val _copyMissed = MutableSharedFlow<ProfileCopyStatus>(extraBufferCapacity = 1)
    val copyMissed: SharedFlow<ProfileCopyStatus> = _copyMissed.asSharedFlow()

    private val photoComing = MutableStateFlow(false)
    val isPhotoComing: StateFlow<Boolean> = photoComing.asStateFlow()

    private val fromGoogle = MutableStateFlow(FoundProfile())
    private val fromDrive = MutableStateFlow(FoundProfile())

    private val accountJobs = SupervisorJob(scope.coroutineContext[Job])
    private val accountScope = CoroutineScope(scope.coroutineContext + accountJobs)
    private val copying = Mutex()

    private val copyExchange =
        ProfileCopyExchange(
            connection = connection,
            google = google,
            local = local,
            onAllowed = { connection.update { if (it.copyOn) it else it.copy(copyOn = true, pending = true) } },
            onFirstRead = { saved ->
                fromDrive.value = saved
                offer()
                connection.update { it.copy(checked = true) }
            },
            // A save made meanwhile has its own run waiting.
            onWritten = { connection.update { it.copy(pending = false) } },
        )

    init {
        scope.launch {
            connection.ready()
            if (isCopyDue()) forAccount { copy() }
            connection.online.drop(1).collect { isOnline ->
                if (isOnline && isCopyDue()) forAccount { copy() }
            }
        }
    }

    override suspend fun prepare(
        identity: GoogleIdentity,
        keepCopy: Boolean,
        fill: Boolean,
    ) {
        status.value = if (keepCopy) ProfileCopyStatus.CHECKING else ProfileCopyStatus.OFF
        if (!fill) return
        fromGoogle.value = FoundProfile(name = profileNameFrom(identity))
        offer()
        identity.photoUrl?.let { url ->
            photoComing.value = true
            forAccount { offerPhoto(url) }
        }
    }

    override suspend fun startCopy() {
        val before = connection.account ?: return
        status.value = ProfileCopyStatus.CHECKING
        // A copy that is already on stays on when permission is refused; one being turned on does not.
        val isTurningOn = !before.copyOn || !before.checked
        accountScope
            .launch {
                if (before.copyOn) connection.update { it.copy(pending = true) }
                copy(isTurningOn)
            }.join()
    }

    override suspend fun stopCopy() {
        stopJobs()
        connection.update { it.copy(copyOn = false, pending = false) }
        status.value = ProfileCopyStatus.OFF
    }

    override suspend fun refuseCopy() {
        connection.update { it.copy(copyOn = false, pending = false) }
        status.value = ProfileCopyStatus.NEEDS_PERMISSION
    }

    override suspend fun leave(forget: suspend () -> Unit) {
        stopJobs()
        forget()
        fromGoogle.value = FoundProfile()
        fromDrive.value = FoundProfile()
        _found.value = FoundProfile()
        status.value = null
    }

    private suspend fun stopJobs() {
        val running = accountJobs.children.toList()
        accountJobs.cancelChildren()
        running.joinAll()
        photoComing.value = false
    }

    /** The profile was saved on the phone: fills what is still empty and updates the copy when it is on. */
    fun profileSaved(choices: ProfileChoices = ProfileChoices()) {
        val before = currentStatus() ?: return
        forAccount {
            connection.update {
                val all = ProfileChoices(it.choices.name || choices.name, it.choices.picture || choices.picture)
                it.copy(pending = true, choices = all)
            }
            offer()
            copy()
            tellIfMissed(before)
        }
    }

    /** Only a new problem: one that was already on the card is not repeated with every save. */
    private fun tellIfMissed(before: ProfileCopyStatus) {
        val now = currentStatus() ?: return
        if (now in COPY_PROBLEMS && before !in COPY_PROBLEMS) _copyMissed.tryEmit(now)
    }

    private suspend fun offerPhoto(url: String) {
        val isFilled =
            try {
                google.photos.fetch(url)?.let { jpeg ->
                    fromGoogle.update { it.copy(picture = ProfilePicture.Photo(jpeg)) }
                    offer()
                } ?: false
            } finally {
                photoComing.value = false
            }
        if (isFilled) {
            connection.update { it.copy(pending = true) }
            copy()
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
        val choices = connection.account?.choices ?: ProfileChoices()
        val filled = local.isSetUp() && local.fillEmpty(best, choices)
        _found.value = best
        return filled
    }

    private suspend fun copy(isTurningOn: Boolean = false) {
        copying.withLock {
            val account = connection.account
            if (account == null || !(account.copyOn || isTurningOn)) return@withLock
            // What is shown stays until there is a result, also while the account changes underneath.
            status.value = copyStatusOf(account, status.value)
            val result = if (connection.online.value) exchange() else ProfileCopyStatus.OFFLINE
            if (isTurningOn) {
                val isAllowed = result != ProfileCopyStatus.NEEDS_PERMISSION
                connection.update { it.copy(copyOn = isAllowed, pending = it.pending || !it.copyOn) }
            }
            status.value = result
        }
    }

    /** Nothing is read or written before it is clear whose records are on this phone. */
    private suspend fun exchange(): ProfileCopyStatus =
        try {
            if (accountGate.mayGoOn()) copyExchange.update() else ProfileCopyStatus.CHECKING
        } catch (e: SyncStopped) {
            when (e.kind) {
                SyncFailureKind.OFFLINE -> ProfileCopyStatus.OFFLINE
                SyncFailureKind.ACCESS_NEEDED -> ProfileCopyStatus.NEEDS_PERMISSION
                SyncFailureKind.PIN_NEEDED -> ProfileCopyStatus.PIN_NEEDED
                SyncFailureKind.NEWER_VERSION -> ProfileCopyStatus.NEWER_VERSION
                else -> ProfileCopyStatus.FAILED
            }
        }

    private fun currentStatus(): ProfileCopyStatus? = connection.account?.let { copyStatusOf(it, status.value) }

    private fun isCopyDue(): Boolean = connection.account?.let { it.copyOn && (it.pending || !it.checked) } ?: false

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
