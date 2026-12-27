package com.arduia.expense.feature.sync.di

import com.arduia.expense.data.CloudRecords
import com.arduia.expense.feature.sync.AutoSyncCoordinator
import com.arduia.expense.feature.sync.DriveConnection
import com.arduia.expense.feature.sync.GoogleDriveController
import com.arduia.expense.feature.sync.RecordSync
import com.arduia.expense.feature.sync.RenewingDriveRemote
import com.arduia.expense.feature.sync.SyncEngine
import com.arduia.expense.shared.currentEpochMillis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.dsl.module

/** [DriveConnection] and Google itself are bound in the androidMain-only `syncPlatformModule`. */
val syncModule =
    module {
        single {
            SyncEngine(
                remote = { RenewingDriveRemote(connection = get(), folder = get()) },
                data = get(),
                status = get(),
                isOn = get<DriveConnection>()::recordsOn,
                connectivity = get(),
                now = { currentEpochMillis() },
            )
        }
        single {
            AutoSyncCoordinator(
                scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
                data = get(),
                status = get(),
                isOn = get<DriveConnection>()::recordsOn,
                engine = get(),
                control = get(),
                connectivity = get(),
                now = { currentEpochMillis() },
            )
        }
        single {
            GoogleDriveController(
                scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
                connection = get(),
                profile = get(),
                records = RecordSync(engine = get(), status = get(), auto = get()),
                connectivity = get(),
            )
        }
        single<CloudRecords> { get<GoogleDriveController>() }
    }
