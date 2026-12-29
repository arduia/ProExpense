package com.arduia.expense.feature.sync.profile

import com.arduia.expense.data.FoundProfile
import com.arduia.expense.data.GoogleProfile
import com.arduia.expense.data.GoogleProfileState
import com.arduia.expense.data.GoogleSignInProblem
import com.arduia.expense.data.ProfileChoices
import com.arduia.expense.data.ProfileCopyStatus
import com.arduia.expense.data.ProfileCopyStatus.CHECKING
import com.arduia.expense.data.ProfileCopyStatus.FAILED
import com.arduia.expense.data.ProfileCopyStatus.NEEDS_PERMISSION
import com.arduia.expense.data.ProfileCopyStatus.NEWER_VERSION
import com.arduia.expense.data.ProfileCopyStatus.OFF
import com.arduia.expense.data.ProfileCopyStatus.OFFLINE
import com.arduia.expense.data.ProfileCopyStatus.ON
import com.arduia.expense.data.ProfileCopyStatus.RESTORED
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.ProfilePicture
import com.arduia.expense.feature.sync.CountingControl
import com.arduia.expense.feature.sync.DriveApiException
import com.arduia.expense.feature.sync.DriveConnection
import com.arduia.expense.feature.sync.DriveOfflineException
import com.arduia.expense.feature.sync.DriveSignInExpiredException
import com.arduia.expense.feature.sync.FakeConnectivity
import com.arduia.expense.feature.sync.FakeDrive
import com.arduia.expense.feature.sync.FakeStatus
import com.arduia.expense.feature.sync.GoogleDriveController
import com.arduia.expense.feature.sync.GoogleSetup
import com.arduia.expense.feature.sync.RecordSync
import com.arduia.expense.feature.sync.SyncEngine
import com.arduia.expense.feature.sync.fakeParts
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** REQ-ONB-2: sign-in, Google's Drive permission, and the profile copy. */
@OptIn(ExperimentalCoroutinesApi::class)
class GoogleProfileControllerTest {
    private val access = FakeAccess()
    private val folder = FakeFolder()
    private val accounts = FakeAccounts()
    private val phone = FakePhone()
    private val online = MutableStateFlow(true)
    private lateinit var connection: DriveConnection
    private var photo: ByteArray? = null
    private var photoGate: CompletableDeferred<Unit>? = null
    private val backgroundJobs = mutableListOf<Job>()
    private val seen = mutableListOf<GoogleProfileState>()
    private val copies get() = seen.filterIsInstance<GoogleProfileState.SignedIn>().map { it.copy }

    private fun test(block: suspend TestScope.() -> Unit) = runTest { block() }

    /** Runs the controller in its own scope and keeps every state it passes through. */
    private suspend fun TestScope.controller(
        access: FakeAccess = this@GoogleProfileControllerTest.access,
        use: suspend (Subject) -> Unit,
    ) {
        val scope = this + Job() + UnconfinedTestDispatcher(testScheduler)
        connection = scope.driveConnection(access, accounts, online, phone)
        val photos =
            GooglePhotoSource {
                photoGate?.await()
                photo
            }
        val controller =
            GoogleProfileController(
                scope,
                connection,
                GoogleServices({ folder }, photos, MarkingCipher),
                LocalProfile(phone, phone),
            )
        val connectivity = FakeConnectivity()
        val status = FakeStatus()
        val parts = fakeParts()
        val engine = SyncEngine({ FakeDrive() }, parts, status, connection.recordsSwitch, connectivity) { 0L }
        val records = RecordSync(engine, status, CountingControl(), parts, flowOf(0))
        val drive = GoogleDriveController(scope, connection, controller, records, connectivity)
        val subject = Subject(GoogleSetup(scope, controller, drive), controller)
        scope.launch { subject.state.toList(seen) }
        use(subject)
        backgroundJobs.forEach { it.cancel() }
        scope.cancel()
    }

    /** As the app uses it: signed in through [GoogleSetup], with the profile as the only choice. */
    private class Subject(
        setup: GoogleSetup,
        copy: ProfileCopy,
    ) : GoogleProfile by setup,
        ProfileCopy by copy {
        fun signIn(keepCopy: Boolean) = signIn(keepProfile = keepCopy, keepRecords = false)
    }

    private fun TestScope.missedBy(controller: Subject): List<ProfileCopyStatus> {
        val missed = mutableListOf<ProfileCopyStatus>()
        backgroundJobs += launch(UnconfinedTestDispatcher(testScheduler)) { controller.copyMissed.toList(missed) }
        return missed
    }

