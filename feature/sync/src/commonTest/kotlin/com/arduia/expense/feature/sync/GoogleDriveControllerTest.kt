package com.arduia.expense.feature.sync

import com.arduia.expense.data.GoogleSignInProblem
import com.arduia.expense.data.SyncFailureKind
import com.arduia.expense.feature.sync.profile.DriveAccessResult
import com.arduia.expense.feature.sync.profile.FakeAccess
import com.arduia.expense.feature.sync.profile.FakeAccounts
import com.arduia.expense.feature.sync.profile.FakeFolder
import com.arduia.expense.feature.sync.profile.FakePhone
import com.arduia.expense.feature.sync.profile.GoogleProfileController
import com.arduia.expense.feature.sync.profile.GoogleServices
import com.arduia.expense.feature.sync.profile.IdentityResult
import com.arduia.expense.feature.sync.profile.LocalProfile
import com.arduia.expense.feature.sync.profile.MarkingCipher
import com.arduia.expense.feature.sync.profile.PROFILE_COPY_FILE
import com.arduia.expense.feature.sync.profile.StoredGoogleAccount
import com.arduia.expense.feature.sync.profile.driveConnection
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** REQ-SYNC-2: the Google Drive screen's states and every step between them (TD-SYNC-3, state matrix T1–T8). */
@OptIn(ExperimentalCoroutinesApi::class)
class GoogleDriveControllerTest {
    private val access = FakeAccess()
    private val accounts = FakeAccounts()
    private val profileFolder = FakeFolder()
    private val drive = FakeDrive()
    private val rows = FakeRows().apply { add("2026-12", "lunch") }
    private val keys = FakeLocalKeys()
    private val toCheck = MutableStateFlow(0)
    private val parts = fakeParts(rows, local = keys)
    private val status = FakeStatus()
    private val auto = CountingControl()
    private val connectivity = FakeConnectivity()
    private val online = MutableStateFlow(true)
    private val phone = FakePhone(name = "Maya", setUp = true)
    private val seen = mutableListOf<GoogleDriveUiState>()
    private val declined = mutableListOf<DriveDeclined>()

    private val account = StoredGoogleAccount("maya@example.com", "1001", copyOn = true)
    private val bothOn = account.copy(recordsOn = true, checked = true)
    private val signedIn get() = seen.filterIsInstance<GoogleDriveUiState.SignedIn>()
    private val recordLines get() = signedIn.map { it.records.line }.inOrder()
    private val profileLines get() = signedIn.map { it.profile.line }.inOrder()

    private fun <T> List<T>.inOrder(): List<T> = filterIndexed { index, item -> index == 0 || item != this[index - 1] }

    init {
        access.answersLater = true
    }

    private fun test(block: suspend TestScope.() -> Unit) = runTest(UnconfinedTestDispatcher()) { block() }

    private fun TestScope.controller(access: FakeAccess = this@GoogleDriveControllerTest.access): GoogleDriveController {
        val scope = backgroundScope
        val connection = scope.driveConnection(access, accounts, online, phone)
        val profile =
            GoogleProfileController(
                scope,
                connection,
                GoogleServices({ profileFolder }, { null }, MarkingCipher),
                LocalProfile(phone, phone),
            )
        val remote = { RenewingDriveRemote(connection) { drive } }
        val engine = SyncEngine(remote, parts, status, connection.recordsSwitch, connectivity) { 42L }
        val controller = GoogleDriveController(scope, connection, profile, RecordSync(engine, status, auto, parts, toCheck), connectivity)
        scope.launch { controller.state.toList(seen) }
        scope.launch { controller.declined.toList(declined) }
        return controller
    }

    /** Google takes a moment to answer; without it the states in between would not exist. */
    private fun TestScope.settle() {
        testScheduler.advanceTimeBy(100)
        testScheduler.runCurrent()
    }

    private val GoogleDriveController.now get() = assertIs<GoogleDriveUiState.SignedIn>(state.value)

    // T1 / C17
    @Test
    fun opening_isLoading_thenTheRealState() =
        test {
            accounts.stored = bothOn
            accounts.readGate = CompletableDeferred()
            controller()
            accounts.readGate?.complete(Unit)
            assertEquals(GoogleDriveUiState.Loading, seen.first())
            assertEquals(2, seen.size)
            assertTrue(signedIn.single().profile.on && signedIn.single().records.on)
        }

