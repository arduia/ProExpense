package com.arduia.expense.feature.logging.di

import com.arduia.expense.feature.logging.capture.android.AiModelManager
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/** Android-only bindings of the logging feature: the On-device AI model (REQ-PRD-1 R25). */
val loggingPlatformModule =
    module {
        single { AiModelManager(androidContext()) }
    }
