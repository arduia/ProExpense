package com.arduia.expense.ui.splash

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/** What the launch shows, in order (REQ-ONB-1 R50–R52). */
enum class LaunchStep {
    /** Android's own splash, which is only the background. */
    System,

    /** The mark moves up, circle and name appear, the ring draws itself. */
    Showing,

    /** The splash holds nothing back any more; it only stays while data is missing. */
    Done,
}

/** The steps of one launch. Android's view is handled by the activity; this only decides what is shown. */
@Stable
class LaunchSplash private constructor(
    /** False when the app was still in memory or is only built anew: then its screen comes directly (R52). */
    val isAnimated: Boolean,
) {
    var step by mutableStateOf(if (isAnimated) LaunchStep.System else LaunchStep.Done)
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
        delay(SplashTimeline.END_MILLIS.toLong())
        step = LaunchStep.Done
    }

    companion object {
        /** Android hands over right after the app's first frame, so this only ends a wait for nothing. */
        const val SYSTEM_EXIT_WAIT_MILLIS = 400L

        /** [isWarm]: the app was still in memory, so its name was shown a moment ago. */
        fun launched(isWarm: Boolean) = LaunchSplash(isAnimated = !isWarm)

        /** The screen is only built anew, for a language change or a rotation. */
        fun recreated() = LaunchSplash(isAnimated = false)
    }
}
