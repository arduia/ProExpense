package com.arduia.expense.feature.importexport

import com.arduia.expense.data.ClearDataRepository
import com.arduia.expense.data.CloudBackup
import com.arduia.expense.data.CloudBackupFiles
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.CloudPlace
import com.arduia.expense.data.CloudSave
import com.arduia.expense.data.NewCloudBackup
import com.arduia.expense.data.Result
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** A finished backup on its way to the place the user chooses. The password itself is never kept. */
data class BackupFile(
    val path: String,
    val name: String,
    val checksum: String,
    val hasPassword: Boolean,
    /** What the data was when it was written ([ClearDataRepository.observeVersion]). */
    val version: String,
)

/** Writes the backup and proves that what was saved is the same, file by file and byte by byte (REQ-MORE-5 R6). */
interface BackupFiles {
    /** Null when it could not be written or read back completely. [isLocked] keeps other apps from opening it. */
    suspend fun make(
        files: Map<String, String>,
        password: String,
        version: String,
        isLocked: Boolean = false,
    ): BackupFile?

    /** True when [place] holds exactly [file] afterwards. */
    suspend fun save(
        file: BackupFile,
        place: String,
    ): Boolean

    /** Null when it is no longer there. */
    suspend fun read(file: BackupFile): ByteArray?

    fun discard(file: BackupFile)
}

enum class BackupPlace { CLOUD, FILE }

data class BackupState(
    val cloud: CloudPlace = CloudPlace.Loading,
    val version: String? = null,
    /** The version of the data that is saved in the cloud. */
    val cloudVersion: String? = null,
    /** The last backup file that was saved and checked. */
    val file: BackupFile? = null,
    val saving: BackupPlace? = null,
    /** Why the last try in the cloud did not count, until the next one. */
    val cloudProblem: CloudSave? = null,
    val hasFileFailed: Boolean = false,
    val isAskingPassword: Boolean = false,
    /** Where the backup goes once it has its password. */
    val askingFor: BackupPlace = BackupPlace.FILE,
    /** Written, and waiting for the user to choose where it goes. */
    val toPlace: BackupFile? = null,
    /** The synced copy will be cleared as well, so in the cloud only a file of its own counts (R25). */
    val isClearingCloud: Boolean = false,
    /** The last backup file that was saved in the cloud and read back. */
    val cloudFile: BackupFile? = null,
    /** Written already, for the second place; the password is asked once. */
    val made: BackupFile? = null,
) {
    private val versionInCloud: String? get() = if (isClearingCloud) cloudFile?.version else cloudVersion
    val isInCloud: Boolean get() = versionInCloud != null && versionInCloud == version
    val isInFile: Boolean get() = file != null && file.version == version
    val isSaved: Boolean get() = isInCloud || isInFile

    /** Something was saved, but what is here is no longer the same (R7). */
    val isChanged: Boolean get() = !isSaved && (versionInCloud != null || file != null)

    val email: String? get() = (cloud as? CloudPlace.SignedIn)?.email

    /** What stands in the way in the cloud, also when only the last try found out. */
    val need: CloudNeed?
        get() =
            when (cloud) {
                is CloudPlace.SignedIn ->
                    cloud.need?.takeUnless { isClearingCloud && it in OF_THE_COPY }
                        ?: (cloudProblem as? CloudSave.NotPossible)?.need
                is CloudPlace.SignedOut -> cloud.need
                else -> null
            }

    private companion object {
        /** These stop a sync, not a file. */
        val OF_THE_COPY = setOf(CloudNeed.RECORDS, CloudNeed.COPY_PIN, CloudNeed.APP_UPDATE)
    }
}

/**
 * Knows whether everything on this phone is also somewhere else, in the cloud or in a file. Only then may something
 * be removed (REQ-MORE-5 R4 to R7). It outlives the screens and the PIN lock: Android's and Google's own windows
 * lie over the app and lock it.
 */
