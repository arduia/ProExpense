package com.arduia.expense.feature.loan.di

import com.arduia.expense.data.ConnectRepository
import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.FriendRepository
import com.arduia.expense.data.LoanRepository
import com.arduia.expense.data.PersonAliasRepository
import com.arduia.expense.data.SettlementRepository
import com.arduia.expense.data.SharedCostRepository
import com.arduia.expense.feature.loan.AggregateLoansUseCase
import com.arduia.expense.feature.loan.AnswerSamePersonUseCase
import com.arduia.expense.feature.loan.CheckLoanConflictUseCase
import com.arduia.expense.feature.loan.CreateLoanUseCase
import com.arduia.expense.feature.loan.DeleteLoanUseCase
import com.arduia.expense.feature.loan.ObservePeopleUseCase
import com.arduia.expense.feature.loan.RecordSettlementUseCase
import com.arduia.expense.feature.loan.SettleLoanUseCase
import com.arduia.expense.feature.loan.UpdateLoanUseCase
import kotlinx.datetime.Clock
import org.koin.dsl.module

val loanModule =
    module {
        factory { AggregateLoansUseCase() }
        factory {
            CreateLoanUseCase(get<LoanRepository>(), nowEpochMillis = { Clock.System.now().toEpochMilliseconds() })
        }
        factory { UpdateLoanUseCase(get<LoanRepository>()) }
        factory { DeleteLoanUseCase(get<LoanRepository>(), get<FinanceRecordRepository>()) }
        factory { SettleLoanUseCase(get<LoanRepository>()) }
        factory { CheckLoanConflictUseCase(get<LoanRepository>()) }
        factory {
            ObservePeopleUseCase(
                splits = get<SharedCostRepository>().observeAllIncludingArchived(),
                loans = get<LoanRepository>().observeAll(),
                settlements = get<SettlementRepository>().observeAll(),
                aliases = get<PersonAliasRepository>().observeAll(),
                friends = get<FriendRepository>().observeAll(),
                links = get<ConnectRepository>().observe(),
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