    private fun Subject.copyStatus() = assertIs<GoogleProfileState.SignedIn>(state.value).copy

    private fun putCopy(profile: FoundProfile) {
        folder.files[PROFILE_COPY_FILE] = MarkingCipher.seal(ProfileFile.encode(profile), "1001")
    }

    private fun savedCopy(): FoundProfile? =
        folder.files[PROFILE_COPY_FILE]?.let {
            ProfileFile.decode(assertIs<OpenedCopy.Content>(MarkingCipher.open(it, "1001")).bytes)
        }

    // --- Sign-in ---

    @Test
    fun withoutGoogleServices_nothingIsOffered() =
        test {
            controller(FakeAccess(available = false)) {
                it.signIn(keepCopy = true)
                assertEquals(listOf<GoogleProfileState>(GoogleProfileState.Unavailable), seen)
            }
        }

    @Test
    fun copyOff_signsIn_withoutAnyDriveRequest() =
        test {
            controller {
                it.signIn(keepCopy = false)
                assertEquals(OFF, it.copyStatus())
                assertEquals("Maya", it.found.value.name)
                assertTrue(access.asked.isEmpty())
                assertEquals(0, folder.requests)
                assertEquals(listOf(OFF), copies)
            }
        }

    // US-ONB-6 Scenarios 12 and 13: every ending is told, and only after Google has answered.
    @Test
    fun everyWayASignInStops_isTold_andKeepsNothing() =
        GoogleSignInProblem.entries.forEach { problem ->
            seen.clear()
            access.identity = IdentityResult.Stopped(problem)
            access.identityGate = CompletableDeferred()
            test {
                controller {
                    it.signIn(keepCopy = true)
                    access.identityGate?.complete(Unit)
                    val expected =
                        listOf(
                            GoogleProfileState.SignedOut(signingIn = true),
                            GoogleProfileState.SignedOut(problem = problem),
                        )
                    assertEquals(expected, seen.takeLast(2))
                    assertNull(accounts.stored)
                }
            }
        }

    @Test
    fun connectionLostWhileGoogleIsOpen_isCalledAConnectionProblem() =
        test {
            access.identity = IdentityResult.Stopped(GoogleSignInProblem.FAILED)
            access.identityGate = CompletableDeferred()
            controller {
                it.signIn(keepCopy = true)
                online.value = false
                access.identityGate?.complete(Unit)
                assertEquals(GoogleProfileState.SignedOut(problem = GoogleSignInProblem.OFFLINE), it.state.value)
            }
        }

    @Test
    fun accountThePhoneCannotKeep_isTold() =
        test {
            accounts.writeFails = true
            controller {
                it.signIn(keepCopy = true)
                assertEquals(GoogleProfileState.SignedOut(problem = GoogleSignInProblem.NOT_KEPT), it.state.value)
                assertEquals(0, folder.requests)
            }
        }

    // US-ONB-6 Scenario 14: told once, when the copy newly misses Drive.
    @Test
    fun savedOnThePhoneOnly_isToldOnce() =
        test {
            accounts.stored = StoredGoogleAccount("maya@example.com", "1001", copyOn = true, checked = true)
            phone.finish("Maya", "USD")
            controller {
                val missed = missedBy(it)
                online.value = false
                it.profileSaved()
                it.profileSaved()
                assertEquals(listOf(OFFLINE), missed)
                online.value = true
                assertEquals(ON, it.copyStatus())
                access.standing = DriveAccessResult.NotGiven
                phone.name = "May"
                it.profileSaved()
                assertEquals(listOf(OFFLINE, NEEDS_PERMISSION), missed)
            }
        }

    @Test
    fun startTrackingDuringTheCheck_tellsWhenTheCopyFailsLater() =
        test {
            folder.listGate = CompletableDeferred()
            folder.listErrors += listOf(DriveApiException(500), DriveApiException(500))
            controller {
                val missed = missedBy(it)
                it.signIn(keepCopy = true)
                phone.finish("Maya", "USD")
                it.profileSaved()
                assertTrue(missed.isEmpty(), "nothing is said before Drive has answered")
                folder.listGate?.complete(Unit)
                assertEquals(listOf(FAILED), missed)
            }
        }

    @Test
    fun problemAlreadyOnTheCard_orASaveThatWorked_isNotToldAgain() =
        test {
            access.standing = DriveAccessResult.NotGiven
            controller {
                val missed = missedBy(it)
                it.signIn(keepCopy = true)
                phone.finish("Maya", "USD")
                it.profileSaved()
                access.standing = DriveAccessResult.Granted("token")
                it.tryAgain()
                it.profileSaved()
                assertTrue(missed.isEmpty())
            }
        }

