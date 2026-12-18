package com.arduia.expense.feature.debt.di

import com.arduia.expense.data.DebtRepository
import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.FriendRepository
import com.arduia.expense.data.PersonAliasRepository
import com.arduia.expense.data.SettlementRepository
import com.arduia.expense.data.SharedCostRepository
import com.arduia.expense.feature.debt.AggregateDebtsUseCase
import com.arduia.expense.feature.debt.AnswerSamePersonUseCase
import com.arduia.expense.feature.debt.CheckDebtConflictUseCase
import com.arduia.expense.feature.debt.CreateDebtUseCase
import com.arduia.expense.feature.debt.DeleteDebtUseCase
import com.arduia.expense.feature.debt.ObservePeopleUseCase
import com.arduia.expense.feature.debt.RecordSettlementUseCase
import com.arduia.expense.feature.debt.SettleDebtUseCase
import com.arduia.expense.feature.debt.UpdateDebtUseCase
import kotlinx.datetime.Clock
import org.koin.dsl.module

val debtModule =
    module {
        factory { AggregateDebtsUseCase() }
        factory {
            CreateDebtUseCase(get<DebtRepository>(), nowEpochMillis = { Clock.System.now().toEpochMilliseconds() })
        }
        factory { UpdateDebtUseCase(get<DebtRepository>()) }
        factory { DeleteDebtUseCase(get<DebtRepository>(), get<FinanceRecordRepository>()) }
        factory { SettleDebtUseCase(get<DebtRepository>()) }
        factory { CheckDebtConflictUseCase(get<DebtRepository>()) }
        factory {
            ObservePeopleUseCase(
                splits = get<SharedCostRepository>().observeAllIncludingArchived(),
                debts = get<DebtRepository>().observeAll(),
                settlements = get<SettlementRepository>().observeAll(),
                aliases = get<PersonAliasRepository>().observeAll(),
                friends = get<FriendRepository>().observeAll(),
            )
        }
        factory {
            RecordSettlementUseCase(
                get<SettlementRepository>(),
                nowEpochMillis = { Clock.System.now().toEpochMilliseconds() },
            )
        }
        factory { AnswerSamePersonUseCase(get<PersonAliasRepository>()) }
    }
