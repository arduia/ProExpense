package com.arduia.expense.feature.importexport

import com.arduia.expense.data.AccountBackup
import com.arduia.expense.data.BackupComparison
import com.arduia.expense.data.BackupEntries
import com.arduia.expense.data.ClearDataRepository
import com.arduia.expense.data.CloudBackup
import com.arduia.expense.data.CloudBackupFiles
import com.arduia.expense.data.CloudPlace
import com.arduia.expense.data.ImportExportRepository
import com.arduia.expense.data.LastBackupStore
import com.arduia.expense.data.RestoreSummary
import com.arduia.expense.data.Result
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class RestoreStep {
    /** Where a backup is chosen. */
    LIST,
    PASSWORD,
    READING,
    UNREADABLE,
    NEWER_APP,
    REVIEW,
    RESTORING,
    RESTORED,

    /** Both leave everything as it was. */
    FAILED,
    STOPPED,
}

data class RestoreState(
    val step: RestoreStep = RestoreStep.LIST,
    val source: BackupSource? = null,
    /** Android's file window is asked for, or open. */
    val isChoosingFile: Boolean = false,
    val password: String = "",
    val isPasswordWrong: Boolean = false,
    /** It was opened with a password. */
    val isUnlocked: Boolean = false,
    val comparison: BackupComparison? = null,
    val withSettings: Boolean = false,
    val summary: RestoreSummary? = null,
) {
    val hasNew: Boolean get() = (comparison?.new?.entries ?: 0) > 0
    val canRestore: Boolean
        get() = comparison != null && (hasNew || (withSettings && comparison.hasSettings))
}

/** Opens a backup, says what is new in it and brings it back, completely or not at all (REQ-IE-2 R12 to R18). */
class RestoreSession(
    private val scope: CoroutineScope,
    private val repository: ImportExportRepository,
    private val reader: BackupReader,
    private val data: ClearDataRepository,
    private val last: LastBackupStore,
    private val account: AccountBackup,
    private val cloud: CloudBackup,
    cloudFiles: CloudBackupFiles,
) {
    private val mutableState = MutableStateFlow(RestoreState())
    val state: StateFlow<RestoreState> = mutableState.asStateFlow()

    val backups =
        CloudImportController(
            scope = scope,
            cloud = cloud,
            files = cloudFiles,
            onDeleted = { file -> if (last.observe().first()?.isThe(file) == true) last.forget() },
            onOpened = { file, content -> open(BackupSource.Fetched(file.name, file.savedAtEpochMillis, content)) },
        )

    private var files: Map<String, String> = emptyMap()

    /** Set when the account in the backup becomes the one of this phone. */
    private var savedAccount: String? = null
    private var work: Job? = null

    /** The cloud is asked only once someone wants to see what is there. */
    fun follow() = backups.follow()

    fun close() {
        work?.cancel()
        backups.close()
        leave()
    }

    fun chooseFile() = mutableState.update { it.copy(isChoosingFile = true) }

    /** Null when the window was closed without a file, or there is none. */
    fun fileChosen(file: BackupSource.ChosenFile?) {
        mutableState.update { it.copy(isChoosingFile = false) }
        if (file != null && state.value.step != RestoreStep.RESTORING) {
            backups.stopOpening()
            open(file)
        }
    }

    private fun open(source: BackupSource) {
        files = emptyMap()
        mutableState.value = RestoreState(source = source)
        read(source, password = "")
    }

    fun setPassword(password: String) = mutableState.update { it.copy(password = password, isPasswordWrong = false) }

    fun unlock() {
        val shown = state.value
        if (shown.step != RestoreStep.PASSWORD || shown.password.isBlank()) return
        shown.source?.let { read(it, shown.password) }
    }

    private fun read(
        source: BackupSource,
        password: String,
    ) {
        work?.cancel()
        mutableState.update { it.copy(step = RestoreStep.READING, isPasswordWrong = false) }
        work = scope.launch { show(reader.read(source, password), hasPassword = password.isNotBlank()) }
    }

    private suspend fun show(
        read: BackupRead,
        hasPassword: Boolean,
    ) {
        when (read) {
            BackupRead.NeedsPassword ->
                mutableState.update { it.copy(step = RestoreStep.PASSWORD, isPasswordWrong = hasPassword) }
            BackupRead.NewerApp -> goTo(RestoreStep.NEWER_APP)
            BackupRead.Unreadable -> goTo(RestoreStep.UNREADABLE)
            is BackupRead.Opened -> review(read.files, hasPassword)
        }
    }

    private suspend fun review(
        opened: Map<String, String>,
        hasPassword: Boolean,
    ) {
        val comparison = (repository.compare(opened) as? Result.Success)?.data
        val isEmptyPhone = data.observeAmounts().first().isNothingRecorded
        if (comparison == null || !comparison.isUsable) {
            goTo(RestoreStep.UNREADABLE)
            return
        }
        files = opened - BackupEntries.ACCOUNT
        // A phone in use, or signed in, keeps the account it has.
        savedAccount = opened[BackupEntries.ACCOUNT].takeIf { hasPassword && isEmptyPhone && !hasProfile() }
        mutableState.update {
            it.copy(
                step = RestoreStep.REVIEW,
                password = "",
                isUnlocked = hasPassword,
                comparison = comparison,
                // What is on a phone in use stays unless the user says otherwise (R16).
                withSettings = isEmptyPhone && comparison.hasSettings,
            )
        }
    }

    private suspend fun hasProfile() = cloud.place.first { it !is CloudPlace.Loading } is CloudPlace.SignedIn

    private fun goTo(step: RestoreStep) = mutableState.update { it.copy(step = step) }

    fun setWithSettings(withSettings: Boolean) = mutableState.update { it.copy(withSettings = withSettings) }

    /** From the review, and "Try again" after nothing was changed. */
    fun restore() {
        val shown = state.value
        val isReady = shown.step == RestoreStep.REVIEW || shown.step == RestoreStep.FAILED
        if (!isReady || !shown.canRestore) return
        goTo(RestoreStep.RESTORING)
        work =
            scope.launch {
                val result =
                    try {
                        repository.restore(files, shown.withSettings)
                    } catch (_: CancellationException) {
                        null
                    }
                if (result is Result.Success) savedAccount?.let { account.adopt(it) }
                mutableState.update {
                    when (result) {
                        is Result.Success -> it.copy(step = RestoreStep.RESTORED, summary = result.data)
                        is Result.Error -> it.copy(step = RestoreStep.FAILED)
                        null -> it.copy(step = RestoreStep.STOPPED)
                    }
                }
            }
    }

    /** What was written is taken back; when everything already was, it is restored (R15). */
    fun stop() {
        if (state.value.step == RestoreStep.RESTORING) work?.cancel()
    }

    /** Back to where a backup is chosen. */
    fun leave() {
        if (state.value.step == RestoreStep.RESTORING) return
        work?.cancel()
        files = emptyMap()
        savedAccount = null
        mutableState.value = RestoreState()
    }

    /** True when the whole page is left with it: the records are in the app now. */
    fun back(): Boolean {
        when (state.value.step) {
            RestoreStep.RESTORED -> return true
            RestoreStep.RESTORING -> Unit
            RestoreStep.FAILED, RestoreStep.STOPPED -> goTo(RestoreStep.REVIEW)
            else -> leave()
        }
        return false
    }
}

private val BackupComparison.isUsable: Boolean
    get() = new.entries > 0 || alreadyHere.entries > 0 || hasSettings
