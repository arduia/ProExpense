package com.arduia.expense.ui.reports

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import androidx.test.core.app.ApplicationProvider
import com.arduia.expense.date.CalendarStart
import com.arduia.expense.feature.notifications.ReminderScheduler
import com.arduia.expense.feature.notifications.RemindersController
import com.arduia.expense.feature.notifications.SharedPrefsReminderStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** REQ-REP-2 R14: off at first, on only while Android lets the app notify. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class MonthReadySwitchTest {
    private val app: Application = ApplicationProvider.getApplicationContext()
    private val scheduled = mutableListOf<Boolean>()
    private val reminders = newController()
    private val said = mutableListOf<String>()
    private val switch =
        MonthReadySwitch(app, reminders) { CalendarStart(firstDayOfWeek = 1) }.apply {
            onAsk = { said += "ask" }
            onBlocked = { said += "blocked" }
        }

    private fun newController(): RemindersController {
        val store = SharedPrefsReminderStore(app)
        val scheduler =
            object : ReminderScheduler {
                override fun setScheduled(scheduled: Boolean) {
                    this@MonthReadySwitchTest.scheduled += scheduled
                }
            }
        return RemindersController(store, scheduler, store)
    }

    private fun allow() = shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

    @Test
    fun startsOff_andAsksBeforeTurningOn() {
        assertFalse(switch.isOn)
        switch.set(true)
        assertEquals(listOf("ask"), said)
        assertFalse(switch.isOn)
        allow()
        switch.answered(isGranted = true)
        assertTrue(switch.isOn)
        assertEquals(listOf(true), scheduled)
    }

    @Test
    fun refused_staysOff_andSaysWhereToAllowIt() {
        switch.set(true)
        switch.answered(isGranted = false)
        assertFalse(switch.isOn)
        assertEquals(listOf("ask", "blocked"), said)
        assertTrue(scheduled.isEmpty())
    }

    @Test
    fun notificationsOffInSettings_showsOff_untilAllowedAgain() {
        allow()
        switch.set(true)
        val manager = shadowOf(app.getSystemService(NotificationManager::class.java))
        manager.setNotificationsEnabled(false)
        switch.refresh()
        assertFalse(switch.isOn)
        switch.set(true)
        assertEquals(listOf("blocked"), said)
        manager.setNotificationsEnabled(true)
        switch.refresh()
        assertTrue(switch.isOn)
    }

    @Test
    fun theChoiceIsKept_andTurningOffStopsTheCheck() {
        allow()
        switch.set(true)
        assertTrue(newController().isMonthReadyOn())
        switch.set(false)
        assertFalse(newController().isMonthReadyOn())
        assertEquals(listOf(true, false), scheduled)
    }
}
