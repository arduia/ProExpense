package com.arduia.expense.storage.di

import com.arduia.expense.data.StorageStatus
import com.arduia.expense.storage.ProExpenseStorage
import com.arduia.expense.storage.StorageOpener
import com.arduia.expense.storage.create
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/**
 * Nothing is opened until somebody asks for a repository or calls [StorageOpener.start]; the shared
 * [storageBindings] expose `core:data` contracts.
 */
val storageModule =
    module {
        includes(storageBindings)
        single { StorageOpener { onUpdate -> ProExpenseStorage.create(androidContext(), onUpdate = onUpdate) } }
        single<StorageStatus> { get<StorageOpener<ProExpenseStorage>>() }
        single { get<StorageOpener<ProExpenseStorage>>().open() }
    }