    @Test
    fun offline_neverOpensGoogle() =
        test {
            online.value = false
            controller {
                it.signIn(keepCopy = true)
                assertEquals(GoogleProfileState.SignedOut(problem = GoogleSignInProblem.OFFLINE), it.state.value)
                assertEquals(0, access.identifyCalls)
            }
        }

    @Test
    fun secondTap_isIgnored_whileSigningIn() =
        test {
            access.identityGate = CompletableDeferred()
            controller {
                it.signIn(keepCopy = true)
                it.signIn(keepCopy = true)
                assertEquals(GoogleProfileState.SignedOut(signingIn = true), it.state.value)
                assertEquals(1, access.identifyCalls)
            }
        }

    // --- First check of Drive ---

    @Test
    fun firstCheck_showsChecking_thenOn_neverOnBeforeTheAnswer() =
        test {
            folder.listGate = CompletableDeferred()
            controller {
                it.signIn(keepCopy = true)
                assertEquals(CHECKING, it.copyStatus())
                folder.listGate?.complete(Unit)
                assertEquals(listOf(CHECKING, ON), copies)
                assertTrue(folder.uploads.isEmpty(), "nothing is sent before setup ends")
            }
        }

    @Test
    fun foundCopy_isOffered_andWinsOverGooglesName() =
        test {
            access.answersLater = true
            putCopy(FoundProfile("Maya T", ProfilePicture.Avatar(4), "THB"))
            controller {
                it.signIn(keepCopy = true)
                testScheduler.advanceUntilIdle()
                assertEquals(listOf(CHECKING, RESTORED), copies)
                assertEquals(FoundProfile("Maya T", ProfilePicture.Avatar(4), "THB"), it.found.value)
                assertEquals("", phone.name, "the profile step shows it first")
            }
        }

    @Test
    fun setupFinished_sendsTheProfile_onlyEncrypted() =
        test {
            controller {
                it.signIn(keepCopy = true)
                phone.finish("Maya", "USD")
                it.profileSaved()
                assertEquals(FoundProfile("Maya", ProfilePicture.None, "USD"), savedCopy())
                assertEquals(MarkingCipher.SEALED, folder.files.getValue(PROFILE_COPY_FILE).first())
                assertEquals(listOf(PROFILE_COPY_FILE), folder.uploads)
                assertFalse(accounts.stored!!.pending)
            }
        }

    @Test
    fun startTracking_doesNotWait_andALateAnswerFillsOnlyWhatIsEmpty() =
        test {
            putCopy(FoundProfile("Maya T", ProfilePicture.Avatar(4), "THB"))
            folder.listGate = CompletableDeferred()
            controller {
                it.signIn(keepCopy = true)
                phone.finish("Sam", "USD")
                it.profileSaved()
                assertTrue(folder.uploads.isEmpty(), "Drive is read before it is written")
                folder.listGate?.complete(Unit)
                assertEquals("Sam", phone.name)
                assertEquals(ProfilePicture.Avatar(4), phone.picture.value)
                assertEquals(CurrencyCode("USD"), phone.currency)
                assertEquals(FoundProfile("Sam", ProfilePicture.Avatar(4), "USD"), savedCopy())
            }
        }

    @Test
    fun removedPicture_isAChoice_andIsNotFilledLater() =
        test {
            photo = byteArrayOf(1, 2)
            photoGate = CompletableDeferred()
            controller {
                it.signIn(keepCopy = false)
                phone.finish("", "USD")
                it.profileSaved(ProfileChoices(name = true, picture = true))
                photoGate?.complete(Unit)
                assertEquals(ProfilePicture.None, phone.picture.value)
                assertEquals("", phone.name)
            }
        }

    @Test
    fun googlePhoto_isTheDefaultPicture_andLateOnesReachTheCopy() =
        test {
            photo = byteArrayOf(1, 2)
            photoGate = CompletableDeferred()
            controller {
                it.signIn(keepCopy = true)
                phone.finish("Maya", "USD")
                it.profileSaved()
                photoGate?.complete(Unit)
                assertContentEquals(photo, assertIs<ProfilePicture.Photo>(phone.picture.value).jpeg)
                assertContentEquals(photo, assertIs<ProfilePicture.Photo>(savedCopy()?.picture).jpeg)
            }
        }

    // --- Google Drive permission ---

