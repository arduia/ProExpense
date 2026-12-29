package com.arduia.expense.feature.sync

import com.arduia.expense.data.FoundProfile
import com.arduia.expense.data.GoogleProfileState
import com.arduia.expense.data.ProfileCopyStatus
import com.arduia.expense.data.ProfileCopyStatus.CHECKING
import com.arduia.expense.data.ProfileCopyStatus.FAILED
import com.arduia.expense.data.ProfileCopyStatus.NEEDS_PERMISSION
import com.arduia.expense.data.ProfileCopyStatus.OFF
import com.arduia.expense.data.ProfileCopyStatus.ON
import com.arduia.expense.data.ProfileCopyStatus.RESTORED
import com.arduia.expense.data.Result
import com.arduia.expense.domain.ProfilePicture
import com.arduia.expense.feature.sync.profile.DriveAccessResult
import com.arduia.expense.feature.sync.profile.FakeAccess
import com.arduia.expense.feature.sync.profile.FakeAccounts
import com.arduia.expense.feature.sync.profile.FakeFolder
import com.arduia.expense.feature.sync.profile.FakePhone
import com.arduia.expense.feature.sync.profile.GoogleProfileController
import com.arduia.expense.feature.sync.profile.GoogleServices
import com.arduia.expense.feature.sync.profile.LocalProfile
import com.arduia.expense.feature.sync.profile.MarkingCipher
import com.arduia.expense.feature.sync.profile.PROFILE_COPY_FILE
import com.arduia.expense.feature.sync.profile.ProfileFile
import com.arduia.expense.feature.sync.profile.driveConnection
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** REQ-SYNC-2 R4: the profile step brings back both parts, and says so only when both have settled. */
@OptIn(ExperimentalCoroutinesApi::class)
class GoogleSetupTest {
    private val access = FakeAccess().also { it.answersLater = true }
    private val accounts = FakeAccounts()
    private val profileFolder = FakeFolder()
    private val drive = FakeDrive()
    private val phone = FakePhone()
    private var photo = CompletableDeferred<ByteArray?>().also { it.complete(null) }
    private val seen = mutableListOf<GoogleProfileState>()

    /** What the card says about the profile and the records, one after the other. */
    private val steps
        get() =
            seen
                .filterIsInstance<GoogleProfileState.SignedIn>()
                .map { it.copy to it.records }
                .fold(emptyList<Pair<ProfileCopyStatus, ProfileCopyStatus>>()) { all, step ->
                    if (all.lastOrNull() == step) all else all + step
                }

    /** Whether setup waits for the profile, one after the other. */
    private val waits
        get() =
            seen
                .filterIsInstance<GoogleProfileState.SignedIn>()
                .map { it.profileComing }
                .fold(emptyList<Boolean>()) { all, wait -> if (all.lastOrNull() == wait) all else all + wait }

    private fun test(block: suspend TestScope.() -> Unit) = runTest(UnconfinedTestDispatcher()) { block() }

    private fun TestScope.setup(): GoogleSetup {
        val scope = backgroundScope
        val status = FakeStatus()
        val connectivity = FakeConnectivity()
        val connection = scope.driveConnection(access, accounts, phone = phone)
        val services = GoogleServices({ profileFolder }, { photo.await() }, MarkingCipher)
        val profile = GoogleProfileController(scope, connection, services, LocalProfile(phone, phone))
        val parts = fakeParts(rows = FakeRows())
        val remote = { RenewingDriveRemote(connection) { drive } }
        val engine = SyncEngine(remote, parts, status, connection.recordsSwitch, connectivity) { 42L }
        val records = RecordSync(engine, status, CountingControl(), parts, flowOf(0))
        val controller = GoogleDriveController(scope, connection, profile, records, connectivity)
        return GoogleSetup(scope, profile, controller).also { scope.launch { it.state.toList(seen) } }
    }

    private fun TestScope.settle() {
        testScheduler.advanceTimeBy(100)
        testScheduler.runCurrent()
    }

    private fun putProfile(name: String) {
        profileFolder.files[PROFILE_COPY_FILE] = MarkingCipher.seal(ProfileFile.encode(FoundProfile(name)), "1001")
    }

    @Test
    fun both_comeBack_withOneWindow_andNothingIsSaidToBeBackTooEarly() =
        test {
            putProfile("Maya T")
            drive.put("expenses.csv", "from-drive")
            drive.listGate = CompletableDeferred()
            val setup = setup()
            setup.signIn(keepProfile = true, keepRecords = true)
            settle()
            assertEquals("Maya T", setup.found.value.name)
            assertEquals(RESTORED to CHECKING, steps.last())
            drive.listGate?.complete(Unit)
            settle()
            assertEquals(listOf(CHECKING to CHECKING, RESTORED to CHECKING, RESTORED to RESTORED), steps)
            assertEquals(1, access.asked.count { it })
            assertTrue(accounts.stored!!.run { copyOn && recordsOn })
        }

