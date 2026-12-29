package com.arduia.expense.feature.importexport

import com.arduia.expense.data.CloudBackup
import com.arduia.expense.data.CloudBackupFile
import com.arduia.expense.data.CloudBackupFiles
import com.arduia.expense.data.CloudBackups
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.CloudPlace
import com.arduia.expense.data.Result
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CloudImportState(
    val place: CloudPlace = CloudPlace.Loading,
    /** Null until the cloud answered; an empty list is an answer. */
    val files: List<CloudBackupFile>? = null,
    /** Why there is no list. */
    val need: CloudNeed? = null,
    val hasFailed: Boolean = false,
    /** Being brought here or deleted; the others wait. */
    val busy: CloudBackupFile? = null,
    val asked: CloudBackupFile? = null,
    val notOpened: CloudBackupFile? = null,
    val notDeleted: CloudBackupFile? = null,
)

/** The backups in the cloud, to import one or to delete it (REQ-MORE-5 R29, R30). */
class CloudImportController(
    private val scope: CoroutineScope,
    private val cloud: CloudBackup,
    private val files: CloudBackupFiles,
    private val onOpened: (name: String, content: ByteArray) -> Unit,
) {
    private val mutableState = MutableStateFlow(CloudImportState())
    val state: StateFlow<CloudImportState> = mutableState.asStateFlow()

    private var listing: Job? = null
    private var opening: Job? = null

    init {
        scope.launch { cloud.place.collect { place -> mutableState.update { it.copy(place = place) } } }
        scope.launch {
            cloud.place
                .filter { it != CloudPlace.Loading }
                .map { place ->
                    (place as? CloudPlace.SignedIn)?.let { it.email to it.need?.takeIf(ofTheAccount::contains) }
                }.distinctUntilChanged()
                .collect { account -> accountChanged(account != null, account?.second) }
        }
    }

    private fun accountChanged(
        isSignedIn: Boolean,
        need: CloudNeed?,
    ) {
        listing?.cancel()
        // Of the account before, or of a time before the connection was lost.
        mutableState.update { it.copy(files = null, need = need, hasFailed = false, asked = null) }
        if (isSignedIn && need == null) load(mayAsk = false)
    }

    fun signIn() {
        scope.launch { cloud.signIn() }
    }

    fun tryAgain() = load(mayAsk = true)

    private fun load(mayAsk: Boolean) {
        listing?.cancel()
        mutableState.update {
            it.copy(files = null, need = null, hasFailed = false, notOpened = null, notDeleted = null)
        }
        listing =
            scope.launch {
                val answer = files.list(mayAsk)
                mutableState.update {
                    when (answer) {
                        is CloudBackups.Found -> it.copy(files = answer.files)
                        is CloudBackups.NotPossible -> it.copy(need = answer.need)
                        CloudBackups.Failed -> it.copy(hasFailed = true)
                    }
                }
            }
    }

    fun open(file: CloudBackupFile) {
        if (state.value.busy != null) return
        mutableState.update { it.copy(busy = file, notOpened = null, notDeleted = null) }
        opening =
            scope.launch {
                val answer = files.open(file.id)
                mutableState.update { it.copy(busy = null, notOpened = file.takeIf { answer is Result.Error }) }
                if (answer is Result.Success) onOpened(file.name, answer.data)
            }
    }

    /** A file was chosen instead. */
    fun stopOpening() {
        if (opening?.isActive != true) return
        opening?.cancel()
        mutableState.update { it.copy(busy = null) }
    }

    /** Null closes the question. */
    fun askToDelete(file: CloudBackupFile?) {
        if (file != null && state.value.busy != null) return
        mutableState.update { it.copy(asked = file) }
    }

    fun delete() {
        val file = state.value.asked ?: return
        mutableState.update { it.copy(asked = null, busy = file, notOpened = null, notDeleted = null) }
        scope.launch {
            val isDeleted = files.delete(file.id)
            mutableState.update {
                if (isDeleted) {
                    it.copy(busy = null, files = it.files?.minus(file))
                } else {
                    it.copy(busy = null, notDeleted = file)
                }
            }
        }
    }

    private companion object {
        /** What concerns only the synced copy does not keep a file from being read. */
        val ofTheAccount = setOf(CloudNeed.ONLINE_MODE, CloudNeed.CONNECTION, CloudNeed.ACCESS)
    }
}