    @Test
    fun permissionDeclined_keepsTheSignIn_andSendsNothing() =
        test {
            access.answersLater = true
            access.standing = DriveAccessResult.NotGiven
            controller {
                it.signIn(keepCopy = true)
                testScheduler.advanceUntilIdle()
                assertEquals(listOf(CHECKING, NEEDS_PERMISSION), copies)
                assertEquals("Maya", it.found.value.name)
                assertEquals(0, folder.requests)
                access.standing = DriveAccessResult.Granted("token")
                it.tryAgain()
                testScheduler.advanceUntilIdle()
                assertEquals(listOf(CHECKING, NEEDS_PERMISSION, CHECKING, ON), copies)
                assertEquals(listOf(true, true, false), access.asked)
            }
        }

    @Test
    fun permission_isAskedForTheSignedInAccount() =
        test {
            controller {
                it.signIn(keepCopy = true)
                assertEquals(setOf<String?>("maya@example.com"), access.emails.toSet())
            }
        }

    @Test
    fun permissionTakenBackLater_isNoticedOnTheNextSave_withoutAScreen() =
        test {
            accounts.stored = StoredGoogleAccount("maya@example.com", "1001", copyOn = true, checked = true)
            phone.finish("Maya", "USD")
            folder.listErrors += DriveSignInExpiredException()
            access.grants += listOf(DriveAccessResult.Granted("old"), DriveAccessResult.NotGiven)
            controller {
                it.profileSaved()
                assertEquals(listOf("old"), access.discarded)
                assertEquals(listOf(ON, NEEDS_PERMISSION), copies)
                assertEquals(listOf(false, false), access.asked)
                assertTrue(accounts.stored!!.pending, "the change is still to be sent")
            }
        }

    @Test
    fun expiredToken_isRenewedOnce_andTheSaveGoesThrough() =
        test {
            accounts.stored = StoredGoogleAccount("maya@example.com", "1001", copyOn = true, checked = true)
            phone.finish("Maya", "USD")
            folder.listErrors += DriveApiException(403)
            controller {
                it.profileSaved()
                assertEquals(listOf(ON), copies)
                assertEquals("Maya", savedCopy()?.name)
            }
        }

    @Test
    fun tokenRejectedTwice_fails_insteadOfAskingForever() =
        test {
            access.answersLater = true
            folder.listErrors += listOf(DriveSignInExpiredException(), DriveSignInExpiredException())
            controller {
                it.signIn(keepCopy = true)
                testScheduler.advanceUntilIdle()
                assertEquals(listOf(CHECKING, FAILED), copies)
                assertEquals(1, access.asked.count { it })
            }
        }

    // --- Connection and files ---

    @Test
    fun connectionLost_fails_andIsRetriedWhenBack_withoutAScreen() =
        test {
            folder.listErrors += DriveOfflineException()
            controller {
                it.signIn(keepCopy = true)
                assertEquals(OFFLINE, it.copyStatus())
                online.value = false
                online.value = true
                assertEquals(ON, it.copyStatus())
                assertEquals(listOf(true, false, false), access.asked)
            }
        }

    @Test
    fun failedUpload_staysDue() =
        test {
            accounts.stored = StoredGoogleAccount("maya@example.com", "1001", copyOn = true, checked = true)
            phone.finish("Maya", "USD")
            folder.uploadError = DriveApiException(500)
            controller {
                it.profileSaved()
                assertEquals(FAILED, it.copyStatus())
                assertTrue(accounts.stored!!.pending)
            }
        }

    @Test
    fun copyFromANewerApp_isNeverReplaced() =
        test {
            val newer = byteArrayOf(MarkingCipher.NEWER, 5)
            folder.files[PROFILE_COPY_FILE] = newer
            phone.finish("Maya", "USD")
            controller {
                it.signIn(keepCopy = true)
                it.profileSaved()
                assertEquals(NEWER_VERSION, it.copyStatus())
                assertContentEquals(newer, folder.files[PROFILE_COPY_FILE])
            }
        }

    @Test
    fun damagedCopy_isReplacedByTheProfileOnThisPhone() =
        test {
            folder.files[PROFILE_COPY_FILE] = byteArrayOf(0)
            phone.finish("Maya", "USD")
            controller {
                it.signIn(keepCopy = true)
                assertEquals(ON, it.copyStatus())
                assertEquals("Maya", savedCopy()?.name)
            }
        }

    @Test
    fun valuesThisAppCouldNotSave_areLeftOut() =
        test {
            putCopy(FoundProfile("m".repeat(31), ProfilePicture.Avatar(99)))
            controller {
                it.signIn(keepCopy = true)
                assertEquals("Maya", it.found.value.name)
                assertEquals(ProfilePicture.None, it.found.value.picture)
            }
        }

