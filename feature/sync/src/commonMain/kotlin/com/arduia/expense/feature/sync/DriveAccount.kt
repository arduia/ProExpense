package com.arduia.expense.feature.sync

import com.arduia.expense.data.AccountCopies
import com.arduia.expense.data.AccountFile
import com.arduia.expense.data.AccountKept
import com.arduia.expense.data.AccountRepository
import com.arduia.expense.data.AmountsText
import com.arduia.expense.data.ClearDataRepository
import com.arduia.expense.data.DataAmounts
import com.arduia.expense.data.ProfileRepository
import com.arduia.expense.data.Result
import com.arduia.expense.data.SignInQuestion
import com.arduia.expense.data.SyncFailureKind
import com.arduia.expense.data.since
import com.arduia.expense.domain.Account
import com.arduia.expense.domain.ProfilePicture
import com.arduia.expense.feature.sync.profile.OpenedCopy
import com.arduia.expense.feature.sync.profile.ProfileCipher
import com.arduia.expense.feature.sync.profile.ProfileFile
import com.arduia.expense.feature.sync.profile.SignInStep
import com.arduia.expense.feature.sync.profile.StoredGoogleAccount
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** What is on this phone and belongs to its user. */
class LocalAccount(
    val accounts: AccountRepository,
    val copies: AccountCopies,
    val data: ClearDataRepository,
    val profile: ProfileRepository,
)

/**
 * The user's account in Google Drive (REQ-PRD-5). It is saved there as soon as anything is, and a phone that finds
 * one joins it; only when something was recorded here before, the user is asked first.
 */
