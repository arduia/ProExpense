package com.arduia.expense.feature.notifications.di

import com.arduia.expense.feature.notifications.NotificationsController
import com.arduia.expense.feature.notifications.RemindersController
import org.koin.dsl.module

/** Store and registration bindings live in the androidMain-only `notificationsPlatformModule`. */
val notificationsModule =
    module {
        factory { NotificationsController(get(), get()) }
        factory { RemindersController(get(), get(), get()) }
    }
