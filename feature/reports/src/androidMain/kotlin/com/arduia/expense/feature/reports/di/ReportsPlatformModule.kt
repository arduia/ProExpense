package com.arduia.expense.feature.reports.di

import android.content.Context
import com.arduia.expense.data.CategoryRepository
import com.arduia.expense.feature.reports.PrefsReportChoicesStore
import com.arduia.expense.feature.reports.ReportChoicesStore
import com.arduia.expense.feature.reports.ReportFileWriter
import com.arduia.expense.feature.reports.ReportMaker
import com.arduia.expense.feature.reports.file.AndroidReportFileWriter
import com.arduia.expense.feature.reports.file.ReportFolder
import com.arduia.expense.feature.reports.words.look
import com.arduia.expense.storage.AndroidPlatformKeyValueStore
import kotlinx.coroutines.flow.first
import org.koin.dsl.module

private const val PREFS = "reports"

val reportsPlatformModule =
    module {
        single<ReportChoicesStore> {
            PrefsReportChoicesStore(AndroidPlatformKeyValueStore(get<Context>().getSharedPreferences(PREFS, Context.MODE_PRIVATE)))
        }
        single { ReportFolder.of(get<Context>()) }
        single<ReportFileWriter> {
            val categories: CategoryRepository = get()
            AndroidReportFileWriter(get<Context>(), get(), { categories.observeAll().first().look() })
        }
        factory { ReportMaker(get(), get()) }
    }