class DriveAccount(
    private val connection: DriveConnection,
    parts: SyncParts,
    private val local: LocalAccount,
    private val profileCipher: ProfileCipher,
    private val remote: () -> DriveRemoteDataSource,
) : AccountGate {
    private val folder = AccountFolder(parts)
    private val lock = Mutex()
    private val problem = MutableStateFlow<SyncFailureKind?>(null)
    private val mutableQuestion = MutableStateFlow<SignInQuestion?>(null)
    val question: StateFlow<SignInQuestion?> = mutableQuestion.asStateFlow()

    /** What the open question is about; it goes into the account with the key. */
    private var asked: DataAmounts? = null

    val kept: Flow<AccountKept> =
        combine(connection.state, connection.online, local.accounts.observe(), problem, ::keptOf).distinctUntilChanged()

    private fun keptOf(
        state: DriveConnectionState,
        isOnline: Boolean,
        account: Account?,
        problem: SyncFailureKind?,
    ): AccountKept =
        when (state) {
            DriveConnectionState.Loading -> AccountKept.LOOKING
            is DriveConnectionState.SignedIn ->
                when {
                    !state.account.copyOn && !state.account.recordsOn -> AccountKept.OFF
                    !isOnline || problem == SyncFailureKind.OFFLINE -> AccountKept.WAITING
                    state.account.step == SignInStep.SETTLED && account?.isSaved == true -> AccountKept.SAVED
                    problem == SyncFailureKind.ACCESS_NEEDED -> AccountKept.NO_ACCESS
                    problem == SyncFailureKind.PIN_NEEDED -> AccountKept.PIN_NEEDED
                    problem != null -> AccountKept.FAILED
                    else -> AccountKept.LOOKING
                }
            else -> AccountKept.OFF
        }

    override suspend fun mayGoOn(drive: DriveRemoteDataSource?): Boolean =
        lock.withLock {
            when (connection.account?.step) {
                SignInStep.SETTLED -> true
                SignInStep.NEW -> reporting { look(drive ?: remote()) }
                SignInStep.ASKED, null -> false
            }
        }

    /** True when there is nothing to ask. */
    private suspend fun look(drive: DriveRemoteDataSource): Boolean {
        val amounts =
            local.data
                .observeAmounts()
                .first()
        val open = if (amounts.isNothingRecorded) null else questionAbout(drive, amounts)
        if (open == null) {
            settled()
        } else {
            connection.update { it.copy(step = SignInStep.ASKED) }
            mutableQuestion.value = open
        }
        return open == null
    }

    private suspend fun questionAbout(
        drive: DriveRemoteDataSource,
        amounts: DataAmounts,
    ): SignInQuestion? {
        val content = folder.read(drive, mayBegin = false)
        val saved = local.copies.accountIn(content.files)
        val here = here()
        val before = here.keptAmounts?.takeIf { here.keptFrom == saved }?.let(AmountsText::read)
        val new = if (before == null) amounts else amounts.since(before)
        val hasProfile = saved != null || content.hasRecords
        return when {
            here.keptFrom != null && here.keptFrom != saved -> {
                SignInQuestion.OtherProfile(nameIn(drive, content), amounts)
            }
            new.isNothingRecorded || !hasProfile || here.id == saved -> null
            else -> SignInQuestion.Add(nameIn(drive, content), new).also { asked = new }
        }
    }

    private suspend fun nameIn(
        drive: DriveRemoteDataSource,
        content: AccountFolder.Content,
    ): String? {
        val accountId = connection.account?.id ?: return null
        val bytes = content.profileFileId?.let { drive.download(it).orStop() }
        val opened = bytes?.let { profileCipher.open(it, accountId) } as? OpenedCopy.Content
        return opened?.let { ProfileFile.decode(it.bytes)?.name }?.ifBlank { null }
    }

    /** Failing here fails nothing else: the records are in Drive, and the account is tried again. */
    override suspend fun keep(
        drive: DriveRemoteDataSource?,
        hasNews: Boolean,
    ) {
        lock.withLock {
            val isDue = connection.account?.isKept() == true && (hasNews || !here().isSaved)
            if (isDue) {
                try {
                    reporting { exchange(drive ?: remote(), summary = null) }
                } catch (_: SyncStopped) {
                    // [problem] says why.
                }
            }
        }
    }

    private fun StoredGoogleAccount.isKept() = step == SignInStep.SETTLED && (copyOn || recordsOn)

    private suspend fun here(): Account =
        when (val account = local.accounts.ensure()) {
            is Result.Success -> account.data
            is Result.Error -> throw SyncStopped(SyncFailureKind.UNREADABLE)
        }

    /** First Drive, then this phone: whatever stops in between is done again and changes nothing twice. */
    private suspend fun exchange(
        drive: DriveRemoteDataSource,
        summary: String?,
        beforeTaken: suspend () -> Unit = {},
    ) {
        val files = upload(drive, summary)
        if (local.copies.missing(files) != null) throw SyncStopped(SyncFailureKind.DRIVE_ERROR)
        beforeTaken()
        if (!local.copies.take(files)) throw SyncStopped(SyncFailureKind.UNREADABLE)
    }

    private suspend fun upload(
        drive: DriveRemoteDataSource,
        summary: String?,
    ): List<AccountFile> {
        val content = folder.read(drive, mayBegin = true)
        val upload = local.copies.missing(content.files, summary) ?: return content.files
        folder.write(drive, content, upload)
        // Read back, because only what Drive gives back is saved.
        return folder.read(drive, mayBegin = true).files
    }

    /** Ends with the reason why not as [SyncStopped]. */
    internal suspend fun save() =
        lock.withLock {
            reporting { exchange(remote(), summary = null) }
        }

    /** True when this phone's key is in the profile and the records can follow. */
    internal suspend fun join(): Boolean =
        lock.withLock {
            val amounts = asked
            mutableQuestion.value = SignInQuestion.Adding
            try {
                reporting { exchange(remote(), amounts?.let(AmountsText::write)) { settled() } }
                true
            } catch (e: SyncStopped) {
                // Once the key is in Drive the rest follows by itself.
                val isJoined = connection.account?.step == SignInStep.SETTLED
                if (!isJoined) mutableQuestion.value = SignInQuestion.NotAdded(e.kind.need())
                isJoined
            }
        }

    internal fun answered() {
        asked = null
        mutableQuestion.value = null
    }

    /** The records here were not the user's: they go, and with them everything that says whose they were. */
    internal suspend fun leaveRecords(): Result<Unit> =
        lock.withLock {
            val steps =
                listOf<suspend () -> Result<Any>>(
                    { local.data.clearRecords() },
                    { local.profile.saveProfile("", ProfilePicture.None) },
                    { local.accounts.startNew() },
                )
            val failed = steps.firstNotNullOfOrNull { it() as? Result.Error }
            if (failed == null) settled()
            failed ?: Result.Success(Unit)
        }

    private suspend fun settled() = connection.update { it.copy(step = SignInStep.SETTLED) }

    private suspend fun <T> reporting(block: suspend () -> T): T =
        try {
            block().also { problem.value = null }
        } catch (e: SyncStopped) {
            problem.value = e.kind
            throw e
        }
}
