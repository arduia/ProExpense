package com.arduia.expense.feature.reports.di

import android.content.Context
import com.arduia.expense.feature.reports.PrefsReportChoicesStore
import com.arduia.expense.feature.reports.ReportChoicesStore
import com.arduia.expense.storage.AndroidPlatformKeyValueStore
import org.koin.dsl.module

private const val PREFS = "reports"

val reportsPlatformModule =
    module {
        single<ReportChoicesStore> {
            PrefsReportChoicesStore(AndroidPlatformKeyValueStore(get<Context>().getSharedPreferences(PREFS, Context.MODE_PRIVATE)))
        }
    }
