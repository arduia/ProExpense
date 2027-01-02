package com.arduia.expense.feature.importexport

import com.arduia.expense.data.ClearDataRepository
import com.arduia.expense.data.CloudBackup
import com.arduia.expense.data.CloudBackupFile
import com.arduia.expense.data.CloudBackupFiles
import com.arduia.expense.data.CloudBackups
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.CloudPlace
import com.arduia.expense.data.CloudSave
import com.arduia.expense.data.DataAmounts
import com.arduia.expense.data.LastBackup
import com.arduia.expense.data.LastBackupPlace
import com.arduia.expense.data.LastBackupStore
import com.arduia.expense.data.NewCloudBackup
import com.arduia.expense.data.Result
import com.arduia.expense.shared.currentEpochMillis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class BackupTab { BACK_UP, RESTORE }

/** A backup that was read back from its place and is the same (REQ-IE-2 R9, R10). */
data class SavedBackup(
    val file: BackupFile,
    val place: BackupPlace,
    val records: Int,
    val email: String? = null,
)

data class BackupPageState(
    val isOpen: Boolean = false,
    /** Null until it is known whether anything is recorded, or the user chose one (R2). */
    val tab: BackupTab? = null,
    /** Null while counting. */
    val amounts: DataAmounts? = null,
    val version: String? = null,
    val last: LastBackup? = null,
    val cloud: CloudPlace = CloudPlace.Loading,
    /** What stands in the way in the cloud, also when only the last try found out. */
    val need: CloudNeed? = null,
    val chosen: BackupPlace? = null,
    val isAskingPassword: Boolean = false,
    val saving: BackupPlace? = null,
    /** Where the last try did not count, until the next one. */
    val failed: BackupPlace? = null,
    /** Written, and waiting for the user to choose where it goes. */
    val toPlace: BackupFile? = null,
    val saved: SavedBackup? = null,
) {
    /** The one used last, otherwise a file, which always works (R5). */
    val place: BackupPlace
        get() =
            when {
                cloud == CloudPlace.Unavailable -> BackupPlace.FILE
                chosen != null -> chosen
                last?.place == LastBackupPlace.DRIVE -> BackupPlace.CLOUD
                else -> BackupPlace.FILE
            }
    val isEmpty: Boolean get() = amounts?.isNothingRecorded == true
    val hasFailed: Boolean get() = failed == place
    val isChanged: Boolean get() = last != null && last.version != version
    private val isPlaceUsable: Boolean
        get() = place == BackupPlace.FILE || (cloud is CloudPlace.SignedIn && need == null)
    val canBackUp: Boolean get() = amounts != null && !isEmpty && saving == null && isPlaceUsable
}

/**
 * More → Backup (REQ-IE-2). It outlives the screen and the PIN lock: Android's and Google's own windows lie over the
 * app and lock it. Clear data has a check of its own, [BackupCheck], because that one decides about removing data.
 */