    // REQ-SYNC-3 R17
    @Test
    fun whatIsLeftToCheck_isShownOnlyWhileSignedIn() =
        test {
            toCheck.value = 2
            val controller = controller()
            assertIs<GoogleDriveUiState.SignedOut>(controller.state.value)
            assertEquals(0, toCheck.subscriptionCount.value)
            controller.signIn(keepProfile = false, keepRecords = true)
            settle()
            assertEquals(2, controller.now.toCheck)
            toCheck.value = 0
            assertEquals(0, controller.now.toCheck)
        }

    // C12
    @Test
    fun withoutGoogle_isUnavailable() =
        test { assertEquals(GoogleDriveUiState.Unavailable, controller(FakeAccess(available = false)).state.value) }

    // T2 / C3
    @Test
    fun signInWithBoth_isOneSignIn_oneWindow_andNeverBothOff() =
        test {
            access.askGate = CompletableDeferred()
            profileFolder.listGate = CompletableDeferred()
            drive.listGate = CompletableDeferred()
            val controller = controller()
            controller.signIn(keepProfile = true, keepRecords = true)
            settle()
            assertTrue(controller.now.isAsking)
            assertFalse(controller.now.hasRecordSettings)
            access.askGate?.complete(Unit)
            settle()
            assertEquals(DriveLine.WORKING, controller.now.records.line)
            profileFolder.listGate?.complete(Unit)
            assertEquals(DriveLine.DONE, controller.now.profile.line)
            assertEquals(DriveLine.WORKING, controller.now.records.line)
            drive.listGate?.complete(Unit)

            assertEquals(listOf(DriveLine.ASKING, DriveLine.WORKING, DriveLine.DONE), recordLines)
            assertEquals(listOf(DriveLine.ASKING, DriveLine.WORKING, DriveLine.DONE), profileLines)
            assertTrue(signedIn.all { it.profile.on && it.records.on })
            assertEquals(1, access.identifyCalls)
            assertEquals(1, access.asked.count { it })
            assertTrue(drive.uploads.isNotEmpty())
            assertEquals(listOf(PROFILE_COPY_FILE), profileFolder.uploads)
        }

    @Test
    fun signInWithOneChoice_sendsOnlyThat() =
        test {
            val controller = controller()
            controller.signIn(keepProfile = false, keepRecords = true)
            settle()
            assertFalse(controller.now.profile.on)
            assertTrue(controller.now.records.on)
            assertEquals(0, profileFolder.requests)
            assertEquals("Maya", phone.name)
        }

    @Test
    fun nothingChosen_neverOpensGoogle() =
        test {
            controller().signIn(keepProfile = false, keepRecords = false)
            settle()
            assertEquals(0, access.identifyCalls)
        }

    // T2
    @Test
    fun signInThatStops_isSignedOutWithItsReason() =
        test {
            access.identity = IdentityResult.Stopped(GoogleSignInProblem.CLOSED)
            controller().signIn(keepProfile = true, keepRecords = true)
            settle()
            val expected =
                listOf(
                    GoogleDriveUiState.SignedOut(),
                    GoogleDriveUiState.SignedOut(signingIn = true),
                    GoogleDriveUiState.SignedOut(problem = GoogleSignInProblem.CLOSED),
                )
            assertEquals(expected, seen.filterIsInstance<GoogleDriveUiState.SignedOut>())
        }

    @Test
    fun accessDeclinedAtSignIn_staysSignedIn_withBothOff_andTellsOnce() =
        test {
            access.standing = DriveAccessResult.NotGiven
            val controller = controller()
            controller.signIn(keepProfile = true, keepRecords = true)
            settle()
            assertFalse(controller.now.isOn)
            assertFalse(controller.now.accessNeeded)
            assertEquals(listOf(DriveDeclined.BOTH), declined)
            assertEquals("maya@example.com", accounts.stored?.email)
            assertTrue(drive.uploads.isEmpty() && profileFolder.uploads.isEmpty())
        }

    // T3 / C2
    @Test
    fun recordsOn_startsTheFirstSync_withoutASignIn_andWithoutTouchingTheProfile() =
        test {
            accounts.stored = bothOn.copy(recordsOn = false)
            val controller = controller()
            controller.setRecords(true)
            settle()
            assertEquals(listOf(DriveLine.NONE, DriveLine.ASKING, DriveLine.WORKING, DriveLine.DONE), recordLines)
            assertEquals(listOf(DriveLine.DONE), profileLines)
            assertEquals(0, access.identifyCalls)
            assertEquals(42L, controller.now.lastSync?.atEpochMillis)
            assertTrue(accounts.stored!!.recordsOn)
        }

