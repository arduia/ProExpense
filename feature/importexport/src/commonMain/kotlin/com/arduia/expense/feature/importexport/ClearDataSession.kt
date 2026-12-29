package com.arduia.expense.feature.importexport

import com.arduia.expense.data.ClearDataRepository
import com.arduia.expense.data.CloudPlace
import com.arduia.expense.data.CloudRecords
import com.arduia.expense.data.DataAmounts
import com.arduia.expense.data.DataKind
import com.arduia.expense.data.Result
import com.arduia.expense.data.StartOver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ClearStep { CHOOSE, REVIEW, SAVE, PIN, CONFIRM, WORKING, DONE, FAILED }

/** Where the backup is, frozen before clearing: afterwards the account and the check are gone (REQ-MORE-5 R13). */
data class SavedPlaces(
    val email: String? = null,
    val fileName: String? = null,
    val hasFilePassword: Boolean = false,
    val hasCopyPin: Boolean = false,
    val isProfileKept: Boolean = false,
)

data class ClearDataState(
    val isOpen: Boolean = false,
    val step: ClearStep = ClearStep.CHOOSE,
    /** Null until they are counted. */
    val amounts: DataAmounts? = null,
    val chosen: Set<DataKind> = emptySet(),
    val isStartOver: Boolean = false,
    /** What was removed and where the backup is. */
    val removed: DataAmounts = DataAmounts(),
    val places: SavedPlaces = SavedPlaces(),
    /** Ends what an earlier start of the app left half done (R11). */
    val isFinishing: Boolean = false,
) {
    /** Only what is there can be chosen, also when a sync took the last one away meanwhile. */
    val kinds: Set<DataKind> get() = chosen.filterTo(mutableSetOf()) { (amounts?.get(it) ?: 0) > 0 }
    val isNothingRecorded: Boolean get() = amounts?.isNothingRecorded == true

    /** Everything is gone, or going: this lies over the whole app, the PIN lock included. It names no entries. */
    val isStartingOver: Boolean get() = isOpen && isStartOver && !step.isCounting
}

