package com.arduia.expense.feature.sync.di

import com.arduia.expense.feature.sync.AutoSyncCoordinator
import com.arduia.expense.feature.sync.ConnectDriveAccountUseCase
import com.arduia.expense.feature.sync.DisconnectDriveAccountUseCase
import com.arduia.expense.feature.sync.SyncController
import com.arduia.expense.feature.sync.SyncEngine
import com.arduia.expense.shared.currentEpochMillis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.dsl.module

/** [com.arduia.expense.feature.sync.DriveAuthManager] and [com.arduia.expense.feature.sync.DriveRemoteDataSource]
 * bindings live in the androidMain-only `syncPlatformModule` (Credential Manager/Ktor are Android-only). */
val syncModule =
    module {
        factory { ConnectDriveAccountUseCase(get(), get()) }
        factory { DisconnectDriveAccountUseCase(get(), get()) }
        single {
            SyncController(
                scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
                account = get(),
                status = get(),
                engine = get(),
                connectDrive = get(),
                disconnectDrive = get(),
                autoControl = get(),
                connectivity = get(),
            )
        }
        single {
            AutoSyncCoordinator(
                scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
                data = get(),
                status = get(),
                account = get(),
                engine = get(),
                control = get(),
                connectivity = get(),
                now = { currentEpochMillis() },
            )
        }
        single { SyncEngine(get(), get(), get(), get(), get()) { currentEpochMillis() } }
    }
