package com.arduia.expense.ui.splash

import androidx.compose.runtime.snapshots.Snapshot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** US-ONB-5 Scenarios 1, 4 and 5 (REQ-ONB-1 R39–R41; C34–C38): the steps of a launch, each in-between one. */
@OptIn(ExperimentalCoroutinesApi::class)
class LaunchSplashTest {
    private fun TestScope.settle() {
        Snapshot.sendApplyNotifications()
        runCurrent()
    }

    private fun TestScope.pass(millis: Long) {
        advanceTimeBy(millis)
        settle()
    }

    @Test
    fun c34_coldStart_drawn_moved_named_done() =
        runTest {
            val launch = LaunchSplash.launched(isWarm = false)
            val seen = mutableListOf(launch.step)
            launch { launch.run() }
            settle()
            launch.onSystemFound()
            settle()
            // The rest of Android's drawing may take longer than the wait for a missing one.
            pass(LaunchSplash.SYSTEM_EXIT_WAIT_MILLIS + 200)
            assertEquals(LaunchStep.System, launch.step)
            assertTrue(launch.onSystemExit(canMove = true))
            seen += launch.step
            pass(280)
            launch.onMarkArrived()
            seen += launch.step
            settle()
            pass(LaunchSplash.NAMED_MILLIS - 1)
            assertEquals(LaunchStep.Named, launch.step)
            pass(2)
            seen += launch.step
            assertEquals(LaunchStep.entries.toList(), seen)
        }

    @Test
    fun c35_nothingMayMove_goesStraightToTheName() =
        runTest {
            val launch = LaunchSplash.launched(isWarm = false)
            launch.onSystemFound()
            assertFalse(launch.onSystemExit(canMove = false))
            assertEquals(LaunchStep.Named, launch.step)
        }

    @Test
    fun c38_androidShowsNoSplash_theNameFollowsByItself() =
        runTest {
            val launch = LaunchSplash.launched(isWarm = false)
            launch { launch.run() }
            settle()
            pass(LaunchSplash.SYSTEM_EXIT_WAIT_MILLIS + 1)
            assertEquals(LaunchStep.Named, launch.step)
            pass(LaunchSplash.NAMED_MILLIS + 1)
            assertEquals(LaunchStep.Done, launch.step)
        }

    @Test
    fun aLateSplash_isOnlyTakenAway() =
        runTest {
            val launch = LaunchSplash.launched(isWarm = false)
            launch { launch.run() }
            settle()
            pass(LaunchSplash.SYSTEM_EXIT_WAIT_MILLIS + 1)
            launch.onSystemFound()
            assertFalse(launch.onSystemExit(canMove = true))
            assertEquals(LaunchStep.Named, launch.step)
            pass(LaunchSplash.NAMED_MILLIS + 1)
            assertEquals(LaunchStep.Done, launch.step)
        }

    @Test
    fun c37_warmStart_leavesTheNameOut() =
        runTest {
            val launch = LaunchSplash.launched(isWarm = true)
            launch.onSystemFound()
            launch.onSystemExit(canMove = true)
            launch.onMarkArrived()
            assertEquals(LaunchStep.Done, launch.step)
        }

    @Test
    fun c39_aRebuiltScreen_holdsNothingBack() {
        assertEquals(LaunchStep.Done, LaunchSplash.recreated().step)
    }

    @Test
    fun remainingDrawing_isWaitedFor_butNeverLongerThanItIs() {
        assertEquals(400L, remainingMillis(startMillis = 1_000, durationMillis = 600, nowMillis = 1_200))
        assertEquals(0L, remainingMillis(startMillis = 1_000, durationMillis = 600, nowMillis = 9_000))
        assertEquals(600L, remainingMillis(startMillis = 5_000, durationMillis = 600, nowMillis = 1_000))
        assertEquals(0L, remainingMillis(startMillis = 0, durationMillis = 0, nowMillis = 9_000))
    }
}
