package com.arduia.expense.ui.splash

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/** The launch, in order (REQ-ONB-1 R50, R52, R55). */
enum class LaunchStep {
    /** Android's own splash, which is only the background, lies over the app's. */
    System,

    /** The app's splash is seen, a still picture. */
    Showing,

    /** The splash holds nothing back any more; it only stays while data is missing. */
    Done,
}

/** What a launch shows until the first screen is there (REQ-ONB-1 R56, R59). */
enum class LaunchKind {
    /** Logo and name. */
    Cold,

    /** The app was still in memory: at most the plain colour of the launch window Android has just shown. */
    Warm,

    /** Only the screen is built anew, for a rotation or a language: no launch window, so no splash colour. */
    Recreated,
}

/** The steps of one launch. Android's view is handled by the activity; this only decides what is shown. */
@Stable
class LaunchSplash private constructor(
    val kind: LaunchKind,
) {
    var step by mutableStateOf(if (kind == LaunchKind.Cold) LaunchStep.System else LaunchStep.Done)
        private set

    private var isSystemGone by mutableStateOf(false)

    /** Android has given its splash up, and its view is taken away. */
    fun onSystemGone() {
        isSystemGone = true
    }

    /** Runs the launch to its end; also when Android shows no splash of its own and so never gives one up. */
    suspend fun run() {
        if (step != LaunchStep.System) return
        withTimeoutOrNull(SYSTEM_EXIT_WAIT_MILLIS) { snapshotFlow { isSystemGone }.first { it } }
        step = LaunchStep.Showing
        delay(SHOWN_MILLIS)
        step = LaunchStep.Done
    }

    companion object {
        /** Long enough to be seen as a picture and not as a flash. */
        const val SHOWN_MILLIS = 600L

        /** Android hands over right after the app's first frame, so this only ends a wait for nothing. */
        const val SYSTEM_EXIT_WAIT_MILLIS = 400L

        /** [isWarm]: the app was still in memory, so its name was shown a moment ago. */
        fun launched(isWarm: Boolean) = LaunchSplash(if (isWarm) LaunchKind.Warm else LaunchKind.Cold)

        fun recreated() = LaunchSplash(LaunchKind.Recreated)
    }
}
