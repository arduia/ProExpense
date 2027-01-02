package com.arduia.expense.feature.importexport

import com.arduia.expense.data.ClearDataRepository
import com.arduia.expense.data.CloudCheck
import com.arduia.expense.data.CloudClearing
import com.arduia.expense.data.CloudDeletion
import com.arduia.expense.data.CloudNeed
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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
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
    /** In the cloud it is a file, to be imported, and not the synced copy (R25). */
    val isCloudFile: Boolean = false,
    val hasCloudFilePassword: Boolean = false,
)

/** "Clear Google Drive too" (R22). */
data class CloudChoice(
    val isOn: Boolean = false,
    /** Everything in the cloud is being brought here; until then nobody knows whether it can stay on. */
    val isChecking: Boolean = false,
    val otherPhones: List<String> = emptyList(),
    /** Why it went off again. */
    val problem: CloudCheck? = null,
) {
    /** True for whatever is cleared, until something about the account or the connection changes. */
    internal val lastingProblem: CloudCheck.NotPossible?
        get() = (problem as? CloudCheck.NotPossible)?.takeIf { it.need != CloudNeed.RECORDS }
}

/** What became of the cloud when it was to be cleared too (R28). */
enum class CloudResult {
    CLEARED,

    /** The deletions wait for the next sync. */
    LATER,

    /** Nothing was changed there. */
    FAILED,

