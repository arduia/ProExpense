package com.arduia.expense.di

import com.arduia.expense.feature.notifications.ReminderScheduler
import com.arduia.expense.reminders.WorkManagerReminderScheduler
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val appModule =
    module {
        single<ReminderScheduler> { WorkManagerReminderScheduler(androidContext()) }
    }
