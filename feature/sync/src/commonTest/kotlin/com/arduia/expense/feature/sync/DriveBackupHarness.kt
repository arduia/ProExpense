package com.arduia.expense.feature.sync

import com.arduia.expense.feature.sync.profile.FakeAccess
import com.arduia.expense.feature.sync.profile.FakeAccounts
import com.arduia.expense.feature.sync.profile.FakeFolder
import com.arduia.expense.feature.sync.profile.FakePhone
import com.arduia.expense.feature.sync.profile.GoogleProfileController
import com.arduia.expense.feature.sync.profile.GoogleServices
import com.arduia.expense.feature.sync.profile.LocalProfile
import com.arduia.expense.feature.sync.profile.MarkingCipher
import com.arduia.expense.feature.sync.profile.StoredGoogleAccount
import com.arduia.expense.feature.sync.profile.driveConnection
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

/** This phone, signed in and with one entry to send, and another phone of the same account. */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class DriveBackupHarness {
    internal val access = FakeAccess()
    internal val accounts = FakeAccounts()
    internal val drive = FakeDrive()
    internal val rows = FakeRows().apply { add("2026-12", "lunch") }
    internal val keys = FakeLocalKeys()
    internal val parts = fakeParts(rows, local = keys)
    internal val status = FakeStatus()
    internal val connectivity = FakeConnectivity()
    internal val online = MutableStateFlow(true)
    internal val phone = FakePhone(name = "Maya", setUp = true)
    internal val account =
        StoredGoogleAccount("maya@example.com", "1001", copyOn = false, recordsOn = true, checked = true)
    internal lateinit var engine: SyncEngine
    internal lateinit var connection: DriveConnection
    internal lateinit var profile: GoogleProfileController
    internal lateinit var records: RecordSync
    internal lateinit var remote: () -> DriveRemoteDataSource

    internal fun test(block: suspend TestScope.() -> Unit) = runTest(UnconfinedTestDispatcher()) { block() }

    internal fun TestScope.backup(stored: StoredGoogleAccount? = account): DriveBackup {
        accounts.stored = stored
        connection = backgroundScope.driveConnection(access, accounts, online, phone)
        profile =
            GoogleProfileController(
                backgroundScope,
                connection,
                GoogleServices({ FakeFolder() }, { null }, MarkingCipher),
                LocalProfile(phone, phone),
            )
        remote = { RenewingDriveRemote(connection) { drive } }
        engine = SyncEngine(remote, parts, status, connection.recordsSwitch, connectivity) { 42L }
        records = RecordSync(engine, status, CountingControl(), parts, MutableStateFlow(0))
        val controller = GoogleDriveController(backgroundScope, connection, profile, records, connectivity)
        return DriveBackup(backgroundScope, controller, connection, records, remote)
    }

    internal inner class OtherPhone(
        id: String = "phone-b",
    ) {
        val rows = FakeRows(id).apply { add("2026-11", "rent") }
        val keys = FakeLocalKeys()
        val status = FakeStatus()
        var isOn = true
        private val switch =
            object : RecordsSwitch {
                override suspend fun isOn() = this@OtherPhone.isOn

                override suspend fun turnOff() {
                    this@OtherPhone.isOn = false
                }
            }
        val engine =
            SyncEngine(
                { drive },
                fakeParts(rows, local = keys, cipher = FakeCipher(id.hashCode())),
                status,
                switch,
                FakeConnectivity(),
            ) { 1L }
    }
}
