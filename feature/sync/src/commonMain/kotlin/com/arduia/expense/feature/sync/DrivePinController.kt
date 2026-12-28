package com.arduia.expense.feature.sync

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PinEntryPhase { TYPING, CHECKING, WRONG, WAITING, OFFLINE, FAILED, OPEN }

/** Entering the Drive PIN on a new phone (TD-SYNC-4, state matrix). */
data class DrivePinEntryState(
    val digits: Int = 0,
    val phase: PinEntryPhase = PinEntryPhase.TYPING,
    val waitSeconds: Int = 0,
    val hint: String? = null,
    val isHintShown: Boolean = false,
) {
    val isKeypadOn: Boolean get() = phase !in setOf(PinEntryPhase.CHECKING, PinEntryPhase.WAITING, PinEntryPhase.OPEN)
}

enum class PinSetupStep { CHOOSE, REPEAT, HINT }

enum class PinSaving { NONE, SAVING, OFFLINE, FAILED }

/** Adding or changing the PIN, or only its hint. Nothing is stored before the last step. */
data class DrivePinSetupState(
    val step: PinSetupStep = PinSetupStep.CHOOSE,
    val digits: String = "",
    val isDifferent: Boolean = false,
    val hint: String = "",
    val isHintRefused: Boolean = false,
    val saving: PinSaving = PinSaving.NONE,
    val isHintOnly: Boolean = false,
)

/** Which PIN page covers the screen that opened it. */
enum class DrivePinPage { SETUP, ENTRY }

/** Which screen the page lies over; the others on the way there must not show it too. */
enum class DrivePinOpener { CLOUD_SYNC, APP }

enum class DrivePinDone { ON, CHANGED, HINT_CHANGED, OFF, NEW_COPY }

