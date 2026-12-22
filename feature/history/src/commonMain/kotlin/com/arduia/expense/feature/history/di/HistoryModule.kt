package com.arduia.expense.feature.history.di

import com.arduia.expense.data.DebtRepository
import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.feature.history.DefaultHistoryRepository
import com.arduia.expense.feature.history.DeleteRecordUseCase
import com.arduia.expense.feature.history.HistoryRepository
import com.arduia.expense.feature.history.JournalLoader
import com.arduia.expense.feature.history.UpdateRecordNoteUseCase
import kotlinx.datetime.TimeZone
import org.koin.dsl.module

val historyModule =
    module {
        single<HistoryRepository> { DefaultHistoryRepository(get<FinanceRecordRepository>()) }
        factory { DeleteRecordUseCase(get<FinanceRecordRepository>()) }
        factory { UpdateRecordNoteUseCase(get<FinanceRecordRepository>()) }
        factory { JournalLoader(get<HistoryRepository>(), get<DebtRepository>(), TimeZone.currentSystemDefault()) }
    }