    // T3 / C8
    @Test
    fun recordsDeclined_goesBackToOff_andTheProfileIsUntouched() =
        test {
            accounts.stored = bothOn.copy(recordsOn = false)
            access.standing = DriveAccessResult.NotGiven
            val controller = controller()
            controller.setRecords(true)
            settle()
            assertEquals(listOf(DriveLine.NONE, DriveLine.ASKING, DriveLine.NONE), recordLines)
            assertEquals(listOf(DriveLine.DONE), profileLines)
            assertTrue(signedIn.none { it.accessNeeded })
            assertFalse(controller.now.records.on)
            assertEquals(listOf(DriveDeclined.RECORDS), declined)
            assertNull(status.failure)
        }

    @Test
    fun profileDeclined_goesBackToOff_andTheRecordsAreUntouched() =
        test {
            accounts.stored = bothOn.copy(copyOn = false)
            status.recordSuccess(3, 2, 1L)
            access.standing = DriveAccessResult.NotGiven
            controller().setProfile(true)
            settle()
            assertEquals(listOf(DriveLine.NONE, DriveLine.ASKING, DriveLine.NONE), profileLines)
            assertEquals(listOf(DriveLine.DONE), recordLines)
            assertEquals(listOf(DriveDeclined.PROFILE), declined)
        }

    @Test
    fun profileOn_checksDrive_andNeverSaysAProblemFirst() =
        test {
            accounts.stored = bothOn.copy(copyOn = false, checked = false)
            status.recordSuccess(3, 2, 1L)
            controller().setProfile(true)
            settle()
            assertEquals(listOf(DriveLine.NONE, DriveLine.ASKING, DriveLine.WORKING, DriveLine.DONE), profileLines)
            assertEquals(listOf(DriveLine.DONE), recordLines)
        }

    @Test
    fun noConnectionWhenTurningOn_keepsTheChoice() =
        test {
            accounts.stored = bothOn.copy(recordsOn = false)
            online.value = false
            val controller = controller()
            controller.setRecords(true)
            settle()
            assertEquals(DriveItem(true, DriveLine.NO_CONNECTION), controller.now.records)
            assertTrue(declined.isEmpty())
        }

    // T4
    @Test
    fun syncNow_coversBoth_andKeepsTheLastResultWhileWorking() =
        test {
            accounts.stored = bothOn
            status.recordSuccess(3, 2, 1L)
            val controller = controller()
            controller.syncNow()
            settle()
            assertEquals(listOf(DriveLine.DONE, DriveLine.WORKING, DriveLine.DONE), recordLines)
            assertEquals(listOf(DriveLine.DONE, DriveLine.WORKING, DriveLine.DONE), profileLines)
            assertTrue(signedIn.all { it.lastSync != null })
            assertFalse(access.asked.any { it }, "Sync now opens no window")
        }

    @Test
    fun secondTapWhileWorking_doesNothing() =
        test {
            accounts.stored = bothOn.copy(copyOn = false)
            drive.listGate = CompletableDeferred()
            val controller = controller()
            controller.syncNow()
            settle()
            controller.syncNow()
            settle()
            controller.allowAccess()
            settle()
            assertEquals(1, access.asked.size)
        }

    // T5 / C9
    @Test
    fun recordsOffWhileSyncing_isOffAtOnce_withoutAFailure() =
        test {
            accounts.stored = bothOn
            status.setAuto(true)
            drive.listGate = CompletableDeferred()
            val controller = controller()
            controller.syncNow()
            settle()
            controller.setRecords(false)
            settle()
            assertEquals(DriveLine.WORKING, recordLines[recordLines.size - 2])
            assertEquals(DriveItem(false, DriveLine.NONE), controller.now.records)
            assertFalse(accounts.stored!!.recordsOn)
            assertTrue(status.status.value.autoEnabled, "the choice waits for the records")
            assertEquals(false, auto.applied.last())
            assertNull(status.failure)
            assertTrue(drive.uploads.isEmpty())
            assertTrue(controller.now.profile.on)
        }

    @Test
    fun offWhileGoogleIsAsking_winsOverALateYes() =
        test {
            accounts.stored = bothOn.copy(recordsOn = false)
            access.askGate = CompletableDeferred()
            val controller = controller()
            controller.setRecords(true)
            settle()
            controller.setRecords(false)
            settle()
            access.askGate?.complete(Unit)
            settle()
            assertEquals(listOf(DriveLine.NONE, DriveLine.ASKING, DriveLine.NONE), recordLines)
            assertFalse(accounts.stored!!.recordsOn)
            assertTrue(drive.uploads.isEmpty())
        }