    /** A part is gone; trying again goes on from there. */
    PARTLY,
}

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
    val cloudChoice: CloudChoice = CloudChoice(),
    val cloudResult: CloudResult? = null,
    /** The cloud goes first; this phone still has everything. */
    val isClearingCloud: Boolean = false,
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
    private val clearing: CloudClearing,
    val backup: BackupCheck,
) {
    private val mutableState = MutableStateFlow(ClearDataState())
    val state: StateFlow<ClearDataState> = mutableState.asStateFlow()

    private var following: Job? = null
    private var checking: Job? = null

    /** An earlier start of the app was closed in the middle of Start over (R11). */
    val isUnfinished: Boolean get() = startOver.isUnfinished

    fun open() {
        if (state.value.isOpen) return
        mutableState.value = ClearDataState(isOpen = true)
        follow()
    }

    private fun follow() {
        backup.open()
        following?.cancel()
        following =
            scope.launch {
                launch {
                    data.observeAmounts().collect { amounts ->
                        // What is shown while and after clearing is what was removed.
                        mutableState.update { if (it.step.isCounting) it.copy(amounts = amounts) else it }
                    }
                }
                backup.state
                    .map { it.cloud }
                    .filter { it != CloudPlace.Loading }
                    .map(Reach::of)
                    .distinctUntilChanged()
                    .collect(::cloudChanged)
            }
    }

    /** Whether it is possible at all is known without asking the cloud; [CloudClearing.prepare] knows the rest. */
    private fun cloudChanged(reach: Reach?) {
        val shown = state.value
        if (!shown.step.isBeforeSaving) return
        val problem = reach?.need?.let(CloudCheck::NotPossible)
        val isOver = shown.cloudChoice.lastingProblem != null
        if (problem != null || reach == null || isOver) chooseCloud(CloudChoice(problem = problem))
    }

    /** Whatever was being checked is of no interest any more, and neither is its answer. */
    private fun chooseCloud(choice: CloudChoice) {
        checking?.cancel()
        backup.setClearingCloud(choice.isOn && !choice.isChecking)
        mutableState.update { it.copy(cloudChoice = choice) }
    }

    /** Turned on, everything in the cloud comes here first, so that the backup holds it too (R22, R26). */
    fun setClearCloud(isOn: Boolean) {
        val shown = state.value
        if (shown.step != ClearStep.REVIEW) return
        chooseCloud(CloudChoice(isOn = isOn, isChecking = isOn))
        if (!isOn) return
        checking =
            scope.launch {
                val answer = clearing.prepare()
                val isNothingThere = answer == CloudCheck.NotPossible(CloudNeed.RECORDS)
                val choice =
                    when {
                        answer is CloudCheck.Ready -> CloudChoice(isOn = true, otherPhones = answer.otherPhones)
                        // Start over also clears the profile there, and that nothing comes back.
                        isNothingThere && shown.isStartOver -> CloudChoice(isOn = true)
                        else -> CloudChoice(problem = answer)
                    }
                backup.setClearingCloud(choice.isOn)
                mutableState.update { it.copy(cloudChoice = choice) }
            }
    }

    /** "Keep my data", and leaving after the result. Never in the middle of clearing. */
    fun close() {
        if (state.value.step == ClearStep.WORKING) return
        following?.cancel()
        checking?.cancel()
        backup.close()
        mutableState.value = ClearDataState()
    }

    /** More was left. Start over lies over the whole app, and its result stays until the user has seen it (R11). */
    fun leave() {
        if (!state.value.isStartingOver) close()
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
                ClearStep.REVIEW ->
                    if (it.cloudChoice.isChecking) {
                        it
                    } else {
                        it.copy(step = if (it.isNothingRecorded) last else ClearStep.SAVE)
                    }
                ClearStep.SAVE -> if (backup.state.value.isSaved) it.copy(step = last) else it
                else -> it
            }
        }

    fun pinVerified() = mutableState.update { if (it.step == ClearStep.PIN) it.copy(step = ClearStep.CONFIRM) else it }

    fun back() {
        val shown = state.value
        when (shown.step) {
            ClearStep.CHOOSE, ClearStep.DONE, ClearStep.FAILED -> close()
            ClearStep.REVIEW -> {
                // Always off at first (R22).
                chooseCloud(CloudChoice(problem = shown.cloudChoice.lastingProblem))
                goTo(ClearStep.CHOOSE)
            }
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
        val isCloudFirst = shown.isCloudFirst
        mutableState.update { it.copy(step = ClearStep.WORKING, isClearingCloud = isCloudFirst) }
        scope.launch {
            if (!isCloudReady(shown)) return@launch
            val amounts = data.observeAmounts().first()
            // Nothing recorded is nothing to lose; otherwise the save has to be good at this very moment (R7).
            if (!amounts.isNothingRecorded && !backup.isStillSaved()) {
                mutableState.update { it.copy(step = ClearStep.SAVE, amounts = amounts, isClearingCloud = false) }
                backup.open()
                return@launch
            }
            backup.stopFollowing()
            // A failed Start over has signed out already; where the backup is, is still true.
            val places = if (shown.step == ClearStep.FAILED) shown.places else backup.state.value.places()
            mutableState.update { it.copy(amounts = amounts, removed = amounts, places = places) }
            if (isCloudFirst && !clearCloud()) return@launch
            val result = if (shown.isStartOver) startOver() else clear(state.value.kinds, shown.cloudChoice.isOn)
            goTo(if (result is Result.Success) ClearStep.DONE else ClearStep.FAILED)
        }
    }

    /** What another phone sent since the check would be deleted without having been saved (R26). */
    private suspend fun isCloudReady(shown: ClearDataState): Boolean {
        val isAsked = shown.isCloudFirst || (shown.cloudChoice.isOn && !shown.isStartOver)
        val isReady = !isAsked || clearing.prepare().isReady()
        if (shown.isCloudFirst && !isReady) cloudFailed(shown.cloudResult ?: CloudResult.FAILED)
        // Chosen kinds are cleared here all the same; the cloud follows with the next sync.
        return isReady || !shown.isCloudFirst
    }

    /** The cloud before this phone: when it fails, everything is still here (R28). */
    private suspend fun clearCloud(): Boolean {
        val answer = clearing.clearEverything()
        if (answer == CloudDeletion.DONE) {
            mutableState.update { it.copy(isClearingCloud = false, cloudResult = CloudResult.CLEARED) }
            return true
        }
        val isPartly = answer == CloudDeletion.NOT_FINISHED || state.value.cloudResult == CloudResult.PARTLY
        cloudFailed(if (isPartly) CloudResult.PARTLY else CloudResult.FAILED)
        return false
    }

    private fun cloudFailed(result: CloudResult) {
        // Frozen here as well: "Try again" does not go back to the save step.
        val places = state.value.places.takeIf { it != SavedPlaces() } ?: backup.state.value.places()
        mutableState.update {
            it.copy(step = ClearStep.FAILED, cloudResult = result, places = places, isClearingCloud = false)
        }
    }

    private suspend fun clear(
        kinds: Set<DataKind>,
        inCloudToo: Boolean,
    ): Result<Unit> {
        // Off first, or the next sync would clear the copy too or bring everything back (R14).
        if (!inCloudToo && cloud.isOn()) cloud.turnOff()
        val result = data.clear(kinds, inCloudToo)
        if (inCloudToo && result is Result.Success) {
            val isSent = clearing.sendDeletions()
            mutableState.update { it.copy(cloudResult = if (isSent) CloudResult.CLEARED else CloudResult.LATER) }
        }
        return result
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
        // Start over is finished after a restart, but only when this phone's turn had come (R28).
        val isLost = shown.step == ClearStep.WORKING && (!shown.isStartOver || shown.isClearingCloud)
        if (!shown.isOpen || isLost) return emptyList()
        val own =
            listOf(
                shown.step.name,
                shown.isStartOver.toString(),
                shown.chosen.joinToString(",") { it.name },
                shown.places.email.orEmpty(),
                shown.places.fileName.orEmpty(),
                shown.places.isCloudFile.toString(),
                shown.cloudChoice.isOn.toString(),
                shown.cloudChoice.otherPhones.joinToString("\n"),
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
        val (isCloudOn, phones) = saved.subList(CLOUD_WORDS_AT, OWN_WORDS)
        mutableState.value =
            ClearDataState(
                isOpen = true,
                step = step,
                isStartOver = isStartOver,
                chosen = DataKind.entries.filterTo(mutableSetOf()) { it.name in saved[2].split(",") },
                places =
                    SavedPlaces(
                        email = saved[3].ifEmpty { null },
                        fileName = saved[4].ifEmpty { null },
                        isCloudFile = saved[5].toBoolean(),
                    ),
                cloudResult = CloudResult.CLEARED.takeIf { step == ClearStep.DONE && isCloudOn.toBoolean() },
                cloudChoice =
                    CloudChoice(
                        // A check that was running has ended with the process.
                        isOn = isCloudOn.toBoolean() && !step.isBeforeSaving,
                        otherPhones = phones.split("\n").filter { it.isNotEmpty() },
                    ),
            )
        backup.restore(saved.drop(OWN_WORDS))
        if (step.isBeforeSaving) backup.setClearingCloud(false)
    }

    private companion object {
        const val CLOUD_WORDS_AT = 6
        const val OWN_WORDS = 8
    }
}

private val ClearStep.isCounting: Boolean
    get() = this != ClearStep.WORKING && this != ClearStep.DONE && this != ClearStep.FAILED

/** Signed in, and what stands in the way of anything in the cloud. */
private data class Reach(
    val need: CloudNeed?,
) {
    companion object {
        /** Records may be off on this phone and still be there. */
        fun of(place: CloudPlace): Reach? {
            val need = (place as? CloudPlace.SignedIn ?: return null).need
            return Reach(need.takeIf { it != CloudNeed.RECORDS })
        }
    }
}

private val ClearDataState.isCloudFirst: Boolean
    get() = cloudChoice.isOn && isStartOver && cloudResult != CloudResult.CLEARED

private val ClearStep.isBeforeSaving: Boolean get() = this == ClearStep.CHOOSE || this == ClearStep.REVIEW

private fun CloudCheck.isReady() = this is CloudCheck.Ready || this == CloudCheck.NotPossible(CloudNeed.RECORDS)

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
        isCloudFile = isClearingCloud && isInCloud,
        hasCloudFilePassword = isClearingCloud && isInCloud && cloudFile?.hasPassword == true,
    )
}
