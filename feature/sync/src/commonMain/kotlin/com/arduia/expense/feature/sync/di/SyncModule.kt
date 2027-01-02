package com.arduia.expense.feature.sync.di

import com.arduia.expense.data.AccountCloud
import com.arduia.expense.data.AccountCopies
import com.arduia.expense.data.CloudBackup
import com.arduia.expense.data.CloudBackupFiles
import com.arduia.expense.data.CloudClearing
import com.arduia.expense.data.CloudRecords
import com.arduia.expense.data.DuplicateCheckRepository
import com.arduia.expense.feature.sync.AccountGate
import com.arduia.expense.feature.sync.AutoSyncCoordinator
import com.arduia.expense.feature.sync.DriveAccount
import com.arduia.expense.feature.sync.DriveAccountCloud
import com.arduia.expense.feature.sync.DriveBackup
import com.arduia.expense.feature.sync.DriveBackupFiles
import com.arduia.expense.feature.sync.DriveClearing
import com.arduia.expense.feature.sync.DriveConnection
import com.arduia.expense.feature.sync.DrivePin
import com.arduia.expense.feature.sync.DrivePinController
import com.arduia.expense.feature.sync.DuplicateController
import com.arduia.expense.feature.sync.GoogleDriveController
import com.arduia.expense.feature.sync.LegacyDriveImport
import com.arduia.expense.feature.sync.LocalAccount
import com.arduia.expense.feature.sync.RecordSync
import com.arduia.expense.feature.sync.RenewingDriveRemote
import com.arduia.expense.feature.sync.SyncEngine
import com.arduia.expense.feature.sync.SyncKeyStore
import com.arduia.expense.feature.sync.SyncParts
import com.arduia.expense.shared.currentEpochMillis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.map
import org.koin.dsl.bind
import org.koin.dsl.module

/** [DriveConnection] and Google itself are bound in the androidMain-only `syncPlatformModule`. */
val syncModule =
    module {
        single {
            SyncKeyStore(
                local = get(),
                cipher = get(),
                onForgotten = { get<AccountCopies>().markUnsaved() },
                accountId = { get<DriveConnection>().account?.id },
            )
        }
        single {
            DriveAccount(
                connection = get(),
                parts = get(),
                local = LocalAccount(get(), get(), get(), get()),
                profileCipher = get(),
                remote = { RenewingDriveRemote(connection = get(), folder = get()) },
            )
        } bind AccountGate::class
        single<AccountCloud>(createdAtStart = true) {
            DriveAccountCloud(
                scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
                account = get(),
                controller = get(),
                connection = get(),
                accounts = get(),
                status = get(),
            )
        }
        single {
            SyncParts(
                rows = get(),
                keys = get(),
                cipher = get(),
                legacy = LegacyDriveImport(data = get()),
                phoneName = get(),
            )
        }
        single {
            SyncEngine(
                remote = { RenewingDriveRemote(connection = get(), folder = get()) },
                parts = get(),
                status = get(),
                records = get<DriveConnection>().recordsSwitch,
                connectivity = get(),
                account = get(),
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
            RecordSync(
                engine = get(),
                status = get(),
                auto = get(),
                parts = get(),
                toCheck = get<DuplicateCheckRepository>().observePairs().map { it.size },
            )
        }
        single {
            GoogleDriveController(
                scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
                connection = get(),
                profile = get(),
                records = get(),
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
                onOpen = drive::pinEntered,
            )
        }
        single {
            DuplicateController(
                scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
                duplicates = get(),
                categories = get(),
            )
        }
        single<CloudRecords> { get<GoogleDriveController>() }
        single {
            DriveBackup(
                scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
                controller = get(),
                connection = get(),
                records = get(),
                remote = { RenewingDriveRemote(connection = get(), folder = get()) },
            )
        } bind CloudBackup::class
        single<CloudBackupFiles> {
            DriveBackupFiles(
                scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
                backup = get(),
                connection = get(),
                remote = { RenewingDriveRemote(connection = get(), folder = get()) },
            )
        }
        single<CloudClearing> {
            DriveClearing(
                scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
                backup = get(),
                connection = get(),
                profile = get(),
                records = get(),
                remote = { RenewingDriveRemote(connection = get(), folder = get()) },
            )
        }
    }