    @Test
    fun offThenOnAgain_endsOn() =
        test {
            accounts.stored = bothOn
            val controller = controller()
            controller.setRecords(false)
            settle()
            controller.setRecords(true)
            settle()
            assertEquals(DriveItem(true, DriveLine.DONE), controller.now.records)
            assertEquals(listOf(false, true), auto.applied)
        }

    // R10
    @Test
    fun aNewConnection_syncsAutomatically_onAnyNetwork() =
        test {
            val controller = controller()
            controller.signIn(keepProfile = true, keepRecords = true)
            settle()
            assertTrue(controller.now.autoEnabled)
            assertFalse(controller.now.wifiOnly)
            assertEquals(listOf(true), auto.applied)
        }

    // R10
    @Test
    fun automaticSyncTurnedOff_staysOff_whenRecordsComeBackOn() =
        test {
            accounts.stored = bothOn
            val controller = controller()
            controller.setAuto(false)
            controller.setRecords(false)
            settle()
            controller.setRecords(true)
            settle()
            assertFalse(controller.now.autoEnabled)
            assertEquals(false, auto.applied.last())
        }

    // T6 / C7
    @Test
    fun accessTakenBack_isSaidWithoutAWindow_andAllowingItSyncs() =
        test {
            accounts.stored = bothOn.copy(copyOn = false)
            access.standing = DriveAccessResult.NotGiven
            val controller = controller()
            controller.syncNow()
            settle()
            assertEquals(DriveLine.ACCESS_NEEDED, controller.now.records.line)
            assertTrue(controller.now.accessNeeded)
            assertFalse(access.asked.any { it })

            access.standing = DriveAccessResult.Granted("token")
            controller.allowAccess()
            settle()
            assertEquals(
                listOf(
                    DriveLine.NOT_YET,
                    DriveLine.WORKING,
                    DriveLine.ACCESS_NEEDED,
                    DriveLine.ASKING,
                    DriveLine.WORKING,
                    DriveLine.DONE,
                ),
                recordLines,
            )
            assertTrue(signedIn.all { it.records.on })
        }

    @Test
    fun allowAccessDeclined_changesNothing() =
        test {
            accounts.stored = bothOn.copy(copyOn = false)
            status.recordFailure(SyncFailureKind.ACCESS_NEEDED, 1L)
            access.standing = DriveAccessResult.NotGiven
            val controller = controller()
            controller.allowAccess()
            settle()
            assertEquals(listOf(DriveLine.ACCESS_NEEDED, DriveLine.ASKING, DriveLine.ACCESS_NEEDED), recordLines)
            assertTrue(signedIn.all { it.accessNeeded && it.records.on })
            assertTrue(declined.isEmpty())
        }

    // T7 / C10
    @Test
    fun remove_stopsBoth_andNeverShowsTheAddressWithEverythingOff() =
        test {
            accounts.stored = bothOn
            status.setAuto(true)
            status.recordSuccess(3, 2, 1L)
            drive.listGate = CompletableDeferred()
            val controller = controller()
            controller.syncNow()
            settle()
            controller.remove()
            settle()
            assertEquals(GoogleDriveUiState.SignedOut(), controller.state.value)
            assertTrue(signedIn.all { it.profile.on && it.records.on && it.lastSync != null })
            assertNull(accounts.stored)
            assertTrue(access.forgotten)
            assertEquals(false, auto.applied.last())
            assertNull(status.status.value.lastSuccessAtEpochMillis)
            assertEquals("Maya", phone.name)
            assertTrue(drive.uploads.isEmpty())
        }

    // T8 / C18
    @Test
    fun offlineSwitch_pausesBoth_andTheStateBeforeComesBack() =
        test {
            accounts.stored = bothOn
            status.recordSuccess(3, 2, 1L)
            val controller = controller()
            connectivity.setOffline(true)
            assertEquals(DriveItem(true, DriveLine.PAUSED), controller.now.records)
            assertEquals(DriveItem(true, DriveLine.PAUSED), controller.now.profile)
            connectivity.setOffline(false)
            assertEquals(listOf(DriveLine.DONE, DriveLine.PAUSED, DriveLine.DONE), recordLines)
            assertNull(status.failure)
        }

    // REQ-SYNC-3 C63, C66
    @Test
    fun onlineMode_isOneSwitch_signedInOrNot_andStartsNoSync() =
        test {
            val controller = controller()
            controller.setOffline(true)
            assertEquals(GoogleDriveUiState.SignedOut(offline = true), controller.state.value)
            controller.setOffline(false)
            assertEquals(GoogleDriveUiState.SignedOut(), controller.state.value)

            accounts.stored = bothOn
            val signedIn = controller()
            signedIn.setOffline(true)
            settle()
            assertFalse(signedIn.now.isOnline)
            assertEquals(DriveLine.PAUSED, signedIn.now.records.line)
            assertTrue(drive.uploads.isEmpty())
        }