class BackupSession(
    private val scope: CoroutineScope,
    private val data: ClearDataRepository,
    private val export: ExportGroupedDataUseCase,
    private val files: BackupFiles,
    private val cloud: CloudBackup,
    private val cloudFiles: CloudBackupFiles,
    private val last: LastBackupStore,
    val restore: RestoreSession,
    private val now: () -> Long = ::currentEpochMillis,
) {
    private class Made(
        val file: BackupFile,
        val records: Int,
    )

    private val mutableState = MutableStateFlow(BackupPageState())
    val state: StateFlow<BackupPageState> = mutableState.asStateFlow()

    private var watching: Job? = null
    private var work: Job? = null
    private var asking: Job? = null
    private var made: Made? = null

    /** What went on while the page was closed, a save or its result, is found again. */
    fun open() {
        if (state.value.isOpen) return
        val shown = state.value
        val isWaiting = shown.saving != null || shown.saved != null || shown.failed != null
        mutableState.value =
            if (isWaiting) shown.copy(isOpen = true, tab = BackupTab.BACK_UP) else BackupPageState(isOpen = true)
        follow()
    }

    private fun follow() {
        watching?.cancel()
        watching =
            scope.launch {
                launch {
                    combine(data.observeAmounts(), data.observeVersion(), last.observe(), ::Triple)
                        .collect { (amounts, version, last) -> known(amounts, version, last) }
                }
                launch { cloud.place.collect { place -> mutableState.update { it.copy(cloud = place) } } }
                cloud.place
                    .map { (it as? CloudPlace.SignedIn)?.let { account -> account.email to account.accountNeed } }
                    .distinctUntilChanged()
                    .collect { account -> mutableState.update { it.copy(need = account?.second) } }
            }
    }

    private fun known(
        amounts: DataAmounts,
        version: String,
        last: LastBackup?,
    ) {
        mutableState.update {
            val first = if (amounts.isNothingRecorded) BackupTab.RESTORE else BackupTab.BACK_UP
            it.copy(amounts = amounts, version = version, last = last, tab = it.tab ?: first)
        }
        if (state.value.tab == BackupTab.RESTORE) restore.follow()
    }

    fun show(tab: BackupTab) {
        mutableState.update { it.copy(tab = tab) }
        if (tab == BackupTab.RESTORE) restore.follow()
    }

    /** Leaving stops nothing that already went to its place; the result waits here. */
    fun close() {
        if (!state.value.isOpen || restore.state.value.step == RestoreStep.RESTORING) return
        watching?.cancel()
        asking?.cancel()
        restore.close()
        val shown = state.value
        // Android's window would open over another page.
        val isOnlyWritten = shown.saving == BackupPlace.FILE && shown.toPlace == null
        if (isOnlyWritten) work?.cancel()
        if (shown.saving == null || isOnlyWritten) {
            discard()
            mutableState.value = BackupPageState()
        } else {
            mutableState.update { it.copy(isOpen = false, isAskingPassword = false) }
        }
    }

    /** False when there is nothing to go back to on the page itself. */
    fun back() {
        when {
            restore.state.value.step != RestoreStep.LIST -> if (restore.back()) close()
            state.value.saved != null -> closeResult()
            else -> close()
        }
    }

    /** Only the choice changes: nothing is sent by it. */
    fun choose(place: BackupPlace) {
        if (state.value.saving != null) return
        mutableState.update { it.copy(chosen = place) }
    }

    fun signIn() {
        scope.launch { cloud.signIn(keepRecords = false) }
    }

    /** "Try again" and "Allow access": the cloud says what still stands in the way. */
    fun askCloud() {
        if (asking?.isActive == true) return
        asking =
            scope.launch {
                when (val answer = cloudFiles.list(mayAsk = true)) {
                    is CloudBackups.Found -> mutableState.update { it.copy(need = null) }
                    is CloudBackups.NotPossible -> mutableState.update { it.copy(need = answer.need) }
                    CloudBackups.Failed -> Unit
                }
            }
    }

    /** The main button: the password first, except for the same backup once more. */
    fun backUp() {
        val shown = state.value
        if (!shown.canBackUp) return
        val same = made?.takeIf { shown.hasFailed && it.file.version == shown.version }
        if (same == null) {
            mutableState.update { it.copy(isAskingPassword = true) }
        } else {
            start(shown.place)
            work = scope.launch { bring(same, shown.place) }
        }
    }

    fun closePassword() = mutableState.update { it.copy(isAskingPassword = false) }

    fun save(password: String) {
        val shown = state.value
        if (!shown.canBackUp) return
        discard()
        start(shown.place)
        work =
            scope.launch {
                val version = data.observeVersion().first()
                val records = data.observeAmounts().first().entries
                val entries = (export(password) as? Result.Success)?.data
                val file = entries?.let { files.make(it, password, version, isLocked = true) }
                made = file?.let { Made(it, records) }
                bring(made, shown.place)
            }
    }

    private fun start(place: BackupPlace) {
        mutableState.update { it.copy(saving = place, isAskingPassword = false, failed = null) }
    }

    private suspend fun bring(
        backup: Made?,
        place: BackupPlace,
    ) {
        when {
            backup == null -> failed(place)
            place == BackupPlace.CLOUD -> sendToCloud(backup)
            else -> mutableState.update { it.copy(toPlace = backup.file) }
        }
    }

    private fun failed(place: BackupPlace) {
        mutableState.update { it.copy(saving = null, toPlace = null, failed = place) }
    }

    private suspend fun sendToCloud(backup: Made) {
        val file = backup.file
        val content = files.read(file)
        val answer =
            content?.let { cloudFiles.save(NewCloudBackup(file.name, backup.records, file.hasPassword, it)) }
        when (answer) {
            CloudSave.Saved -> saved(backup, BackupPlace.CLOUD, savedAt = newestInCloud(file.name) ?: now())
            is CloudSave.NotPossible -> mutableState.update { it.copy(saving = null, need = answer.need) }
            else -> failed(BackupPlace.CLOUD)
        }
    }

    /** The cloud's own time, by which the backup is known again when it is deleted there. */
    private suspend fun newestInCloud(name: String): Long? =
        (cloudFiles.list() as? CloudBackups.Found)
            ?.files
            ?.firstOrNull { it.name == name }
            ?.savedAtEpochMillis
            ?.takeIf { it > 0 }

    private suspend fun saved(
        backup: Made,
        place: BackupPlace,
        savedAt: Long,
    ) {
        val lastPlace = if (place == BackupPlace.CLOUD) LastBackupPlace.DRIVE else LastBackupPlace.FILE
        last.save(LastBackup(savedAt, backup.records, lastPlace, backup.file.version))
        if (place == BackupPlace.CLOUD) restore.backups.forgetList()
        val email = (state.value.cloud as? CloudPlace.SignedIn)?.email?.takeIf { place == BackupPlace.CLOUD }
        mutableState.update {
            it.copy(saving = null, toPlace = null, saved = SavedBackup(backup.file, place, backup.records, email))
        }
    }

    /** Null when Android's window was closed without a place: nothing was saved, and nothing is wrong. */
    fun placeChosen(place: String?) {
        val file = state.value.toPlace ?: return
        if (place == null) {
            discard()
            mutableState.update { it.copy(saving = null, toPlace = null) }
            return
        }
        work =
            scope.launch {
                val backup = made
                if (backup != null && files.save(file, place)) {
                    saved(backup, BackupPlace.FILE, savedAt = now())
                } else {
                    failed(BackupPlace.FILE)
                }
            }
    }

    /** No app on this phone can offer a place. */
    fun placeNotOffered() = failed(BackupPlace.FILE)

    fun closeResult() {
        discard()
        mutableState.update { it.copy(saved = null, tab = BackupTab.BACK_UP) }
    }

    /** The file waits in the app only until its result is left. */
    private fun discard() {
        made?.file?.let(files::discard)
        made = null
    }

    /** For a process that ended behind Android's save window; there is no password in it. */
    fun snapshot(): List<String> {
        val shown = state.value
        if (!shown.isOpen) return emptyList()
        val own = listOf(shown.tab?.name.orEmpty(), shown.chosen?.name.orEmpty(), made?.records?.toString().orEmpty())
        return own + shown.toPlace.toWords()
    }

    fun restore(words: List<String>) {
        if (state.value.isOpen || words.size != OWN_WORDS + BackupCheck.FILE_WORDS) return
        val file = backupFileOf(words.drop(OWN_WORDS))
        made = file?.let { Made(it, words[2].toIntOrNull() ?: 0) }
        mutableState.value =
            BackupPageState(
                isOpen = true,
                tab = BackupTab.entries.firstOrNull { it.name == words[0] },
                chosen = BackupPlace.entries.firstOrNull { it.name == words[1] },
                toPlace = file,
                saving = file?.let { BackupPlace.FILE },
            )
        follow()
    }

    private companion object {
        /** Tab, place and amount of records. */
        const val OWN_WORDS = 3
    }
}

/** The cloud's clock and the phone's may differ when the cloud could not be asked for its time. */
private const val CLOCKS_APART = 2 * 60 * 1000L

/** That what "Last backup" names is this one. */
internal fun LastBackup.isThe(file: CloudBackupFile): Boolean {
    val isNear = abs(file.savedAtEpochMillis - savedAtEpochMillis) < CLOCKS_APART
    return place == LastBackupPlace.DRIVE && isNear && file.records == records
}
