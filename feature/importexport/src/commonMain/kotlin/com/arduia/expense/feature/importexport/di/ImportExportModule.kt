package com.arduia.expense.feature.importexport.di

import com.arduia.expense.feature.importexport.BackupCheck
import com.arduia.expense.feature.importexport.BackupSession
import com.arduia.expense.feature.importexport.ClearDataSession
import com.arduia.expense.feature.importexport.DriveCopySession
import com.arduia.expense.feature.importexport.ExportGroupedDataUseCase
import com.arduia.expense.feature.importexport.RestoreSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.dsl.module

val importExportModule =
    module {
        factory { ExportGroupedDataUseCase(get(), get()) }
        // One each: a save made for clearing proves nothing after it was closed.
        factory { BackupCheck(appScope(), get(), get(), get(), get(), get()) }
        single { ClearDataSession(appScope(), get(), get(), get(), get(), get()) }
        single { DriveCopySession(appScope(), get(), get()) }
        single { RestoreSession(appScope(), get(), get(), get(), get(), get(), get(), get()) }
        single { BackupSession(appScope(), get(), get(), get(), get(), get(), get(), get()) }
    }

/** These outlive the screens, the PIN lock and a rotation. */
private fun appScope() = CoroutineScope(SupervisorJob() + Dispatchers.Default)
