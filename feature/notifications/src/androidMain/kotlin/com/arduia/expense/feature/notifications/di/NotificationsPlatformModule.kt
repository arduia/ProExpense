package com.arduia.expense.feature.notifications.di

import com.arduia.expense.feature.notifications.FirebaseFcmClient
import com.arduia.expense.feature.notifications.FirebasePushRegistration
import com.arduia.expense.feature.notifications.NotificationSettingsStore
import com.arduia.expense.feature.notifications.PushRegistration
import com.arduia.expense.feature.notifications.ReminderStore
import com.arduia.expense.feature.notifications.SharedPrefsNotificationSettingsStore
import com.arduia.expense.feature.notifications.SharedPrefsReminderStore
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val notificationsPlatformModule =
    module {
        single<NotificationSettingsStore> { SharedPrefsNotificationSettingsStore(androidContext()) }
        single<ReminderStore> { SharedPrefsReminderStore(androidContext()) }
        single<PushRegistration> { FirebasePushRegistration(FirebaseFcmClient(androidContext())) }
    }
