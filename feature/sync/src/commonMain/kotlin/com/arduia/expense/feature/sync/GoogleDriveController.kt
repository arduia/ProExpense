package com.arduia.expense.feature.sync

import com.arduia.expense.data.CloudRecords
import com.arduia.expense.data.ConnectivityModeRepository
import com.arduia.expense.data.SyncFailureKind
import com.arduia.expense.data.SyncStatusRepository
import com.arduia.expense.feature.sync.profile.DriveAccessResult
import com.arduia.expense.feature.sync.profile.ProfileCopy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What stays on this phone only, because Drive access was not given. */
enum class DriveDeclined { PROFILE, RECORDS, BOTH }

/** Shorter than this, the turning arrows would only flicker after a tap (REQ-SYNC-4 R9). */
internal const val TAP_SHOWN_MILLIS = 1_200L

/** Record sync as the Google Drive screen steers it. */
class RecordSync(
    val engine: SyncEngine,
    val status: SyncStatusRepository,
    val auto: AutoSyncControl,
    val parts: SyncParts,
    /** How many pairs of entries wait for an answer (REQ-SYNC-3 R17). */
    val toCheck: Flow<Int>,
)

/**
 * The Google Drive screen: one account, and an own choice for the profile and for the records (REQ-SYNC-2). It
 * lives as long as the app, so leaving the screen stops nothing.
 */