/** Lives as long as the app, so turning the phone does not end what is being stored. */
class DrivePinController(
    private val scope: CoroutineScope,
    private val pins: DrivePin,
    private val keys: SyncKeyStore,
    private val onOpen: () -> Unit,
) {
    private val mutablePage = MutableStateFlow<DrivePinPage?>(null)
    val page: StateFlow<DrivePinPage?> = mutablePage.asStateFlow()

    /** Kept here and not on the screen, because the app lock takes the screen away (REQ-SYNC-3 C62). */
    var opener = DrivePinOpener.CLOUD_SYNC
        private set

    private val mutableEntry = MutableStateFlow(DrivePinEntryState())
    val entry: StateFlow<DrivePinEntryState> = mutableEntry.asStateFlow()

    private val mutableSetup = MutableStateFlow(DrivePinSetupState())
    val setup: StateFlow<DrivePinSetupState> = mutableSetup.asStateFlow()

    /** Turning the PIN off, or deleting a copy that cannot be opened: both ask in a dialog. */
    private val mutableAnswer = MutableStateFlow(PinSaving.NONE)
    val answer: StateFlow<PinSaving> = mutableAnswer.asStateFlow()

    private val mutableDone = MutableSharedFlow<DrivePinDone>(extraBufferCapacity = 1)
    val done: SharedFlow<DrivePinDone> = mutableDone.asSharedFlow()

    private var typed = ""
    private var chosen = ""
    private var entryJob: Job? = null

    // --- Entering ---

    fun startEntry(from: DrivePinOpener = DrivePinOpener.CLOUD_SYNC) {
        opener = from
        mutablePage.value = DrivePinPage.ENTRY
        // Left and opened again while a PIN is being checked: that answer is still to come.
        if (mutableEntry.value.phase == PinEntryPhase.CHECKING) return
        entryJob?.cancel()
        typed = ""
        mutableEntry.value = DrivePinEntryState()
        entryJob =
            scope.launch {
                launch { pins.hint()?.let { hint -> mutableEntry.update { it.copy(hint = hint) } } }
                waitIfNeeded()
            }
    }

    fun leaveEntry() {
        entryJob?.cancel()
        mutablePage.value = null
    }

    fun showHint() = mutableEntry.update { it.copy(isHintShown = true) }

    fun enterDigit(digit: Int) {
        if (!mutableEntry.value.isKeypadOn || typed.length >= DrivePin.PIN_LENGTH) return
        typed += digit
        showTyped()
        if (typed.length == DrivePin.PIN_LENGTH) check()
    }

    fun deleteEntryDigit() {
        if (!mutableEntry.value.isKeypadOn) return
        typed = typed.dropLast(1)
        showTyped()
    }

    private fun showTyped() = mutableEntry.update { it.copy(digits = typed.length, phase = PinEntryPhase.TYPING) }

    private fun check() {
        val pin = typed
        mutableEntry.update { it.copy(phase = PinEntryPhase.CHECKING) }
        scope.launch {
            val result = pins.open(pin)
            typed = ""
            when (result) {
                DrivePinResult.DONE -> {
                    mutableEntry.update { it.copy(phase = PinEntryPhase.OPEN) }
                    // First, so that the screen below no longer asks for it when the page goes.
                    onOpen()
                    mutablePage.value = null
                }
                DrivePinResult.OFFLINE -> mutableEntry.update { it.copy(digits = 0, phase = PinEntryPhase.OFFLINE) }
                DrivePinResult.WRONG_PIN ->
                    if (!waitIfNeeded()) {
                        mutableEntry.update { it.copy(digits = 0, phase = PinEntryPhase.WRONG, isHintShown = true) }
                    }
                else -> mutableEntry.update { it.copy(digits = 0, phase = PinEntryPhase.FAILED) }
            }
        }
    }

    /** True once a wait is over, false when there was none. */
    private suspend fun waitIfNeeded(): Boolean {
        var left = pins.waitMillis()
        if (left == 0L) return false
        while (left > 0) {
            val seconds = ((left + SECOND - 1) / SECOND).toInt()
            mutableEntry.update {
                it.copy(digits = 0, phase = PinEntryPhase.WAITING, waitSeconds = seconds, isHintShown = true)
            }
            delay(left - (seconds - 1) * SECOND)
            left = pins.waitMillis()
        }
        mutableEntry.update { it.copy(phase = PinEntryPhase.TYPING, waitSeconds = 0) }
        return true
    }

    // --- Adding and changing ---

    fun startSetup(isHintOnly: Boolean = false) {
        opener = DrivePinOpener.CLOUD_SYNC
        mutablePage.value = DrivePinPage.SETUP
        chosen = ""
        val hint =
            keys.lock.value
                ?.hint
                .orEmpty()
        mutableSetup.value =
            if (isHintOnly) {
                DrivePinSetupState(PinSetupStep.HINT, hint = hint, isHintOnly = true)
            } else {
                DrivePinSetupState()
            }
    }

    fun chooseDigit(digit: Int) {
        val state = mutableSetup.value
        val digits = state.digits + digit
        when {
            state.step == PinSetupStep.HINT || digits.length > DrivePin.PIN_LENGTH -> Unit
            digits.length < DrivePin.PIN_LENGTH ->
                mutableSetup.value = state.copy(digits = digits, isDifferent = false)
            state.step == PinSetupStep.CHOOSE -> {
                chosen = digits
                mutableSetup.value = DrivePinSetupState(PinSetupStep.REPEAT)
            }
            digits == chosen -> mutableSetup.value = DrivePinSetupState(PinSetupStep.HINT)
            else -> mutableSetup.value = state.copy(digits = "", isDifferent = true)
        }
    }

    fun deleteSetupDigit() = mutableSetup.update { it.copy(digits = it.digits.dropLast(1)) }

    fun setHint(hint: String) {
        if (mutableSetup.value.saving == PinSaving.SAVING) return
        mutableSetup.update {
            it.copy(hint = hint.take(DrivePin.HINT_LENGTH), isHintRefused = false, saving = PinSaving.NONE)
        }
    }

    /** False when there is no step before this one, so the screen closes. */
    fun setupBack(): Boolean {
        val state = mutableSetup.value
        if (state.saving == PinSaving.SAVING) return true
        val isFirst = state.isHintOnly || state.step == PinSetupStep.CHOOSE
        if (isFirst) {
            mutablePage.value = null
        } else {
            mutableSetup.value =
                DrivePinSetupState(if (state.step == PinSetupStep.HINT) PinSetupStep.REPEAT else PinSetupStep.CHOOSE)
        }
        return !isFirst
    }

    fun save() {
        val state = mutableSetup.value
        if (state.saving == PinSaving.SAVING || state.isHintRefused) return
        val wasOn = keys.lock.value?.hasPin == true
        mutableSetup.value = state.copy(saving = PinSaving.SAVING)
        scope.launch {
            val result = if (state.isHintOnly) pins.changeHint(state.hint) else pins.change(chosen, state.hint)
            when (result) {
                DrivePinResult.DONE -> {
                    chosen = ""
                    mutablePage.value = null
                    mutableDone.emit(
                        when {
                            state.isHintOnly -> DrivePinDone.HINT_CHANGED
                            wasOn -> DrivePinDone.CHANGED
                            else -> DrivePinDone.ON
                        },
                    )
                }
                DrivePinResult.HINT_HAS_PIN ->
                    mutableSetup.value = state.copy(isHintRefused = true, saving = PinSaving.NONE)
                else -> mutableSetup.value = state.copy(saving = result.asSaving())
            }
        }
    }

    // --- Questions ---

    fun turnOff() = answerWith(DrivePinDone.OFF) { pins.change(pin = null) }

    fun startNewCopy() = answerWith(DrivePinDone.NEW_COPY) { pins.startNew() }

    /** The dialog was closed, so its last problem is not shown again. */
    fun leaveQuestion() {
        if (mutableAnswer.value != PinSaving.SAVING) mutableAnswer.value = PinSaving.NONE
    }

    private fun answerWith(
        done: DrivePinDone,
        block: suspend () -> DrivePinResult,
    ) {
        if (mutableAnswer.value == PinSaving.SAVING) return
        mutableAnswer.value = PinSaving.SAVING
        scope.launch {
            val result = block()
            mutableAnswer.value = result.asSaving()
            if (result == DrivePinResult.DONE) {
                if (done == DrivePinDone.NEW_COPY) {
                    onOpen()
                    leaveEntry()
                }
                mutableDone.emit(done)
            }
        }
    }

    private fun DrivePinResult.asSaving() =
        when (this) {
            DrivePinResult.DONE -> PinSaving.NONE
            DrivePinResult.OFFLINE -> PinSaving.OFFLINE
            else -> PinSaving.FAILED
        }

    private companion object {
        const val SECOND = 1_000L
    }
}
