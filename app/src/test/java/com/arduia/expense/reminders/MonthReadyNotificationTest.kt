package com.arduia.expense.reminders

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.arduia.expense.date.CalendarStart
import com.arduia.expense.feature.notifications.NotificationDestination
import com.arduia.expense.feature.notifications.Reminder
import com.arduia.expense.feature.notifications.ReminderKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

/** What the lock screen may show (REQ-REP-2 R14, C16): the month, never an amount. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class MonthReadyNotificationTest {
    private val firstOfMonth = CalendarStart(firstDayOfWeek = 1)
    private val may = Reminder(ReminderKind.MONTH_READY, "2026-05", emptySet())

    private fun wordsIn(tag: String): Context {
        val context: Context = ApplicationProvider.getApplicationContext()
        val language = Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag(tag)) }
        return context.createConfigurationContext(language)
    }

    @Test
    fun namesTheMonth_andOpensReports() {
        val shown = may.toNotification(wordsIn("en"), firstOfMonth)
        assertEquals("Your May report is ready", shown.title)
        assertEquals("Tap to open it after unlocking", shown.body)
        assertEquals(NotificationDestination.Reports, shown.destination)
    }

    @Test
    fun everyLanguage_namesTheMonth_withoutAmounts() {
        listOf("cn", "de", "my", "ru", "th").forEach { tag ->
            val shown = may.toNotification(wordsIn(tag), firstOfMonth)
            assertFalse(tag, "%" in shown.title)
            assertFalse(tag, shown.title.any { it.isDigit() } && tag != "cn")
        }
    }

    @Test
    fun aNewerMonth_takesThePlaceOfTheLast() {
        val june = Reminder(ReminderKind.MONTH_READY, "2026-06", emptySet())
        val english = wordsIn("en")
        val shown = may.toNotification(english, firstOfMonth)
        assertEquals(shown.displayId, june.toNotification(english, firstOfMonth).displayId)
    }

    // REQ-MORE-4 R14, C14: a month of other dates is named by them.
    @Test
    fun moreC14_aMonthFromDay15_isNamedByItsDates_inEveryLanguage() {
        val ended = Reminder(ReminderKind.MONTH_READY, "2026-04-15", emptySet())
        val from15 = CalendarStart(firstDayOfWeek = 1, monthDay = 15)
        assertEquals("Your Apr 15 – May 14 report is ready", ended.toNotification(wordsIn("en"), from15).title)
        listOf("cn", "de", "my", "ru", "th").forEach { tag ->
            val title = ended.toNotification(wordsIn(tag), from15).title
            assertFalse(tag, "%" in title)
            assertTrue("$tag $title", title.any { it.isDigit() })
        }
    }
}
