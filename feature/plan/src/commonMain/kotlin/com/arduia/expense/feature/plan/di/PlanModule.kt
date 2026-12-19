package com.arduia.expense.feature.plan.di

import com.arduia.expense.data.PlanGroupRepository
import com.arduia.expense.data.PlanItemRepository
import com.arduia.expense.data.SettlementRepository
import com.arduia.expense.feature.plan.GroupUseCases
import com.arduia.expense.data.PlanRepository
import com.arduia.expense.feature.plan.PlanItemUseCases
import com.arduia.expense.feature.plan.PlanUseCases
import com.arduia.expense.feature.plan.TripBudgetUseCases
import kotlinx.datetime.Clock
import org.koin.dsl.module

val planModule =
    module {
        factory {
            PlanUseCases(get<PlanRepository>(), newId = { "plan-${Clock.System.now().toEpochMilliseconds()}-${(0..9999).random()}" })
        }
        factory {
            PlanItemUseCases(get<PlanRepository>(), get<PlanItemRepository>(), newId = { "item-${Clock.System.now().toEpochMilliseconds()}-${(0..9999).random()}" })
        }
        factory { TripBudgetUseCases(get<PlanRepository>()) }
        factory {
            val ids = { "grp-${Clock.System.now().toEpochMilliseconds()}-${(0..9999).random()}" }
            GroupUseCases(get<PlanRepository>(), get<PlanGroupRepository>(), get<SettlementRepository>(), get<PlanUseCases>(), ids, now = { Clock.System.now().toEpochMilliseconds() })
        }
    }
