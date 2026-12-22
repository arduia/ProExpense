package com.arduia.expense.feature.plan.di

import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.PlanGroupRepository
import com.arduia.expense.data.PlanItemRepository
import com.arduia.expense.data.PlanRepository
import com.arduia.expense.feature.plan.ConfirmItemBought
import com.arduia.expense.feature.plan.GroupObserver
import com.arduia.expense.feature.plan.GroupUseCases
import com.arduia.expense.feature.plan.ObservePlanDetail
import com.arduia.expense.feature.plan.PlanItemUseCases
import com.arduia.expense.feature.plan.PlanUseCases
import com.arduia.expense.feature.plan.TripBudgetUseCases
import kotlinx.datetime.Clock
import org.koin.dsl.module

private fun idFor(prefix: String): () -> String =
    {
        "$prefix-${Clock.System.now().toEpochMilliseconds()}-${(0..9999).random()}"
    }

private fun nowMillis(): Long = Clock.System.now().toEpochMilliseconds()

val planModule =
    module {
        factory { PlanUseCases(get<PlanRepository>(), newId = idFor("plan")) }
        factory { PlanItemUseCases(get<PlanRepository>(), get<PlanItemRepository>(), newId = idFor("item")) }
        factory {
            ConfirmItemBought(
                get<PlanRepository>(),
                get<PlanItemRepository>(),
                newRecordId = idFor("rec"),
                now = ::nowMillis,
            )
        }
        factory { TripBudgetUseCases(get<PlanRepository>()) }
        factory {
            ObservePlanDetail(
                get<PlanRepository>(),
                get<FinanceRecordRepository>(),
                get<PlanItemRepository>(),
                get<PlanGroupRepository>(),
            )
        }
        factory { GroupObserver(get<PlanGroupRepository>()) }
        factory {
            GroupUseCases(
                get<PlanRepository>(),
                get<PlanGroupRepository>(),
                get<PlanUseCases>(),
                idFor("grp"),
                now = ::nowMillis,
            )
        }
    }
