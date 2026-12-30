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

/** US-ONB-5 Scenarios 1, 4 and 5 (REQ-ONB-1 R40, R50, R52, R55; C38, C47, C53): each step of a launch. */
@OptIn(ExperimentalCoroutinesApi::class)
class LaunchSplashTest {
    private fun TestScope.pass(millis: Long) {
        advanceTimeBy(millis)
        Snapshot.sendApplyNotifications()
        runCurrent()
    }

    @Test
    fun c53_coldStart_background_showing_done() =
        runTest {
            val launch = LaunchSplash.launched(isWarm = false)
            val seen = mutableListOf(launch.step)
            launch { launch.run() }
            pass(100)
            assertEquals(LaunchStep.System, launch.step)
            launch.onSystemGone()
            pass(1)
            seen += launch.step
            pass(LaunchSplash.SHOWN_MILLIS - 2)
            assertEquals(LaunchStep.Showing, launch.step)
            pass(2)
            seen += launch.step
            assertEquals(LaunchStep.entries.toList(), seen)
        }

    @Test
    fun c38_androidShowsNoSplash_theAppsFollowsByItself() =
        runTest {
            val launch = LaunchSplash.launched(isWarm = false)
            launch { launch.run() }
            pass(LaunchSplash.SYSTEM_EXIT_WAIT_MILLIS + 1)
            assertEquals(LaunchStep.Showing, launch.step)
            launch.onSystemGone()
            pass(LaunchSplash.SHOWN_MILLIS + 1)
            assertEquals(LaunchStep.Done, launch.step)
        }

    // R40: with the data ready, the whole launch ends within 1.5 s, the fade included.
    @Test
    fun theLongestLaunch_staysWithinItsLimit() {
        val fade = 200
        assertTrue(LaunchSplash.SYSTEM_EXIT_WAIT_MILLIS + LaunchSplash.SHOWN_MILLIS + fade <= 1_500)
    }

    @Test
    fun c47_warmOrRebuilt_holdsNothingBack_andStaysThatWay() =
        runTest {
            listOf(LaunchSplash.launched(isWarm = true), LaunchSplash.recreated()).forEach { launch ->
                assertEquals(LaunchStep.Done, launch.step)
                assertFalse(launch.showsSplash)
                launch.onSystemGone()
                launch.run()
                assertEquals(LaunchStep.Done, launch.step)
            }
        }
}
