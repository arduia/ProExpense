package com.arduia.expense.feature.sync.di

import com.arduia.expense.data.CloudRecords
import com.arduia.expense.feature.sync.AutoSyncCoordinator
import com.arduia.expense.feature.sync.DriveConnection
import com.arduia.expense.feature.sync.DrivePin
import com.arduia.expense.feature.sync.DrivePinController
import com.arduia.expense.feature.sync.GoogleDriveController
import com.arduia.expense.feature.sync.LegacyDriveImport
import com.arduia.expense.feature.sync.RecordSync
import com.arduia.expense.feature.sync.RenewingDriveRemote
import com.arduia.expense.feature.sync.SyncEngine
import com.arduia.expense.feature.sync.SyncKeyStore
import com.arduia.expense.feature.sync.SyncParts
import com.arduia.expense.shared.currentEpochMillis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.dsl.module

/** [DriveConnection] and Google itself are bound in the androidMain-only `syncPlatformModule`. */
val syncModule =
    module {
        single { SyncKeyStore(local = get(), cipher = get(), accountId = { get<DriveConnection>().account?.id }) }
        single { SyncParts(rows = get(), keys = get(), cipher = get(), legacy = LegacyDriveImport(data = get())) }
        single {
            SyncEngine(
                remote = { RenewingDriveRemote(connection = get(), folder = get()) },
                parts = get(),
                status = get(),
                isOn = get<DriveConnection>()::recordsOn,
                connectivity = get(),
                now = { currentEpochMillis() },
            )
        }
        single {
            AutoSyncCoordinator(
                scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
                rows = get(),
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
                records = RecordSync(engine = get(), status = get(), auto = get(), parts = get()),
                connectivity = get(),
            )
        }
        single {
            val drive = get<GoogleDriveController>()
            DrivePinController(
                scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
                pins =
                    DrivePin(
                        remote = { RenewingDriveRemote(connection = get(), folder = get()) },
                        parts = get(),
                        tryStore = get(),
                        connectivity = get(),
                        now = { currentEpochMillis() },
                    ),
                keys = get(),
                onOpen = drive::syncNow,
            )
        }
        single<CloudRecords> { get<GoogleDriveController>() }
    }