    @Test
    fun nothingChosen_onlyFillsTheProfile() =
        test {
            val setup = setup()
            setup.signIn(keepProfile = false, keepRecords = false)
            settle()
            assertEquals(listOf(OFF to OFF), steps)
            assertEquals("Maya", setup.found.value.name)
            assertTrue(access.asked.isEmpty())
            assertEquals(0, profileFolder.requests)
        }

    @Test
    fun onlyRecords_fillsTheProfile_andKeepsNoCopyOfIt() =
        test {
            val setup = setup()
            setup.signIn(keepProfile = false, keepRecords = true)
            settle()
            assertEquals(listOf(OFF to CHECKING, OFF to ON), steps)
            assertEquals("Maya", setup.found.value.name)
            assertEquals(0, profileFolder.requests)
        }

    @Test
    fun accessNotGiven_isSaid_andTryingAgainAsksForBoth() =
        test {
            access.standing = DriveAccessResult.NotGiven
            val setup = setup()
            setup.signIn(keepProfile = true, keepRecords = true)
            settle()
            assertEquals(NEEDS_PERMISSION to NEEDS_PERMISSION, steps.last())
            assertFalse(steps.any { it.second == OFF }, "wanted records are never called off")
            assertFalse(accounts.stored!!.run { copyOn || recordsOn })

            access.standing = DriveAccessResult.Granted("token")
            setup.tryAgain()
            settle()
            assertEquals(ON to ON, steps.last())
            assertEquals(2, access.asked.count { it })
        }

    @Test
    fun recordsThatFail_leaveTheProfileAlone_andCanBeTriedAgain() =
        test {
            putProfile("Maya T")
            drive.listError = Result.Error("list", DriveApiException(500))
            val setup = setup()
            setup.signIn(keepProfile = true, keepRecords = true)
            settle()
            assertEquals<Pair<ProfileCopyStatus, ProfileCopyStatus>>(RESTORED to FAILED, steps.last())
            val requests = profileFolder.requests
            drive.listError = null
            setup.tryAgain()
            settle()
            assertEquals(RESTORED to ON, steps.last())
            assertEquals(requests, profileFolder.requests)
        }

    @Test
    fun aSecondTap_doesNothing() =
        test {
            access.askGate = CompletableDeferred()
            val setup = setup()
            setup.signIn(keepProfile = true, keepRecords = true)
            settle()
            setup.tryAgain()
            settle()
            assertEquals(1, access.asked.size)
        }

    // REQ-ONB-2 R9: only the profile is waited for, never the records.
    @Test
    fun setupWaits_untilTheProfileIsHere_andNotForTheRecords() =
        test {
            putProfile("Maya T")
            profileFolder.listGate = CompletableDeferred()
            drive.listGate = CompletableDeferred()
            setup().signIn(keepProfile = true, keepRecords = true)
            settle()
            assertEquals(listOf(true), waits)
            profileFolder.listGate?.complete(Unit)
            settle()
            assertEquals(listOf(true, false), waits)
            assertEquals(RESTORED to CHECKING, steps.last())
        }

    @Test
    fun aSlowDrive_isWaitedForOnlyAWhile_andTheAnswerStillComes() =
        test {
            putProfile("Maya T")
            profileFolder.listGate = CompletableDeferred()
            val setup = setup()
            setup.signIn(keepProfile = true, keepRecords = true)
            testScheduler.advanceTimeBy(14_000)
            testScheduler.runCurrent()
            assertEquals(listOf(true), waits)
            testScheduler.advanceTimeBy(2_000)
            testScheduler.runCurrent()
            assertEquals(listOf(true, false), waits)
            assertEquals(CHECKING, steps.last().first)
            profileFolder.listGate?.complete(Unit)
            settle()
            assertEquals("Maya T", setup.found.value.name)
            assertEquals(listOf(true, false), waits, "it never waits again for the same answer")
        }

    @Test
    fun googlesPictureIsWaitedFor_alsoWithoutACopy() =
        test {
            photo = CompletableDeferred()
            val setup = setup()
            setup.signIn(keepProfile = false, keepRecords = false)
            settle()
            assertEquals(listOf(true), waits)
            photo.complete(byteArrayOf(1))
            settle()
            assertEquals(listOf(true, false), waits)
            assertTrue(setup.found.value.picture is ProfilePicture.Photo)
        }

    @Test
    fun aPictureFromDrive_endsTheWaitForGooglesPicture() =
        test {
            photo = CompletableDeferred()
            val saved = FoundProfile("Maya T", ProfilePicture.Avatar(3))
            profileFolder.files[PROFILE_COPY_FILE] = MarkingCipher.seal(ProfileFile.encode(saved), "1001")
            setup().signIn(keepProfile = true, keepRecords = false)
            settle()
            assertEquals(listOf(true, false), waits)
        }
}
