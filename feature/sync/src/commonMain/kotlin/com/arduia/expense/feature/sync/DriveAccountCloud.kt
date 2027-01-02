package com.arduia.expense.feature.sync

import com.arduia.expense.data.AccountCloud
import com.arduia.expense.data.AccountKept
import com.arduia.expense.data.AccountRepository
import com.arduia.expense.data.CloudSave
import com.arduia.expense.data.Result
import com.arduia.expense.data.SignInQuestion
import com.arduia.expense.data.SyncFailureKind
import com.arduia.expense.data.SyncStatusRepository
import com.arduia.expense.feature.sync.profile.DriveAccessResult
import com.arduia.expense.feature.sync.profile.SignInStep
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/** [DriveAccount] as the screens steer it. It works in the app's own [scope], so leaving a screen stops nothing. */
class DriveAccountCloud(
    private val scope: CoroutineScope,
    private val account: DriveAccount,
    private val controller: GoogleDriveController,
    private val connection: DriveConnection,
    accounts: AccountRepository,
    status: SyncStatusRepository,
) : AccountCloud {
    override val question: StateFlow<SignInQuestion?> = account.question
    override val kept: Flow<AccountKept> = account.kept

    init {
        // With records on, every sync takes the account along.
        scope.launch {
            combine(connection.state, connection.online, accounts.observe(), status.status) { state, online, now, sync ->
                val google = (state as? DriveConnectionState.SignedIn)?.account
                val isAlone = google != null && google.copyOn && !google.recordsOn && google.step == SignInStep.SETTLED
                isAlone && online && !sync.isDeletionOpen && now != null && !now.isSaved
            }.distinctUntilChanged()
                .collectLatest { isDue -> if (isDue) account.keep() }
        }
        scope.launch {
            // A changed setting does not wait for the next entry.
            combine(connection.state, accounts.observe()) { state, now ->
                val google = (state as? DriveConnectionState.SignedIn)?.account
                val hasChange = now != null && !now.isSaved && now.changedAtEpochMillis > 0
                google?.recordsOn == true && google.step == SignInStep.SETTLED && hasChange
            }.distinctUntilChanged()
                .collectLatest { isDue -> if (isDue) controller.goOn() }
        }
    }

    override suspend fun add() =
        scope
            .async {
                if (account.join()) {
                    controller.goOn()
                    account.answered()
                }
            }.await()

    override suspend fun goOnWithoutRecords() =
        scope
            .async {
                if (account.leaveRecords() is Result.Success) {
                    account.answered()
                    controller.goOn()
                }
            }.await()

    override suspend fun decline() =
        scope
            .async {
                controller.removeAccount()
                account.answered()
            }.await()

    override suspend fun hold() = controller.stopRecords()

    override suspend fun release() {
        controller.startRecords()
        scope.launch { controller.goOn() }
    }

    override suspend fun save(): CloudSave =
        scope
            .async {
                try {
                    if (connection.access(mayAsk = true) == DriveAccessResult.NotGiven) {
                        throw SyncStopped(SyncFailureKind.ACCESS_NEEDED)
                    }
                    account.save()
                    CloudSave.Saved
                } catch (e: SyncStopped) {
                    e.kind.need()?.let(CloudSave::NotPossible) ?: CloudSave.Failed
                }
            }.await()
}
