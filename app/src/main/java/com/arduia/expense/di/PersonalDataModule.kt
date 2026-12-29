package com.arduia.expense.di

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import com.arduia.expense.data.PersonalDataStore
import com.arduia.expense.data.PreferencesData
import com.arduia.expense.data.StartOver
import com.arduia.expense.feature.importexport.ExportFileWriter
import com.arduia.expense.feature.notifications.NotificationsController
import com.arduia.expense.feature.notifications.ReminderScheduler
import com.arduia.expense.feature.reports.file.ReportFolder
import org.koin.android.ext.koin.androidContext
import org.koin.core.qualifier.named
import org.koin.dsl.module

/** Every place outside the database and its key-value store that keeps something of the user (REQ-MORE-5 R12). */
private val personalPreferences =
    arrayOf(
        "quick_access_prefs",
        "expense_draft",
        "friends_prefs",
        "reports",
        "notification_prefs",
        "reminder_prefs",
        "proexpense_google_profile",
        "proexpense_drive_key",
        "proexpense_sync_secure_store",
    )

/** What Start over clears. `PersonalDataTest` fails for a place that is missing here. */
val personalDataModule =
    module {
        // Turned off before their preferences go: the push token is deleted and no reminder is planned any more.
        single<PersonalDataStore>(named("notifications")) {
            val push: NotificationsController = get()
            PersonalDataStore { if (push.isEnabled()) push.setEnabled(false) }
        }
        single<PersonalDataStore>(named("reminders")) {
            val planned: ReminderScheduler = get()
            PersonalDataStore { planned.setScheduled(false) }
        }
        // A reminder about the budget or a loan that is still in the notification list.
        single<PersonalDataStore>(named("shown notifications")) {
            val context: Context = androidContext()
            PersonalDataStore { NotificationManagerCompat.from(context).cancelAll() }
        }
        single<PersonalDataStore>(named("files")) {
            val context: Context = androidContext()
            PersonalDataStore {
                ExportFileWriter.deleteAll(context)
                ReportFolder.of(context).clear()
            }
        }
        single<PersonalDataStore>(named("preferences")) { PreferencesData(androidContext(), *personalPreferences) }
        // In this order: what is turned off asks its own preferences whether it is on.
        single {
            val stores =
                listOf("notifications", "reminders", "shown notifications", "files", "key values", "preferences")
                    .map { get<PersonalDataStore>(named(it)) }
            StartOver(get(), get(), stores, get())
        }
    }