class BackupCheck(
    private val scope: CoroutineScope,
    private val data: ClearDataRepository,
    private val export: ExportGroupedDataUseCase,
    private val cloud: CloudBackup,
    private val files: BackupFiles,
    private val cloudFiles: CloudBackupFiles,
) {
    private val mutableState = MutableStateFlow(BackupState())
    val state: StateFlow<BackupState> = mutableState.asStateFlow()

    private var watching: Job? = null
    private var work: Job? = null

    /** Follows the data and the account while a screen needs it. */
    fun open() {
        if (watching?.isActive == true) return
        watching =
            scope.launch {
                launch {
                    data.observeVersion().collect { version -> mutableState.update { it.copy(version = version) } }
                }
                launch { cloud.place.collect { place -> mutableState.update { it.withCloud(place) } } }
            }
    }

    /** What is known stays as it is while something is removed; signing out for it is not a lost save. */
    fun stopFollowing() {
        watching?.cancel()
        discardMade()
    }

    /** What was proven is forgotten: the next time starts with a new backup. */
    fun close() {
        watching?.cancel()
        work?.cancel()
        with(state.value) { setOfNotNull(toPlace, made) }.forEach(files::discard)
        mutableState.value = BackupState()
    }

    /** What was saved for the one way of clearing says nothing for the other (R25, C26). */
    fun setClearingCloud(isClearing: Boolean) {
        if (!isClearing) discardMade()
        mutableState.update { it.copy(isClearingCloud = isClearing, cloudProblem = null) }
    }

    private fun discardMade() {
        state.value.made?.let(files::discard)
        mutableState.update { it.copy(made = null) }
    }

    /** With the cloud cleared too, the file waits for the second place. */
    private fun discardUnlessMade(file: BackupFile) {
        if (file != state.value.made) files.discard(file)
    }

    /** Leaving the screen stops the waiting; a sync that began goes on (state table, Saving). */
    fun stopWaiting() {
        val shown = state.value
        if (shown.saving == null) return
        work?.cancel()
        shown.toPlace?.let(::discardUnlessMade)
        mutableState.update { it.copy(saving = null, toPlace = null) }
    }

    /** Read again and not taken from what is shown, because it decides about removing (R7). */
    suspend fun isStillSaved(): Boolean {
        val now = data.observeVersion().first()
        mutableState.update { it.copy(version = now) }
        return state.value.isSaved
    }

    fun signIn() {
        scope.launch { cloud.signIn() }
    }

    fun saveInCloud() {
        if (state.value.saving != null) return
        mutableState.update { it.copy(saving = BackupPlace.CLOUD, cloudProblem = null) }
        work =
            scope.launch {
                val (answer, version) = saveUntilStill()
                mutableState.update {
                    if (answer == CloudSave.Saved) {
                        it.copy(saving = null, cloudVersion = version)
                    } else {
                        it.copy(saving = null, cloudProblem = answer)
                    }
                }
            }
    }

    /** Saving can bring entries of another phone here, and the user can add one: then it is done once more. */
    private suspend fun saveUntilStill(): Pair<CloudSave, String> {
        var answer: CloudSave = CloudSave.Failed
        var before = data.observeVersion().first()
        repeat(MAX_ROUNDS) {
            answer = cloud.saveNow()
            val after = data.observeVersion().first()
            if (answer != CloudSave.Saved || after == before) return answer to after
            before = after
        }
        return CloudSave.Failed to before
    }

    fun askPassword(isAsking: Boolean) {
        if (isAsking && state.value.saving != null) return
        mutableState.update { it.copy(isAskingPassword = isAsking, askingFor = BackupPlace.FILE) }
    }

    /** The same file for both places while nothing changes; otherwise a new one, which needs its password first. */
    fun saveFile(place: BackupPlace) {
        val shown = state.value
        if (shown.saving != null) return
        val made = shown.made?.takeIf { it.version == shown.version }
        if (made == null) {
            mutableState.update { it.copy(isAskingPassword = true, askingFor = place) }
        } else {
            start(place)
            work = scope.launch { bring(made, place) }
        }
    }

    /** Writes the file; [BackupState.toPlace] then waits for the place, or it goes to the cloud. */
    fun makeFile(password: String) {
        val shown = state.value
        if (shown.saving != null) return
        val place = shown.askingFor
        start(place)
        work =
            scope.launch {
                val version = data.observeVersion().first()
                val entries = (export(password) as? Result.Success)?.data
                val made = entries?.let { files.make(it, password, version) }
                if (shown.isClearingCloud) mutableState.update { it.copy(made = made) }
                bring(made, place)
            }
    }

    private fun start(place: BackupPlace) =
        mutableState.update {
            it.copy(
                saving = place,
                isAskingPassword = false,
                hasFileFailed = it.hasFileFailed && place != BackupPlace.FILE,
                cloudProblem = it.cloudProblem.takeIf { place != BackupPlace.CLOUD },
            )
        }

    private suspend fun bring(
        file: BackupFile?,
        place: BackupPlace,
    ) {
        if (place == BackupPlace.CLOUD) {
            val answer = file?.let { sendToCloud(it) } ?: CloudSave.Failed
            mutableState.update {
                if (answer == CloudSave.Saved) {
                    it.copy(saving = null, cloudFile = file)
                } else {
                    it.copy(saving = null, cloudProblem = answer)
                }
            }
        } else {
            mutableState.update {
                if (file == null) it.copy(saving = null, hasFileFailed = true) else it.copy(toPlace = file)
            }
        }
    }

    private suspend fun sendToCloud(file: BackupFile): CloudSave? =
        files.read(file)?.let { content ->
            val amounts = data.observeAmounts().first()
            cloudFiles.save(NewCloudBackup(file.name, amounts.entries, file.hasPassword, content))
        }

    /** Null when Android's window was closed without a place: nothing was saved, and nothing is wrong. */
    fun placeChosen(place: String?) {
        val file = state.value.toPlace ?: return
        if (place == null) {
            discardUnlessMade(file)
            mutableState.update { it.copy(saving = null, toPlace = null) }
            return
        }
        mutableState.update { it.copy(saving = BackupPlace.FILE) }
        work =
            scope.launch {
                val isSaved = files.save(file, place)
                discardUnlessMade(file)
                mutableState.update {
                    it.copy(
                        saving = null,
                        toPlace = null,
                        file = if (isSaved) file else it.file,
                        hasFileFailed = !isSaved,
                    )
                }
            }
    }

    /** No app on this phone can offer a place. */
    fun placeNotOffered() {
        state.value.toPlace?.let(::discardUnlessMade)
        mutableState.update { it.copy(saving = null, toPlace = null, hasFileFailed = true) }
    }

    /** For a process that ended behind Android's save window; there is no password in it. */
    internal fun snapshot(): List<String> {
        val shown = state.value
        val own = listOf(shown.cloudVersion.orEmpty(), shown.isClearingCloud.toString())
        return own + listOf(shown.file, shown.toPlace, shown.cloudFile).flatMap { it.toWords() }
    }

    internal fun restore(saved: List<String>) {
        val (file, toPlace, cloudFile) = saved.drop(OWN_WORDS).chunked(FILE_WORDS).map(::backupFileOf)
        val isClearing = saved[1].toBoolean()
        mutableState.update {
            it.copy(
                cloudVersion = saved.first().ifEmpty { null },
                file = file,
                toPlace = toPlace,
                isClearingCloud = isClearing,
                cloudFile = cloudFile,
                made = toPlace.takeIf { isClearing },
                saving = toPlace?.let { BackupPlace.FILE },
            )
        }
    }

    internal companion object {
        const val MAX_ROUNDS = 3
        const val FILE_WORDS = 5

        /** Cloud version, and whether the cloud is cleared too. */
        const val OWN_WORDS = 2

        /** Saved file, file on its way, file in the cloud. */
        const val WORDS = OWN_WORDS + 3 * FILE_WORDS
    }
}

