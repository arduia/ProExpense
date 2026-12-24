package com.arduia.expense.feature.reports.di

import com.arduia.expense.feature.reports.ObserveReportInputs
import com.arduia.expense.feature.reports.ReportRepositories
import org.koin.dsl.module

val reportsModule =
    module {
        factory { ReportRepositories(get(), get(), get(), get(), get(), get(), get(), get(), get()) }
        // One per visit: it carries that visit's request to read the settings again.
        factory { ObserveReportInputs(get()) }
    }
