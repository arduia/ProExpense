package com.arduia.expense.feature.importexport.di

import com.arduia.expense.feature.importexport.ClearSelectedDataUseCase
import com.arduia.expense.feature.importexport.ExportDataUseCase
import com.arduia.expense.feature.importexport.ExportGroupedDataUseCase
import com.arduia.expense.feature.importexport.ImportDataUseCase
import com.arduia.expense.feature.importexport.ImportPeopleDataUseCase
import com.arduia.expense.feature.importexport.PreviewImportUseCase
import org.koin.dsl.module

val importExportModule =
    module {
        factory { ExportDataUseCase(get()) }
        factory { ExportGroupedDataUseCase(get()) }
        factory { PreviewImportUseCase(get()) }
        factory { ImportDataUseCase(get()) }
        factory { ImportPeopleDataUseCase(get()) }
        factory { ClearSelectedDataUseCase(get(), get()) }
    }
