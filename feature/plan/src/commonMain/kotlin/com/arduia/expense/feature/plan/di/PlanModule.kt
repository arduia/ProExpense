package com.arduia.expense.feature.plan.di

import com.arduia.expense.data.PlanRepository
import com.arduia.expense.feature.plan.PlanUseCases
import kotlinx.datetime.Clock
import org.koin.dsl.module

val planModule =
    module {
        factory {
            PlanUseCases(get<PlanRepository>(), newId = { "plan-${Clock.System.now().toEpochMilliseconds()}-${(0..9999).random()}" })
        }
    }
