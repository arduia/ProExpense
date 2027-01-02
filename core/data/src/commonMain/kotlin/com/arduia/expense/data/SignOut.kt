package com.arduia.expense.data

import com.arduia.expense.domain.Account
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface SignOutState {
    data object Closed : SignOutState

    /** Nothing can be chosen before it is known what is saved. */
    data object Checking : SignOutState

    /** The cloud has everything, and it was read back just now. */
    data object Saved : SignOutState

    data class Unsaved(
        val unsent: UnsentEntries,
    ) : SignOutState

    /** [unsent] may be empty: then only the proof is missing. */
    data class NotSaved(
        val need: CloudNeed?,
        val unsent: UnsentEntries,
    ) : SignOutState

    /** The user does not keep records in the cloud. */
    data object OnlyCopy : SignOutState

    data class AccountNotSaved(
        val need: CloudNeed? = null,
    ) : SignOutState

    /** Without removing anything; done in a moment. */
    data object Leaving : SignOutState

    data object Removing : SignOutState
}

/** What a sign-out has still to do; kept over a restart. */
data class SignOutStep(
    val isRemoving: Boolean,
    val wasRecordsOn: Boolean,
    /** Nothing is removed when something was changed later. Null when the user said to remove it anyway. */
    val checkedAt: Long?,
    val keptFrom: String?,
    val keptAmounts: String?,
)

interface SignOutMark {
    var step: SignOutStep?
}

/** What [SignOut] works on. */
class SignOutParts(
    val accounts: AccountRepository,
    val cloud: AccountCloud,
    val backup: CloudBackup,
    val records: CloudRecords,
    val rows: SyncRowRepository,
    val data: ClearDataRepository,
    /** Unfinished entries and notices, which name records too. */
    val stores: List<PersonalDataStore>,
)

/**
 * Signing out (REQ-PRD-5 R12-R16): first a proof that everything is in the cloud, then the choice, then a new account.
 * It works in the app's own [scope]; leaving the screen does not leave it half done.
 */
class SignOut(
    private val scope: CoroutineScope,
    private val parts: SignOutParts,
    private val mark: SignOutMark,
) {
    private val lock = Mutex()
    private val mutableState =
        MutableStateFlow(if (mark.step?.isRemoving == true) SignOutState.Removing else SignOutState.Closed)
    val state: StateFlow<SignOutState> = mutableState.asStateFlow()

    private val mutableDone = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val done: Flow<Unit> = mutableDone.asSharedFlow()

    private var checking: Job? = null

    /** True when the app was closed in the middle; then [finish] has to end before anything is sent or shown. */
    val isUnfinished: Boolean get() = mark.step != null

    fun open() = check(maySave = false)

    /** Sends what is not saved; the switch to remove stays with the user. */
    fun save() = check(maySave = true)

    private fun check(maySave: Boolean) {
        if (isWorking()) return
        checking?.cancel()
        mutableState.value = SignOutState.Checking
        checking = scope.launch { mutableState.value = prove(maySave) }
    }

    fun close() {
        if (isWorking()) return
        checking?.cancel()
        mutableState.value = SignOutState.Closed
    }

    private fun isWorking() = state.value == SignOutState.Removing || state.value == SignOutState.Leaving

    private suspend fun prove(maySave: Boolean): SignOutState {
        val hasRecords = parts.records.isOn()
        val unsent = if (hasRecords) parts.rows.unsent() else UnsentEntries()
        if (!maySave && unsent.changes > 0) return SignOutState.Unsaved(unsent)
        if (hasRecords) {
            val saved = parts.backup.saveNow()
            if (saved != CloudSave.Saved) return SignOutState.NotSaved(saved.need, parts.rows.unsent())
        }
        val account = if (maySave || isAccountKept(hasRecords)) parts.cloud.save() else null
        val isNothingHere =
            parts.data
                .observeAmounts()
                .first()
                .isNothingRecorded
        return when {
            account != CloudSave.Saved -> SignOutState.AccountNotSaved(account?.need)
            hasRecords || isNothingHere -> SignOutState.Saved
            else -> SignOutState.OnlyCopy
        }
    }

    /** Otherwise the user keeps nothing in the cloud, and looking must not change that. */
    private suspend fun isAccountKept(hasRecords: Boolean) =
        hasRecords || here()?.savedAtEpochMillis != null || parts.cloud.kept.first() != AccountKept.OFF

    private val CloudSave.need get() = (this as? CloudSave.NotPossible)?.need

    private suspend fun here(): Account? = (parts.accounts.ensure() as? Result.Success)?.data

    /** [anyway]: the user was told what cannot come back. */
    fun signOut(
        remove: Boolean,
        anyway: Boolean = false,
    ) {
        if (isWorking() || state.value == SignOutState.Checking) return
        val before = state.value
        mutableState.value = if (remove) SignOutState.Checking else SignOutState.Leaving
        checking =
            scope.launch {
                val problem = if (remove && !anyway) proveAgain(before) else null
                if (problem == null) leave(remove, mayLose = anyway) else mutableState.value = problem
            }
    }

    private var checkedAt: Long? = null

    /** An entry may have been added since; the moment is kept, so that even the last one is noticed. */
    private suspend fun proveAgain(before: SignOutState): SignOutState? {
        val proof = if (before == SignOutState.Saved) prove(maySave = false) else before
        checkedAt = parts.rows.observeChanges().first()
        val unsent = parts.rows.unsent()
        return when {
            proof != SignOutState.Saved -> proof
            parts.records.isOn() && unsent.changes > 0 -> SignOutState.Unsaved(unsent)
            else -> null
        }
    }

    private suspend fun leave(
        remove: Boolean,
        mayLose: Boolean,
    ) {
        val account = here()
        val amounts =
            parts.data
                .observeAmounts()
                .first()
        // The same step for an app that is closed from here on.
        val isKept = !remove && account?.savedAtEpochMillis != null && !amounts.isNothingRecorded
        mark.step =
            SignOutStep(
                isRemoving = remove,
                wasRecordsOn = parts.records.isOn(),
                checkedAt = if (mayLose) null else checkedAt,
                keptFrom = if (isKept) account?.id else account?.keptFrom.takeIf { !remove },
                keptAmounts = if (isKept) AmountsText.write(amounts) else account?.keptAmounts.takeIf { !remove },
            )
        if (remove) mutableState.value = SignOutState.Removing
        finish()
    }

    /** Ends what was begun; whoever asks second only waits. */
    suspend fun finish() {
        lock.withLock {
            val step = mark.step ?: return
            parts.cloud.hold()
            val isCleared = !step.isRemoving || clear(step)
            if (isCleared) {
                parts.records.removeAccount()
                parts.accounts.startNew(step.keptFrom, step.keptAmounts)
            } else if (step.wasRecordsOn) {
                parts.cloud.release()
            }
            mark.step = null
            mutableState.value = if (isCleared) SignOutState.Closed else SignOutState.Unsaved(parts.rows.unsent())
            if (isCleared) mutableDone.tryEmit(Unit)
        }
    }

    private suspend fun clear(step: SignOutStep): Boolean {
        val amounts =
            parts.data
                .observeAmounts()
                .first()
        // Nothing left: it was closed right after they were removed.
        val cleared = amounts.isNothingRecorded || parts.data.clearRecords(step.checkedAt) == Result.Success(true)
        if (cleared) parts.stores.forEach { store -> runCatching { store.clear() } }
        return cleared
    }
}
