package com.arduia.expense.feature.logging.di

import com.arduia.expense.data.DeleteWithUndo
import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.LoanRepository
import com.arduia.expense.data.PlanRepository
import com.arduia.expense.data.RepeatRuleRepository
import com.arduia.expense.feature.logging.DefaultLoggingRepository
import com.arduia.expense.feature.logging.DeleteRecordUseCase
import com.arduia.expense.feature.logging.LoadExpenseForEditUseCase
import com.arduia.expense.feature.logging.LogExpenseUseCase
import com.arduia.expense.feature.logging.LoggingRepository
import com.arduia.expense.feature.logging.LoggingViewModel
import com.arduia.expense.feature.logging.MarkDueLoggedUseCase
import com.arduia.expense.feature.logging.ObserveDueItemsUseCase
import com.arduia.expense.feature.logging.ObserveTagOptionsUseCase
import com.arduia.expense.feature.logging.SetRepeatUseCase
import com.arduia.expense.feature.logging.SkipDueUseCase
import com.arduia.expense.feature.logging.StopRepeatUseCase
import com.arduia.expense.feature.logging.UndoSkipUseCase
import com.arduia.expense.feature.logging.UpdateExpenseUseCase
import com.arduia.expense.feature.logging.localEpochDay
import com.arduia.expense.shared.Identifiers
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import org.koin.dsl.module

val loggingModule =
    module {
        single<LoggingRepository> { DefaultLoggingRepository(get<FinanceRecordRepository>()) }
        factory { ObserveTagOptionsUseCase(get<PlanRepository>(), get<LoanRepository>()) }
        factory { LogExpenseUseCase(get<LoggingRepository>()) }
        factory { UpdateExpenseUseCase(get<FinanceRecordRepository>()) }
        factory { LoadExpenseForEditUseCase(get<FinanceRecordRepository>()) }
        factory { SetRepeatUseCase(get<RepeatRuleRepository>(), newId = Identifiers::newId) }
        factory {
            ObserveDueItemsUseCase(get<RepeatRuleRepository>()) {
                localEpochDay(Clock.System.now().toEpochMilliseconds(), TimeZone.currentSystemDefault())
            }
        }
        factory { SkipDueUseCase(get<RepeatRuleRepository>()) }
        factory { UndoSkipUseCase(get<RepeatRuleRepository>()) }
        factory { MarkDueLoggedUseCase(get<RepeatRuleRepository>()) }
        factory { StopRepeatUseCase(get<RepeatRuleRepository>()) }
        factory { DeleteWithUndo(get<FinanceRecordRepository>(), get<RepeatRuleRepository>()) }
        factory { DeleteRecordUseCase(get<FinanceRecordRepository>(), get<RepeatRuleRepository>()) }
        factory {
            LoggingViewModel(
                observeTagOptions = get(),
                logExpense = get(),
                updateExpense = get(),
                loadExpenseForEdit = get(),
                taxSettings = get(),
            )
        }
    }