/** "More → Clear data" from the choice to the result; above the PIN lock like [BackupCheck] (REQ-MORE-5 R1 to R14). */
class ClearDataSession(
    private val scope: CoroutineScope,
    private val data: ClearDataRepository,
    private val cloud: CloudRecords,
    private val startOver: StartOver,
    val backup: BackupCheck,
) {
    private val mutableState = MutableStateFlow(ClearDataState())
    val state: StateFlow<ClearDataState> = mutableState.asStateFlow()

    private var counting: Job? = null

    /** An earlier start of the app was closed in the middle of Start over (R11). */
    val isUnfinished: Boolean get() = startOver.isUnfinished

    fun open() {
        if (state.value.isOpen) return
        mutableState.value = ClearDataState(isOpen = true)
        follow()
    }

    private fun follow() {
        backup.open()
        counting?.cancel()
        counting =
            scope.launch {
                data.observeAmounts().collect { amounts ->
                    // What is shown while and after clearing is what was removed.
                    mutableState.update { if (it.step.isCounting) it.copy(amounts = amounts) else it }
                }
            }
    }

    /** "Keep my data", and leaving after the result. Never in the middle of clearing. */
    fun close() {
        if (state.value.step == ClearStep.WORKING) return
        counting?.cancel()
        backup.close()
        mutableState.value = ClearDataState()
    }

    fun toggle(kind: DataKind) =
        mutableState.update {
            it.copy(chosen = if (kind in it.chosen) it.chosen - kind else it.chosen + kind)
        }

    fun review(isStartOver: Boolean) =
        mutableState.update {
            val isReady = it.amounts != null && (isStartOver || it.kinds.isNotEmpty())
            if (it.step != ClearStep.CHOOSE || !isReady) return@update it
            it.copy(step = ClearStep.REVIEW, isStartOver = isStartOver)
        }

    /** Forward from the review and from the save step; [hasPin] is the app's own (R9, R10). */
    fun next(hasPin: Boolean) =
        mutableState.update {
            val last = if (hasPin) ClearStep.PIN else ClearStep.CONFIRM
            when (it.step) {
                ClearStep.REVIEW -> it.copy(step = if (it.isNothingRecorded) last else ClearStep.SAVE)
                ClearStep.SAVE -> if (backup.state.value.isSaved) it.copy(step = last) else it
                else -> it
            }
        }

    fun pinVerified() = mutableState.update { if (it.step == ClearStep.PIN) it.copy(step = ClearStep.CONFIRM) else it }

    fun back() {
        val shown = state.value
        when (shown.step) {
            ClearStep.CHOOSE, ClearStep.DONE, ClearStep.FAILED -> close()
            ClearStep.REVIEW -> goTo(ClearStep.CHOOSE)
            ClearStep.SAVE -> {
                backup.stopWaiting()
                goTo(ClearStep.REVIEW)
            }
            ClearStep.PIN, ClearStep.CONFIRM -> goTo(shown.beforeLastStep)
            ClearStep.WORKING -> Unit
        }
    }

    private fun goTo(step: ClearStep) = mutableState.update { it.copy(step = step) }

    /** From the last step, and "Try again" after nothing was removed. */
    fun clear() {
        val shown = state.value
        if (shown.step != ClearStep.CONFIRM && shown.step != ClearStep.FAILED) return
        mutableState.update { it.copy(step = ClearStep.WORKING) }
        scope.launch {
            val amounts = data.observeAmounts().first()
            // Nothing recorded is nothing to lose; otherwise the save has to be good at this very moment (R7).
            if (!amounts.isNothingRecorded && !backup.isStillSaved()) {
                mutableState.update { it.copy(step = ClearStep.SAVE, amounts = amounts) }
                backup.open()
                return@launch
            }
            backup.stopFollowing()
            // A failed Start over has signed out already; where the backup is, is still true.
            val places = if (shown.step == ClearStep.FAILED) shown.places else backup.state.value.places()
            mutableState.update { it.copy(amounts = amounts, removed = amounts, places = places) }
            val result = if (shown.isStartOver) startOver() else clear(state.value.kinds)
            goTo(if (result is Result.Success) ClearStep.DONE else ClearStep.FAILED)
        }
    }

    /** Off first, or the next sync would clear the copy too or bring everything back (R14). */
    private suspend fun clear(kinds: Set<DataKind>): Result<Unit> {
        if (cloud.isOn()) cloud.turnOff()
        return data.clear(kinds)
    }

    /** Ends what was interrupted and shows the result; where the backup is, is no longer known. */
    fun finishInterrupted() {
        if (state.value.isStartingOver) return
        mutableState.value =
            ClearDataState(isOpen = true, isStartOver = true, isFinishing = true, step = ClearStep.WORKING)
        scope.launch {
            startOver.finish()
            val isGone = data.observeAmounts().first().isNothingRecorded
            goTo(if (isGone) ClearStep.DONE else ClearStep.FAILED)
        }
    }

    /** Text only, for a process that ended in the background. */
    fun snapshot(): List<String> {
        val shown = state.value
        if (!shown.isOpen || (shown.step == ClearStep.WORKING && !shown.isStartOver)) return emptyList()
        val own =
            listOf(
                shown.step.name,
                shown.isStartOver.toString(),
                shown.chosen.joinToString(",") { it.name },
                shown.places.email.orEmpty(),
                shown.places.fileName.orEmpty(),
            )
        return own + backup.snapshot()
    }

    fun restore(saved: List<String>) {
        if (state.value.isOpen || saved.size != OWN_WORDS + BackupCheck.WORDS) return
        val isStartOver = saved[1].toBoolean()
        when (val step = ClearStep.entries.firstOrNull { it.name == saved[0] }) {
            null, ClearStep.FAILED -> Unit
            ClearStep.WORKING -> finishInterrupted()
            // What was removed is not kept, so only the result of Start over can be shown again; it names no amounts.
            ClearStep.DONE -> if (isStartOver) show(step, isStartOver = true, saved = saved)
            else -> {
                show(step, isStartOver, saved)
                follow()
            }
        }
    }

    private fun show(
        step: ClearStep,
        isStartOver: Boolean,
        saved: List<String>,
    ) {
        mutableState.value =
            ClearDataState(
                isOpen = true,
                step = step,
                isStartOver = isStartOver,
                chosen = DataKind.entries.filterTo(mutableSetOf()) { it.name in saved[2].split(",") },
                places = SavedPlaces(email = saved[3].ifEmpty { null }, fileName = saved[4].ifEmpty { null }),
            )
        backup.restore(saved.drop(OWN_WORDS))
    }

    private companion object {
        const val OWN_WORDS = 5
    }
}

private val ClearStep.isCounting: Boolean
    get() = this != ClearStep.WORKING && this != ClearStep.DONE && this != ClearStep.FAILED

private val ClearDataState.beforeLastStep: ClearStep
    get() = if (isNothingRecorded) ClearStep.REVIEW else ClearStep.SAVE

/** Only the places that hold everything that is here now. */
fun BackupState.places(): SavedPlaces {
    val account = cloud as? CloudPlace.SignedIn
    return SavedPlaces(
        email = account?.email?.takeIf { isInCloud },
        fileName = file?.name?.takeIf { isInFile },
        hasFilePassword = file?.hasPassword == true && isInFile,
        hasCopyPin = account?.hasCopyPin == true,
        isProfileKept = account?.isProfileKept == true,
    )
}