    @Test
    fun recordFilesInTheFolder_areNotTouched() =
        test {
            folder.files["expenses.csv"] = byteArrayOf(7)
            phone.finish("Maya", "USD")
            controller {
                it.signIn(keepCopy = true)
                assertEquals(listOf(PROFILE_COPY_FILE), folder.uploads)
                assertContentEquals(byteArrayOf(7), folder.files["expenses.csv"])
            }
        }

    // --- Later starts and removal ---

    @Test
    fun nextStart_isSignedIn_andQuiet_whenNothingIsDue() =
        test {
            accounts.stored = StoredGoogleAccount("maya@example.com", "1001", copyOn = true, checked = true)
            phone.finish("Maya", "USD")
            controller {
                assertEquals(listOf(ON), copies)
                assertTrue(access.asked.isEmpty())
            }
        }

    @Test
    fun setupInterrupted_checksDriveAgain() =
        test {
            access.answersLater = true
            accounts.stored = StoredGoogleAccount("maya@example.com", "1001", copyOn = true, checked = true, pending = true)
            putCopy(FoundProfile("Maya T"))
            controller {
                testScheduler.advanceUntilIdle()
                assertEquals(listOf(CHECKING, RESTORED), copies)
                assertEquals("Maya T", it.found.value.name)
                assertEquals(listOf(false), access.asked)
            }
        }

    @Test
    fun removedAccount_isForgotten_butTheProfileAndTheCopyStay() =
        test {
            phone.finish("Maya", "USD")
            controller {
                it.signIn(keepCopy = true)
                it.leave(connection::forget)
                assertEquals(GoogleProfileState.SignedOut(), it.state.value)
                assertNull(accounts.stored)
                assertTrue(access.forgotten)
                assertEquals("Maya", phone.name)
                assertEquals("Maya", savedCopy()?.name)
                assertEquals(FoundProfile(), it.found.value)
                it.profileSaved()
                assertEquals(1, folder.uploads.size)
            }
        }

    @Test
    fun accountRemovedDuringTheCheck_theLateAnswerIsDropped() =
        test {
            folder.listGate = CompletableDeferred()
            controller {
                it.signIn(keepCopy = true)
                it.leave(connection::forget)
                folder.listGate?.complete(Unit)
                assertEquals(GoogleProfileState.SignedOut(), it.state.value)
                assertEquals(listOf<ProfileCopyStatus>(CHECKING), copies)
            }
        }

    // --- One account for the app (REQ-SYNC-2) ---

    @Test
    fun signInForTheProfile_neverTurnsRecordsOn() =
        test {
            controller {
                it.signIn(keepCopy = true)
                assertFalse(accounts.stored!!.recordsOn)
            }
        }

    @Test
    fun copyTurnedOff_stopsAtOnce_andKeepsAccountRecordsAndCopy() =
        test {
            accounts.stored = StoredGoogleAccount("maya@example.com", "1001", copyOn = true, recordsOn = true, checked = true)
            phone.finish("Maya", "USD")
            controller {
                it.profileSaved()
                folder.listGate = CompletableDeferred()
                phone.name = "May"
                it.profileSaved()
                it.stopCopy()
                folder.listGate?.complete(Unit)
                assertEquals(OFF, it.copyStatus())
                assertEquals("Maya", savedCopy()?.name)
                assertFalse(accounts.stored!!.copyOn)
                assertTrue(accounts.stored!!.recordsOn)
            }
        }

    @Test
    fun permissionDeclined_isStoredAsOff_soTheNextStartSaysOff() =
        test {
            access.standing = DriveAccessResult.NotGiven
            controller {
                it.signIn(keepCopy = true)
                assertEquals(NEEDS_PERMISSION, it.copyStatus())
                assertFalse(accounts.stored!!.copyOn)
            }
        }

    @Test
    fun noConnectionWhenTurningOn_staysOn_andFollowsLater() =
        test {
            accounts.stored = StoredGoogleAccount("maya@example.com", "1001", copyOn = false)
            phone.finish("Maya", "USD")
            online.value = false
            controller {
                it.startCopy()
                assertEquals(OFFLINE, it.copyStatus())
                assertTrue(accounts.stored!!.copyOn)
                online.value = true
                assertEquals(ON, it.copyStatus())
                assertEquals("Maya", savedCopy()?.name)
            }
        }

    private fun FakePhone.finish(
        name: String,
        code: String,
    ) {
        this.name = name
        currency = CurrencyCode(code)
        setUp = true
    }
}
