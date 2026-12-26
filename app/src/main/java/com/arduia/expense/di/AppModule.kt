package com.arduia.expense.di

import com.arduia.expense.domain.PhotoProcessor
import com.arduia.expense.feature.loan.photo.AndroidPhotoProcessor
import com.arduia.expense.feature.notifications.ReminderScheduler
import com.arduia.expense.feature.reports.ReportFileProtector
import com.arduia.expense.reminders.WorkManagerReminderScheduler
import com.arduia.expense.ui.reports.ZipReportProtector
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val appModule =
    module {
        single<ReportFileProtector> { ZipReportProtector() }
        single<PhotoProcessor> { AndroidPhotoProcessor() }
        single<ReminderScheduler> { WorkManagerReminderScheduler(androidContext()) }
    }
