package com.arduia.expense.feature.plan.di

import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.PlanGroupRepository
import com.arduia.expense.data.PlanItemRepository
import com.arduia.expense.data.PlanRepository
import com.arduia.expense.data.SettlementRepository
import com.arduia.expense.data.SharedCostRepository
import com.arduia.expense.feature.plan.GroupExpenseUseCases
import com.arduia.expense.feature.plan.GroupObserver
import com.arduia.expense.feature.plan.GroupUseCases
import com.arduia.expense.feature.plan.PlanItemUseCases
import com.arduia.expense.feature.plan.PlanUseCases
import com.arduia.expense.feature.plan.TripBudgetUseCases
import kotlinx.datetime.Clock
import org.koin.dsl.module

private fun idFor(prefix: String): () -> String = { "$prefix-${Clock.System.now().toEpochMilliseconds()}-${(0..9999).random()}" }

private fun nowMillis(): Long = Clock.System.now().toEpochMilliseconds()

val planModule =
    module {
        factory { PlanUseCases(get<PlanRepository>(), newId = idFor("plan")) }
        factory { PlanItemUseCases(get<PlanRepository>(), get<PlanItemRepository>(), newId = idFor("item")) }
        factory { TripBudgetUseCases(get<PlanRepository>()) }
        factory { GroupObserver(get<PlanGroupRepository>(), get<SharedCostRepository>()) }
        factory {
            val records = get<FinanceRecordRepository>()
            GroupExpenseUseCases(
                get<PlanRepository>(),
                get<SharedCostRepository>(),
                now = ::nowMillis,
                saveRecord = { records.upsert(it) },
            )
        }
        factory {
            GroupUseCases(
                get<PlanRepository>(),
                get<PlanGroupRepository>(),
                get<SettlementRepository>(),
                get<PlanUseCases>(),
                idFor("grp"),
                now = ::nowMillis,
            )
        }
    }
