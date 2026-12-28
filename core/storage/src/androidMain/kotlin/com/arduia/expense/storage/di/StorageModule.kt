package com.arduia.expense.storage.di

import com.arduia.expense.storage.BackgroundStorage
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/** The shared [storageBindings] expose `core:data` contracts; what they do waits until the opener is done. */
val storageModule =
    module {
        includes(storageBindings)
        single { BackgroundStorage(androidContext()) }
        single { get<BackgroundStorage>().opener }
        single { get<BackgroundStorage>().storage }
    }