class GoogleDriveController(
    private val scope: CoroutineScope,
    private val connection: DriveConnection,
    private val profile: ProfileCopy,
    private val records: RecordSync,
    private val connectivity: ConnectivityModeRepository,
) : CloudRecords {
    private val steps = MutableStateFlow(DriveSteps())

    /** Looked for only while signed in: without an account there is no second phone. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val toCheck =
        connection.state
            .map { it is DriveConnectionState.SignedIn }
            .distinctUntilChanged()
            .flatMapLatest { if (it) records.toCheck else flowOf(0) }
    private val sync =
        combine(
            records.status.status,
            records.engine.phase,
            connectivity.offline,
            records.parts.keys.lock,
            toCheck,
        ) { status, phase, offline, lock, toCheck ->
            SyncNow(status, phase as? SyncPhase.Running, offline, lock, toCheck)
        }.onStart { records.parts.keys.current() }

    val state: StateFlow<GoogleDriveUiState> =
        combine(connection.state, profile.copyStatus, steps, sync, ::googleDriveUiState)
            .stateIn(scope, SharingStarted.Eagerly, GoogleDriveUiState.Loading)

    /** Taps and PIN entries that have not settled yet. */
    private val handling = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val pending: StateFlow<Pending?> =
        connection.state
            .map { (it as? DriveConnectionState.SignedIn)?.account?.recordsOn == true }
            .distinctUntilChanged()
            .flatMapLatest { isOn ->
                flow {
                    emit(null)
                    if (isOn) emitAll(pendingChanges(records.parts.rows, records.engine))
                }
            }.stateIn(scope, SharingStarted.Eagerly, null)

    /** Whether the records are in the cloud, for every screen that says so (REQ-SYNC-4). */
    val cloudStatus: StateFlow<CloudStatus> =
        combine(state, pending, records.engine.ended, handling) { _, _, _, _ -> currentCloudStatus() }
            // While the account is being removed the last answer stays.
            .filterNotNull()
            .stateIn(scope, SharingStarted.Eagerly, CloudStatus.Unknown)

    private val mutableTapFailed = MutableSharedFlow<WaitReason>(extraBufferCapacity = 1)

    /** Why a sync that was started with [tapSync] did not go through; never for any other sync (R14). */
    val tapFailed: SharedFlow<WaitReason> = mutableTapFailed.asSharedFlow()

    private val mutableDeclined = MutableSharedFlow<DriveDeclined>(extraBufferCapacity = 1)
    val declined: SharedFlow<DriveDeclined> = mutableDeclined.asSharedFlow()

    /** The latest tap on each switch; it takes over from the one before. */
    private val profileJob = MutableStateFlow<Job?>(null)
    private val recordsJob = MutableStateFlow<Job?>(null)

    fun signIn(
        keepProfile: Boolean,
        keepRecords: Boolean,
    ) {
        if (!keepProfile && !keepRecords) return
        scope.launch {
            signIn(keepProfile, keepRecords, fill = keepProfile) {
                if (keepProfile) profile.stopCopy()
                tellDeclined(keepProfile, keepRecords)
            }
        }
    }

    /**
     * Returns once everything chosen has settled. With [fill] Google's name and picture are offered to the profile;
     * [onRefused] runs when Drive access was not given.
     */
    internal suspend fun signIn(
        keepProfile: Boolean,
        keepRecords: Boolean,
        fill: Boolean,
        onRefused: suspend () -> Unit,
    ) {
        connection.signIn(keepProfile) { identity ->
            setSteps(DriveStep.ASKING, keepProfile, keepRecords)
            profile.prepare(identity, keepProfile, fill)
        } ?: return
        if (keepProfile || keepRecords) keep(keepProfile, keepRecords, onRefused)
    }

    /** Asks for Drive access when it is needed, then turns on what is asked for. */
    internal suspend fun keep(
        keepProfile: Boolean,
        keepRecords: Boolean,
        onRefused: suspend () -> Unit,
    ) {
        try {
            setSteps(DriveStep.ASKING, keepProfile, keepRecords)
            if (isAllowed()) {
                if (keepRecords) startRecords()
                run(keepProfile, keepRecords)
            } else {
                onRefused()
            }
        } finally {
            setSteps(DriveStep.NONE, keepProfile, keepRecords)
        }
    }

    fun setProfile(on: Boolean) =
        profileJob.takeOver { previous ->
            if (on) {
                previous?.join()
                turnOn(isProfile = true)
            } else {
                stopping(isProfile = true) {
                    previous?.cancelAndJoin()
                    profile.stopCopy()
                }
            }
        }

    fun setRecords(on: Boolean) =
        recordsJob.takeOver { previous ->
            if (on) {
                previous?.join()
                turnOn(isProfile = false)
            } else {
                stopping(isProfile = false) {
                    previous?.cancelAndJoin()
                    stopRecords()
                }
            }
        }

    /** Cloud sync was left with the notice on it (REQ-MORE-5 R16). */
    fun copyDeletionSeen() = records.status.copyDeletionSeen()

    fun setAuto(enabled: Boolean) {
        records.status.setAuto(enabled)
        records.auto.apply(enabled, records.status.status.value.wifiOnly)
    }

    fun setWifiOnly(wifiOnly: Boolean) {
        records.status.setWifiOnly(wifiOnly)
        records.auto.apply(records.status.status.value.autoEnabled, wifiOnly)
    }

    /** The same switch for every cloud feature, wherever it is shown (REQ-SYNC-3 R38, R40). */
    fun setOffline(offline: Boolean) = connectivity.setOffline(offline)

    /** Brings everything that is on up to date; the retry for every problem but missing access. */
    fun syncNow() = forWhatIsOn { keepProfile, keepRecords -> run(keepProfile, keepRecords) }

    /** The copy can be read again; said before the sync, so that nothing asks for the PIN once more. */
    fun pinEntered() {
        val shown = state.value as? GoogleDriveUiState.SignedIn
        handling.update { it + 1 }
        records.status.pinEntered()
        scope.launch {
            try {
                if (shown != null && !shown.isAsking) syncShown(shown)
            } finally {
                handling.update { it - 1 }
            }
        }
    }

    /** A tap on the cloud on Home: like [syncNow], but shown long enough to be seen, and it says why it failed. */
    fun tapSync() {
        val shown = state.value as? GoogleDriveUiState.SignedIn ?: return
        val canSync = cloudStatus.value.let { it == CloudStatus.Synced || it is CloudStatus.Waiting }
        if (!canSync || !handling.compareAndSet(0, 1)) return
        scope.launch {
            val outcome =
                try {
                    coroutineScope {
                        launch { delay(TAP_SHOWN_MILLIS) }
                        syncShown(shown)
                    }
                } finally {
                    handling.update { it - 1 }
                }
            when ((outcome as? SyncOutcome.Failed)?.kind) {
                SyncFailureKind.OFFLINE -> mutableTapFailed.tryEmit(WaitReason.NO_CONNECTION)
                SyncFailureKind.DRIVE_ERROR -> mutableTapFailed.tryEmit(WaitReason.REFUSED)
                else -> Unit
            }
        }
    }

    /** Opens Google's window when it is needed. A no leaves everything as it is. */
    fun allowAccess() =
        forWhatIsOn { keepProfile, keepRecords ->
            setSteps(DriveStep.ASKING, keepProfile, keepRecords)
            if (isAllowed()) run(keepProfile, keepRecords)
        }

    /** Forgets the account on this phone. The profile, the records and the files in Drive stay (R9). */
    fun remove() {
        scope.launch { removeAccount() }
    }

    /** What is on starts, or starts again, and has settled when this returns. */
    internal suspend fun goOn() {
        val account = connection.account ?: return
        run(account.copyOn, account.recordsOn)
    }

    override suspend fun isOn(): Boolean = connection.recordsOn()

    override suspend fun hasAccount(): Boolean = connection.ready() is DriveConnectionState.SignedIn

    /** Runs in the app's own scope, so leaving the screen does not leave it half done. */
    override suspend fun turnOff() {
        connection.ready()
        setRecords(false)
        recordsJob.value?.join()
        records.parts.keys.forget()
    }

    override suspend fun removeAccount() {
        connection.ready()
        val shown = state.first { it != GoogleDriveUiState.Loading } as? GoogleDriveUiState.SignedIn ?: return
        scope
            .launch {
                steps.update { it.copy(frozen = shown) }
                listOf(profileJob, recordsJob).forEach { it.value?.cancelAndJoin() }
                stopRecords()
                profile.leave {
                    records.status.reset()
                    // Another account has another copy.
                    records.parts.keys.forget()
                    records.parts.rows.forgetFiles()
                    connection.forget()
                }
                steps.value = DriveSteps()
            }.join()
    }

    /** Returns once the records have settled; the profile copy goes on by itself, and nobody waits for it. */
    private suspend fun syncShown(shown: GoogleDriveUiState.SignedIn): SyncOutcome? {
        if (shown.profile.on && !shown.profile.line.isBusy) {
            scope.launch { run(keepProfile = true, keepRecords = false) }
        }
        return if (shown.records.on) run(keepProfile = false, keepRecords = true) else null
    }

    /** Reads the newest of each, in the order in which one leads to the next: [combine] may still hold older ones. */
    private fun currentCloudStatus(): CloudStatus? {
        if (steps.value.frozen != null) return null
        val isHandling = handling.value > 0
        val ended = records.engine.ended.value
        val waiting = pending.value
        return cloudStatus(state.value, waiting, SyncProgress(ended, isHandling))
    }

    private suspend fun turnOn(isProfile: Boolean) = keep(isProfile, !isProfile) { tellDeclined(isProfile, !isProfile) }

    private suspend fun stopping(
        isProfile: Boolean,
        stop: suspend () -> Unit,
    ) {
        steps.update { if (isProfile) it.copy(profile = DriveStep.STOPPING) else it.copy(records = DriveStep.STOPPING) }
        stop()
        steps.update { if (isProfile) it.copy(profile = DriveStep.NONE) else it.copy(records = DriveStep.NONE) }
    }

    /** The settings are kept while records are off, so they apply again from here. */
    internal suspend fun startRecords() {
        records.status.copyWanted()
        connection.setRecordsOn(true)
        records.status.status.value
            .let { records.auto.apply(it.autoEnabled, it.wifiOnly) }
    }

    /** Off is stored first, so that no other sync starts in between. */
    internal suspend fun stopRecords() {
        connection.setRecordsOn(false)
        records.auto.apply(false, records.status.status.value.wifiOnly)
        records.engine.stop()
    }

    private fun forWhatIsOn(block: suspend (keepProfile: Boolean, keepRecords: Boolean) -> Unit) {
        val shown = state.value as? GoogleDriveUiState.SignedIn ?: return
        if (shown.isAsking || shown.isWorking) return
        scope.launch {
            try {
                block(shown.profile.on, shown.records.on)
            } finally {
                setSteps(DriveStep.NONE, shown.profile.on, shown.records.on)
            }
        }
    }

    /** One step ends when its own part has settled, whatever the other part does. Returns how the records went. */
    private suspend fun run(
        keepProfile: Boolean,
        keepRecords: Boolean,
    ): SyncOutcome? {
        setSteps(DriveStep.STARTING, keepProfile, keepRecords)
        var outcome: SyncOutcome? = null
        coroutineScope {
            if (keepProfile) {
                launch {
                    profile.startCopy()
                    setSteps(DriveStep.NONE, keepProfile = true, keepRecords = false)
                }
            }
            if (keepRecords) {
                launch {
                    outcome = records.engine.sync()
                    setSteps(DriveStep.NONE, keepProfile = false, keepRecords = true)
                }
            }
        }
        return outcome
    }

    /** Without a connection the choice stands and the copy follows later. */
    private suspend fun isAllowed(): Boolean = connection.access(mayAsk = true) != DriveAccessResult.NotGiven

    private fun tellDeclined(
        keepProfile: Boolean,
        keepRecords: Boolean,
    ) {
        // The account was removed meanwhile, so nothing was declined.
        if (connection.account == null) return
        mutableDeclined.tryEmit(
            when {
                keepProfile && keepRecords -> DriveDeclined.BOTH
                keepProfile -> DriveDeclined.PROFILE
                else -> DriveDeclined.RECORDS
            },
        )
    }

    /** A part that is being turned off keeps saying so. */
    private fun setSteps(
        step: DriveStep,
        keepProfile: Boolean,
        keepRecords: Boolean,
    ) = steps.update {
        it.copy(
            profile = if (keepProfile && it.profile != DriveStep.STOPPING) step else it.profile,
            records = if (keepRecords && it.records != DriveStep.STOPPING) step else it.records,
        )
    }

    private fun MutableStateFlow<Job?>.takeOver(block: suspend (previous: Job?) -> Unit) {
        val previous = value
        value = scope.launch { block(previous) }
    }
}
