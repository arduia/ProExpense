package com.arduia.expense.storage.di

import com.arduia.expense.data.AccountBackup
import com.arduia.expense.data.AccountCopies
import com.arduia.expense.data.AccountRepository
import com.arduia.expense.data.AndroidKeyVault
import com.arduia.expense.data.ConnectRepository
import com.arduia.expense.data.KeyVault
import com.arduia.expense.data.KeystorePlace
import com.arduia.expense.storage.BackgroundStorage
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.binds
import org.koin.dsl.module

/** The shared [storageBindings] expose `core:data` contracts; what they do waits until the opener is done. */
val storageModule =
    module {
        includes(storageBindings)
        single { BackgroundStorage(androidContext()) }
        single { get<BackgroundStorage>().opener }
        single { get<BackgroundStorage>().storage }
        single<KeyVault> { AndroidKeyVault(KeystorePlace(androidContext())) }
        single { get<BackgroundStorage>().accounts(get()) } binds
            arrayOf(AccountRepository::class, AccountBackup::class, AccountCopies::class)
        single<ConnectRepository> { get<BackgroundStorage>().connections(get(), get()) }
    }
