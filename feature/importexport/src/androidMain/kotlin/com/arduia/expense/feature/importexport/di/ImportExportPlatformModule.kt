package com.arduia.expense.feature.importexport.di

import com.arduia.expense.feature.importexport.BackupFiles
import com.arduia.expense.feature.importexport.DocumentPlaces
import com.arduia.expense.feature.importexport.ExportFileWriter
import com.arduia.expense.feature.importexport.PhoneBackupFiles
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val importExportPlatformModule =
    module {
        factory<BackupFiles> {
            val context = androidContext()
            PhoneBackupFiles(ExportFileWriter.backupDir(context), DocumentPlaces(context.contentResolver))
        }
    }
