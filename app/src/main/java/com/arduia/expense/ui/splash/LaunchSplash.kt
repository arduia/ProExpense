package com.arduia.expense.ui.splash

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Rect
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/** What the launch shows, in order (REQ-ONB-1 R39, R40). */
enum class LaunchStep {
    /** Android's own splash, or nothing of it: then the app's splash is already there, complete. */
    System,

    /** Android's mark is on its way into the circle; the app's own mark is not drawn yet. */
    Moving,

    /** The app's splash with name and tagline. */
    Named,

    /** The splash holds nothing back any more; it only stays while data is missing. */
    Done,
}

/** The steps of one launch. Android's view is handled by the activity; this only decides what is shown. */
@Stable
class LaunchSplash private constructor(
    initial: LaunchStep,
    private val isWarm: Boolean,
) {
    var step by mutableStateOf(initial)
        private set

    /** Where the image of the app's own mark is in the window, in pixels, once it is laid out. */
    var markBounds by mutableStateOf<Rect?>(null)

    private var isHandingOver by mutableStateOf(false)

    /** Android has handed its splash over; what is left of its drawing is waited for, however long. */
    fun onSystemFound() {
        isHandingOver = true
    }

    /**
     * Android gives its splash up. True when its mark should be moved onto the app's; false when it is only
     * to be taken away, because there is no mark, nothing may move, or the app has gone on without it.
     */
    fun onSystemExit(canMove: Boolean): Boolean {
        if (step != LaunchStep.System) return false
        step = if (canMove) LaunchStep.Moving else afterMark()
        return canMove
    }

    fun onMarkArrived() {
        if (step == LaunchStep.Moving) step = afterMark()
    }

    /** Runs the launch to its end; also when Android shows no splash of its own and so never gives one up. */
    suspend fun run() {
        withTimeoutOrNull(SYSTEM_EXIT_WAIT_MILLIS) { snapshotFlow { isHandingOver }.first { it } }
        if (!isHandingOver && step == LaunchStep.System) step = afterMark()
        snapshotFlow { step }.first { it == LaunchStep.Named || it == LaunchStep.Done }
        if (step == LaunchStep.Named) {
            delay(NAMED_MILLIS)
            step = LaunchStep.Done
        }
    }

    private fun afterMark(): LaunchStep = if (isWarm) LaunchStep.Done else LaunchStep.Named

    companion object {
        const val NAMED_MILLIS = 500L

        /** Android hands over right after the app's first frame, so this only ends a wait for nothing. */
        const val SYSTEM_EXIT_WAIT_MILLIS = 400L

        /** [isWarm]: the app was still in memory, so its name was shown a moment ago. */
        fun launched(isWarm: Boolean) = LaunchSplash(LaunchStep.System, isWarm)

        /** The screen is only built anew, for a language change or a rotation. */
        fun recreated() = LaunchSplash(LaunchStep.Done, isWarm = true)
    }
}