    // REQ-SYNC-3 C56, C57, C65
    @Test
    fun theNeedForThePin_staysThroughOtherFailures_andBelongsToTheRecords() =
        test {
            accounts.stored = bothOn
            status.recordFailure(SyncFailureKind.PIN_NEEDED, 1L)
            val controller = controller()
            assertTrue(signedIn.first().pinNeeded)
            status.recordFailure(SyncFailureKind.OFFLINE, 2L)
            assertTrue(controller.now.pinNeeded)
            assertEquals(DriveLine.NO_CONNECTION, controller.now.records.line)
            assertFalse(controller.now.isOnline)
            controller.setOffline(true)
            assertTrue(controller.now.pinNeeded)
            assertTrue(signedIn.all { it.pinNeeded })
            controller.setRecords(false)
            settle()
            assertFalse(controller.now.pinNeeded)
        }

    // Without permission no PIN can be tried, so the permission comes first.
    @Test
    fun missingPermission_comesBeforeThePin() =
        test {
            accounts.stored = bothOn
            status.recordFailure(SyncFailureKind.PIN_NEEDED, 1L)
            status.recordFailure(SyncFailureKind.ACCESS_NEEDED, 2L)
            val controller = controller()
            assertTrue(controller.now.accessNeeded)
            assertFalse(controller.now.pinNeeded)
        }

    // REQ-SYNC-3 C53: also when the sync that follows fails.
    @Test
    fun afterTheRightPin_nothingAsksForItAgain() =
        test {
            accounts.stored = bothOn
            status.recordFailure(SyncFailureKind.PIN_NEEDED, 1L)
            val controller = controller()
            drive.listGate = CompletableDeferred()
            controller.pinEntered()
            settle()
            assertFalse(controller.now.pinNeeded)
            assertEquals(DriveLine.WORKING, controller.now.records.line)
            drive.listGate?.complete(Unit)
            settle()
            status.recordFailure(SyncFailureKind.DRIVE_ERROR, 3L)
            assertEquals(listOf(true, false), signedIn.map { it.pinNeeded }.inOrder())
        }

    // C11 / R8
    @Test
    fun aProblemWithTheRecords_isNotAProblemWithTheProfile() =
        // A deleted copy turns records off, so it is no line of theirs (REQ-MORE-5 R16).
        (SyncFailureKind.entries - SyncFailureKind.COPY_DELETED).forEach { kind ->
            test {
                seen.clear()
                accounts.stored = bothOn
                status.recordFailure(kind, 1L)
                val now = controller().now
                assertEquals(DriveLine.DONE, now.profile.line)
                assertFalse(now.records.line in setOf(DriveLine.DONE, DriveLine.NOT_YET, DriveLine.NONE))
            }
        }

    // REQ-MORE-5 R16
    @Test
    fun aCopyDeletedOnAnotherPhone_isSaidWhileRecordsAreOff() =
        test {
            accounts.stored = bothOn.copy(recordsOn = false)
            status.recordFailure(SyncFailureKind.COPY_DELETED, 1L)
            val controller = controller()
            assertTrue(controller.now.isCopyDeleted)
            controller.setRecords(true)
            settle()
            assertFalse(controller.now.isCopyDeleted)
        }

    // REQ-SYNC-3 C22
    @Test
    fun turnOffForClearing_returnsOnceTheRunningSyncHasStopped() =
        test {
            accounts.stored = bothOn
            drive.listGate = CompletableDeferred()
            val controller = controller()
            controller.syncNow()
            settle()
            controller.turnOff()
            assertFalse(controller.isOn())
            assertTrue(controller.hasAccount())
            assertEquals(false, auto.applied.last())
            assertTrue(drive.uploads.isEmpty())
        }

    // REQ-SYNC-3 C24
    @Test
    fun removeForReset_waitsForTheStoredAccount_andForgetsIt() =
        test {
            accounts.stored = bothOn
            accounts.readGate = CompletableDeferred()
            val controller = controller()
            val removal = launch { controller.removeAccount() }
            accounts.readGate?.complete(Unit)
            settle()
            removal.join()
            assertNull(accounts.stored)
            assertFalse(controller.hasAccount())
        }

    @Test
    fun withoutAnAccount_nothingToTurnOffOrRemove() =
        test {
            val controller = controller()
            controller.turnOff()
            controller.removeAccount()
            assertFalse(controller.isOn())
        }
}
