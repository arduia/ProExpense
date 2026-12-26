package com.arduia.expense.feature.loan.di

import com.arduia.expense.feature.loan.FriendFilterStore
import com.arduia.expense.feature.loan.SharedPrefsFriendFilterStore
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val loanPlatformModule =
    module {
        single<FriendFilterStore> { SharedPrefsFriendFilterStore(androidContext()) }
    }
