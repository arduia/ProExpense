package com.arduia.expense.feature.importexport

import com.arduia.expense.data.CloudBackup
import com.arduia.expense.data.CloudDeletion
import com.arduia.expense.data.CloudNeed
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class DriveCopyStep { READY, PIN, CONFIRM, WORKING, DONE, NOT_FINISHED }

data class DriveCopyState(
    val isOpen: Boolean = false,
    val step: DriveCopyStep = DriveCopyStep.READY,
    /** Names of the other phones that used the copy. */
    val otherPhones: List<String> = emptyList(),
    /** The last try ended before anything was deleted. */
    val wasOffline: Boolean = false,
    val wasRefused: Boolean = false,
)

/** "Cloud sync → Delete the Drive copy" (REQ-MORE-5 R15): a saved file, the PIN and a question come first. */
class DriveCopySession(
    private val scope: CoroutineScope,
    private val cloud: CloudBackup,
    val backup: BackupCheck,
) {
    private val mutableState = MutableStateFlow(DriveCopyState())
    val state: StateFlow<DriveCopyState> = mutableState.asStateFlow()

    private var naming: Job? = null

    /** [isUnfinished] when an earlier deletion left a part behind; it goes on from there. */
    fun open(isUnfinished: Boolean = false) {
        if (state.value.isOpen) return
        val step = if (isUnfinished) DriveCopyStep.NOT_FINISHED else DriveCopyStep.READY
        mutableState.value = DriveCopyState(isOpen = true, step = step)
        follow()
    }

    private fun follow() {
        backup.open()
        naming =
            scope.launch {
                val names = cloud.otherPhones()
                mutableState.update { it.copy(otherPhones = names) }
            }
    }

    fun close() {
        if (state.value.step == DriveCopyStep.WORKING) return
        naming?.cancel()
        backup.close()
        mutableState.value = DriveCopyState()
    }

    fun back() {
        when (state.value.step) {
            DriveCopyStep.PIN, DriveCopyStep.CONFIRM -> goTo(DriveCopyStep.READY)
            DriveCopyStep.WORKING -> Unit
            else -> close()
        }
    }

    private fun goTo(step: DriveCopyStep) = mutableState.update { it.copy(step = step) }

    fun ask(hasPin: Boolean) {
        val isReady = state.value.step == DriveCopyStep.READY && backup.state.value.isInFile
        if (isReady) goTo(if (hasPin) DriveCopyStep.PIN else DriveCopyStep.CONFIRM)
    }

    fun pinVerified() {
        if (state.value.step == DriveCopyStep.PIN) goTo(DriveCopyStep.CONFIRM)
    }

    /** After the question, and "Try again" when a part was left. */
    fun delete() {
        val step = state.value.step
        if (step != DriveCopyStep.CONFIRM && step != DriveCopyStep.NOT_FINISHED) return
        mutableState.update { it.copy(step = DriveCopyStep.WORKING, wasOffline = false, wasRefused = false) }
        scope.launch {
            // What is left of a copy is no backup of anything, so only a whole one asks for the file again.
            if (step == DriveCopyStep.CONFIRM && !hasFile()) {
                goTo(DriveCopyStep.READY)
                return@launch
            }
            val answer = cloud.deleteCopy()
            mutableState.update {
                when (answer) {
                    CloudDeletion.DONE -> it.copy(step = DriveCopyStep.DONE)
                    CloudDeletion.NOT_FINISHED -> it.copy(step = DriveCopyStep.NOT_FINISHED)
                    CloudDeletion.OFFLINE -> it.copy(step = DriveCopyStep.READY, wasOffline = true)
                    CloudDeletion.REFUSED -> it.copy(step = DriveCopyStep.READY, wasRefused = true)
                }
            }
        }
    }

    private suspend fun hasFile(): Boolean {
        backup.isStillSaved()
        return backup.state.value.isInFile
    }

    /** "Try again" without a connection: [BackupState.need] shows at once whether it is back. */
    fun checkAgain() = mutableState.update { it.copy(wasOffline = false, wasRefused = false) }

    fun snapshot(): List<String> {
        val shown = state.value
        if (!shown.isOpen || shown.step == DriveCopyStep.WORKING) return emptyList()
        return listOf(shown.step.name) + backup.snapshot()
    }

    fun restore(saved: List<String>) {
        if (state.value.isOpen || saved.size != 1 + BackupCheck.WORDS) return
        val step = DriveCopyStep.entries.firstOrNull { it.name == saved[0] } ?: return
        mutableState.value = DriveCopyState(isOpen = true, step = step)
        backup.restore(saved.drop(1))
        follow()
    }
}

/** Nothing can be deleted now, and why it cannot be is known. */
fun BackupState.isDriveOutOfReach(): Boolean = need == CloudNeed.CONNECTION || need == CloudNeed.ONLINE_MODE
