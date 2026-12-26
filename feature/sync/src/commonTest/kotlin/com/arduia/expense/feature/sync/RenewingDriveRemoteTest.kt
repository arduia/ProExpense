package com.arduia.expense.feature.sync

import com.arduia.expense.data.Result
import com.arduia.expense.data.SyncFailureKind
import com.arduia.expense.feature.sync.profile.DriveAccessResult
import com.arduia.expense.feature.sync.profile.FakeAccess
import com.arduia.expense.feature.sync.profile.FakeAccounts
import com.arduia.expense.feature.sync.profile.FakeFolder
import com.arduia.expense.feature.sync.profile.StoredGoogleAccount
import com.arduia.expense.feature.sync.profile.driveConnection
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** REQ-SYNC-2 R6, R7: the permission comes from Google at each run, and is renewed once without a window. */
@OptIn(ExperimentalCoroutinesApi::class)
class RenewingDriveRemoteTest {
    private val access = FakeAccess()
    private val accounts = FakeAccounts(StoredGoogleAccount("maya@example.com", "1001", copyOn = false, recordsOn = true))
    private val folder = FakeFolder()
    private val opened = mutableListOf<String>()
    private val status = FakeStatus()

    private fun test(block: suspend TestScope.() -> Unit) = runTest(UnconfinedTestDispatcher()) { block() }

    private fun TestScope.engine(): SyncEngine {
        val connection = backgroundScope.driveConnection(access, accounts)
        val remote = {
            RenewingDriveRemote(connection) { token ->
                opened += token
                folder
            }
        }
        return SyncEngine(remote, FakeData(), status, connection::recordsOn, FakeConnectivity()) { 1L }
    }

    // C4: nothing is remembered between two syncs, so the age of the sign-in does not matter.
    @Test
    fun everySync_usesTheTokenGoogleGivesNow_withoutAWindow() =
        test {
            access.grants += listOf(DriveAccessResult.Granted("morning"), DriveAccessResult.Granted("evening"))
            val engine = engine()
            assertIs<SyncOutcome.Done>(engine.sync())
            assertIs<SyncOutcome.Done>(engine.sync())
            assertEquals(listOf("morning", "evening"), opened)
            assertFalse(access.asked.any { it })
        }

    // C5
    @Test
    fun rejectedToken_isRenewedOnce_andTheSyncCompletes() =
        listOf(DriveSignInExpiredException(), DriveApiException(403)).forEach { rejection ->
            opened.clear()
            access.discarded.clear()
            test {
                access.grants += listOf(DriveAccessResult.Granted("old"), DriveAccessResult.Granted("new"))
                folder.listErrors += rejection
                assertIs<SyncOutcome.Done>(engine().sync())
                assertEquals(listOf("old", "new"), opened)
                assertEquals(listOf("old"), access.discarded)
                assertFalse(access.asked.any { it })
            }
        }

    // C6
    @Test
    fun renewedTokenRejectedToo_endsTheSync_asADriveProblem() =
        test {
            folder.listErrors += listOf(DriveSignInExpiredException(), DriveSignInExpiredException())
            assertEquals(SyncOutcome.Failed(SyncFailureKind.DRIVE_ERROR), engine().sync())
            assertEquals(2, access.asked.size)
        }

    // C7
    @Test
    fun accessTakenBack_isAccessNeeded_withoutAWindow() =
        test {
            access.standing = DriveAccessResult.NotGiven
            assertEquals(SyncOutcome.Failed(SyncFailureKind.ACCESS_NEEDED), engine().sync())
            assertEquals(listOf(false), access.asked)
            assertTrue(opened.isEmpty())
        }

    @Test
    fun googleNotReached_andGoogleRefusing_areToldApart() =
        test {
            val engine = engine()
            access.standing = DriveAccessResult.Offline
            assertEquals(SyncOutcome.Failed(SyncFailureKind.OFFLINE), engine.sync())
            access.standing = DriveAccessResult.Failed
            assertEquals(SyncOutcome.Failed(SyncFailureKind.DRIVE_ERROR), engine.sync())
        }

    @Test
    fun rejectionDuringTheUpload_repeatsOnlyThatFile() =
        test {
            val connection = backgroundScope.driveConnection(access, accounts)
            val remote = RenewingDriveRemote(connection) { folder }
            assertIs<Result.Success<*>>(remote.listFiles())
            var rejections = 1
            folder.beforeUpload = { if (rejections-- > 0) DriveSignInExpiredException() else null }
            assertIs<Result.Success<*>>(remote.upload("expenses.csv", null, byteArrayOf(1)))
            assertEquals(listOf("expenses.csv"), folder.uploads)
        }
}