/** A save ends with its copy: when the user deletes it, turns records off, signs out or takes another account. */
private fun BackupState.withCloud(place: CloudPlace): BackupState {
    val before = cloud.copyOwner
    val isSameCopy = before == null || place is CloudPlace.Loading || place.copyOwner == before
    val owner = email
    // A file of its own stays when records are turned off; it is out of reach only without its account.
    val isSameAccount = owner == null || place is CloudPlace.Loading || (place as? CloudPlace.SignedIn)?.email == owner
    return copy(
        cloud = place,
        cloudVersion = cloudVersion.takeIf { isSameCopy },
        cloudFile = cloudFile.takeIf { isSameAccount },
    )
}

private val CloudPlace.copyOwner: String?
    get() = (this as? CloudPlace.SignedIn)?.takeIf { it.need != CloudNeed.RECORDS }?.email

internal fun BackupFile?.toWords(): List<String> =
    if (this == null) {
        List(BackupCheck.FILE_WORDS) { "" }
    } else {
        listOf(path, name, checksum, hasPassword.toString(), version)
    }

internal fun backupFileOf(words: List<String>): BackupFile? {
    if (words.size < BackupCheck.FILE_WORDS || words.first().isEmpty()) return null
    val next = words.iterator()
    return BackupFile(
        path = next.next(),
        name = next.next(),
        checksum = next.next(),
        hasPassword = next.next().toBoolean(),
        version = next.next(),
    )
}
