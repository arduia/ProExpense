package com.arduia.expense.feature.sync

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.arduia.expense.data.AccountKept
import com.arduia.expense.data.AndroidKeyVault
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.CloudSave
import com.arduia.expense.data.DataKind
import com.arduia.expense.data.JvmSegmentCipher
import com.arduia.expense.data.PersonalDataStore
import com.arduia.expense.data.Result
import com.arduia.expense.data.SealedPlace
import com.arduia.expense.data.SignInQuestion
import com.arduia.expense.data.SignOut
import com.arduia.expense.data.SignOutMark
import com.arduia.expense.data.SignOutParts
import com.arduia.expense.data.SignOutState
import com.arduia.expense.data.SignOutStep
import com.arduia.expense.data.SyncFailureKind
import com.arduia.expense.domain.Account
import com.arduia.expense.feature.sync.profile.DriveAccessResult
import com.arduia.expense.feature.sync.profile.FakeAccess
import com.arduia.expense.feature.sync.profile.FakeAccounts
import com.arduia.expense.feature.sync.profile.FakePhone
import com.arduia.expense.feature.sync.profile.GoogleProfileController
import com.arduia.expense.feature.sync.profile.GoogleServices
import com.arduia.expense.feature.sync.profile.LocalProfile
import com.arduia.expense.feature.sync.profile.MarkingCipher
import com.arduia.expense.feature.sync.profile.SignInStep
import com.arduia.expense.feature.sync.profile.driveConnection
import com.arduia.expense.storage.db.ProExpenseDatabase
import com.arduia.expense.storage.repository.SqlDelightAccountRepository
import com.arduia.expense.storage.repository.SqlDelightClearDataRepository
import com.arduia.expense.storage.repository.SqlDelightSyncRowRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers.Unconfined
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val NOW = 1_796_500_000_000L

private class MemoryPlace : SealedPlace {
    private var bytes: ByteArray? = null

    override fun read() = bytes

    override fun write(plain: ByteArray): Boolean {
        bytes = plain
        return true
    }

    override fun clear() {
        bytes = null
    }
}

private class MemoryMark : SignOutMark {
    override var step: SignOutStep? = null
}

/** What stays on a phone when the app is closed. */
private class Disk(
    val name: String,
) {
    val driver =
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also {
            ProExpenseDatabase.Schema.create(it)
            it.execute(null, "PRAGMA foreign_keys = ON", 0)
            it.execute(null, "INSERT INTO category(id, name, changed_at) VALUES ('food', 'Food', 1)", 0)
        }
    val place = MemoryPlace()
    val google = FakeAccounts()
    val mark = MemoryMark()
    val keys = FakeLocalKeys()
    val profile = FakePhone(name = name, setUp = true)
}

/** The app running on a phone: real database, keys, encryption and sync; only Google and the Keystore are fakes. */
@OptIn(ExperimentalCoroutinesApi::class)
private class App(
    val disk: Disk,
    drive: FakeDrive,
    val scope: CoroutineScope,
) {
    private val database = ProExpenseDatabase(disk.driver)
    private var clock = NOW
    private val rows = SqlDelightSyncRowRepository(disk.driver, database, Unconfined)
    private val parts =
        fakeParts(
            rows,
            local = disk.keys,
            cipher = JvmSegmentCipher(),
            phoneName = disk.name,
            onForgotten = { accounts.markUnsaved() },
        )
    private val status = FakeStatus()
    private val connectivity = FakeConnectivity()
    val online = MutableStateFlow(true)
    val access = FakeAccess()
    val vault = AndroidKeyVault(disk.place, Unconfined)
    val accounts = SqlDelightAccountRepository(database, vault, Unconfined) { clock++ }
    val clearing = SqlDelightClearDataRepository(database, Unconfined)
    val connection = scope.driveConnection(access, disk.google, online, disk.profile)
    private val remote = { RenewingDriveRemote(connection) { drive } }
    private val driveAccount =
        DriveAccount(
            connection,
            parts,
            LocalAccount(accounts, accounts, clearing, disk.profile),
            MarkingCipher,
            remote,
        )
    private val profile =
        GoogleProfileController(
            scope,
            connection,
            GoogleServices({ drive }, { null }, MarkingCipher),
            LocalProfile(disk.profile, disk.profile),
            driveAccount,
        )
    val engine = SyncEngine(remote, parts, status, connection.recordsSwitch, connectivity, driveAccount) { NOW }
    private val records = RecordSync(engine, status, CountingControl(), parts, MutableStateFlow(0))
    val controller = GoogleDriveController(scope, connection, profile, records, connectivity)
    val cloud = DriveAccountCloud(scope, driveAccount, controller, connection, accounts, status)
    val cleared = mutableListOf<String>()
    val signOut =
        SignOut(
            scope,
            SignOutParts(
                accounts = accounts,
                cloud = cloud,
                backup = DriveBackup(scope, controller, connection, records, remote),
                records = controller,
                rows = rows,
                data = clearing,
                stores = listOf(PersonalDataStore { cleared += "drafts" }),
            ),
            disk.mark,
        )
    val shown = mutableListOf<SignOutState>()
    val questions = mutableListOf<SignInQuestion?>()

    init {
        scope.launch { cloud.question.toList(questions) }
        scope.launch { signOut.state.toList(shown) }
    }

    suspend fun signIn(
        keepProfile: Boolean = false,
        keepRecords: Boolean = true,
    ) = controller.signIn(keepProfile, keepRecords, fill = false) {}

    suspend fun account(): Account = assertIs<Result.Success<Account>>(accounts.ensure()).data

    fun run(sql: String) = disk.driver.execute(null, sql, 0).value

    fun expense(id: String) =
        run(
            "INSERT INTO record(id, category_id, amount_cents, currency_code, recorded_at, made_by) " +
                "VALUES ('$id', 'food', 100, 'THB', $NOW, (SELECT phone_id FROM sync_clock))",
        )

    fun expenses(): String =
        disk.driver
            .executeQuery(
                null,
                "SELECT group_concat(id) FROM (SELECT id FROM record WHERE deleted_at IS NULL ORDER BY id)",
                { QueryResult.Value(if (it.next().value) it.getString(0).orEmpty() else "") },
                0,
            ).value

    val step get() = disk.google.stored?.step
}

/** REQ-PRD-5 C2–C9 and C18. */
@OptIn(ExperimentalCoroutinesApi::class)
class DriveAccountTest {
    private val drive = FakeDrive()
    private val kens = Disk("Ken")
    private val other = Disk("Ken's tablet")

    private fun test(block: suspend TestScope.() -> Unit) = runTest(UnconfinedTestDispatcher()) { block() }

    private fun TestScope.app(disk: Disk) = App(disk, drive, CoroutineScope(backgroundScope.coroutineContext + Job()))

    /** A phone that has used the profile already. */
    private suspend fun TestScope.saved(keepProfile: Boolean = true): App =
        app(kens).also {
            it.expense("a")
            it.signIn(keepProfile, keepRecords = true)
        }

    private val accountFiles get() = drive.names.filter { it.startsWith("account-") }

    private fun assertSealed() {
        drive.everything.filter { it.first.startsWith("account-") }.forEach { (_, _, bytes) ->
            assertTrue("secret" !in bytes.decodeToString() && "keys" !in bytes.decodeToString())
        }
    }

    // C3
    @Test
    fun theFirstSignIn_asksNothing_andTheAccountStays() =
        test {
            val app = app(kens)
            app.expense("a")
            val before = app.account()
            assertEquals(AccountKept.OFF, app.cloud.kept.first())
            app.signIn()
            assertEquals(before.id, app.account().id)
            assertEquals(listOf("account-1"), accountFiles)
            assertEquals(AccountKept.SAVED, app.cloud.kept.first())
            assertEquals(listOf<SignInQuestion?>(null), app.questions)
            assertSealed()
        }

    // C2
    @Test
    fun aNewPhoneWithoutRecords_takesTheProfile_withoutAQuestion() =
        test {
            val first = saved()
            val app = app(other)
            app.signIn()
            assertEquals(listOf<SignInQuestion?>(null), app.questions)
            assertEquals(first.account().id, app.account().id)
            assertEquals("a", app.expenses())
        }

    // C4
    @Test
    fun recordsFromBefore_areAddedOnlyAfterAYes() =
        test {
            val first = saved()
            val app = app(other)
            app.expense("b")
            app.signIn()
            val question = assertIs<SignInQuestion.Add>(app.cloud.question.value)
            assertEquals("Ken", question.name)
            assertEquals(1, question.amounts[DataKind.EXPENSES])
            assertEquals("b", app.expenses())
            assertEquals(1, accountFiles.size)

            app.cloud.add()
            assertEquals(first.account().id, app.account().id)
            assertEquals("a,b", app.expenses())
            assertEquals(
                "EXPENSES=1,first=$NOW,last=$NOW",
                app
                    .account()
                    .keys
                    .last()
                    .addedSummary,
            )
            assertNull(app.cloud.question.value)
            first.engine.sync()
            assertEquals("a,b", first.expenses())
            assertEquals(app.account().keys, first.account().keys)
            assertSealed()
        }

    // R7: nothing disappears between the question and the result
    @Test
    fun whileAdding_onlyTheQuestionAndTheWorkAreShown() =
        test {
            saved()
            val app = app(other)
            app.expense("b")
            app.signIn()
            val gate = CompletableDeferred<Unit>()
            drive.beforeUpload = { gate.await() }
            val adding = backgroundScope.launch { app.cloud.add() }
            assertEquals(SignInQuestion.Adding, app.cloud.question.value)
            gate.complete(Unit)
            adding.join()
            assertEquals(listOf(null, "Add", "Adding", null), app.questions.map { it?.let { now -> now::class.simpleName } })
        }

    // C5
    @Test
    fun later_staysWithoutTheProfile_andAsksAgainAtTheNextSignIn() =
        test {
            saved()
            val app = app(other)
            app.expense("b")
            val before = app.account()
            app.signIn()
            app.cloud.decline()
            assertNull(app.disk.google.stored)
            assertNull(app.cloud.question.value)
            assertEquals(before, app.account())
            assertEquals("b", app.expenses())
            app.signIn()
            assertIs<SignInQuestion.Add>(app.cloud.question.value)
        }

    // C5: closing the app is Later as well
    @Test
    fun closedAtTheQuestion_isAsIfNobodySignedIn() =
        test {
            saved()
            val app = app(other)
            app.expense("b")
            app.signIn()
            assertEquals(SignInStep.ASKED, app.step)
            app.scope.cancel()
            val again = app(other)
            assertIs<DriveConnectionState.SignedOut>(again.connection.ready())
            assertEquals("b", again.expenses())
            assertEquals(1, accountFiles.size)
        }

    // C6: the app is closed while the key is sent, or while the records are
    @Test
    fun stoppedAnywhere_theNextStartEndsIt_onceAndOnlyOnce() =
        test {
            saved()
            for (stopAt in 0..4) {
                val disk = Disk("Phone $stopAt")
                val app = app(disk)
                app.expense("b$stopAt")
                app.signIn()
                var uploads = 0
                drive.beforeUpload = { if (uploads++ == stopAt) CompletableDeferred<Unit>().await() }
                val adding = backgroundScope.launch { app.cloud.add() }
                app.scope.cancel()
                adding.cancel()
                drive.beforeUpload = {}

                val again = app(disk)
                again.connection.ready()
                if (again.step == null) {
                    again.signIn()
                    again.cloud.add()
                }
                again.engine.sync()
                assertTrue("b$stopAt" in again.expenses(), "stopped at $stopAt")
                assertEquals(2 + stopAt, again.account().keys.size, "stopped at $stopAt")
                assertEquals(SignInStep.SETTLED, again.step)
            }
            val first = app(kens)
            first.engine.sync()
            assertEquals("a,b0,b1,b2,b3,b4", first.expenses())
            assertEquals(6, accountFiles.size)
        }

    // C7: no connection; nothing was changed, and a second tap does it
    @Test
    fun whenDriveRefuses_nothingIsAdded_untilTheNextTry() =
        test {
            saved()
            val app = app(other)
            app.expense("b")
            val before = app.account()
            app.signIn()
            drive.uploadError = Result.Error("offline", DriveOfflineException())
            app.cloud.add()
            assertEquals(SignInQuestion.NotAdded(CloudNeed.CONNECTION), app.cloud.question.value)
            assertEquals(before.id, app.account().id)
            drive.uploadError = null
            app.cloud.add()
            assertNull(app.cloud.question.value)
            assertEquals("a,b", app.expenses())
        }

    // C8
    @Test
    fun somebodyElsesRecords_areNeverAdded() =
        test {
            val first = saved()
            val app = app(other)
            app.account()
            app.expense("b")
            app.run("UPDATE account SET kept_from = 'theirs', kept_amounts = 'EXPENSES=1'")
            app.signIn()
            val question = assertIs<SignInQuestion.OtherProfile>(app.cloud.question.value)
            assertEquals(1, question.amounts[DataKind.EXPENSES])

            app.cloud.goOnWithoutRecords()
            assertNull(app.cloud.question.value)
            assertEquals("a", app.expenses())
            assertEquals(first.account().id, app.account().id)
            assertNull(app.account().keptFrom)
            first.engine.sync()
            assertEquals("a", first.expenses())
        }

    // R10: the same records come back to the same profile
    @Test
    fun recordsKeptFromThisProfile_areNotAskedAbout_butNewOnesAre() =
        test {
            val id = saved().account().id
            for (isNew in listOf(false, true)) {
                val app = app(Disk("Phone $isNew"))
                app.account()
                app.expense("kept$isNew")
                app.run("UPDATE account SET kept_from = '$id', kept_amounts = 'EXPENSES=1'")
                if (isNew) app.expense("new")
                app.signIn()
                val question = app.questions.filterNotNull().firstOrNull()
                if (isNew) {
                    assertEquals(1, assertIs<SignInQuestion.Add>(question).amounts[DataKind.EXPENSES])
                } else {
                    assertNull(question)
                    assertEquals(id, app.account().id)
                }
            }
        }

    // C9
    @Test
    fun twoPhonesThatSignInFirst_becomeOneAccount() =
        test {
            val one = app(kens)
            val two = app(other)
            listOf(one, two).forEach { it.account() }
            assertNotEquals(one.account().id, two.account().id)
            val gate = CompletableDeferred<Unit>()
            drive.beforeUpload = { gate.await() }
            val signingIn = listOf(one, two).map { backgroundScope.launch { it.signIn() } }
            gate.complete(Unit)
            signingIn.forEach { it.join() }
            repeat(2) { listOf(one, two).forEach { it.engine.sync() } }
            assertEquals(one.account().id, two.account().id)
            assertEquals(one.account().keys, two.account().keys)
        }

    @Test
    fun onlyTheProfileIsKept_andTheAccountWithIt() =
        test {
            val app = app(kens)
            app.account()
            app.signIn(keepProfile = true, keepRecords = false)
            assertEquals(1, accountFiles.size)
            assertNotNull(app.account().savedAtEpochMillis)
            app.accounts.setAccountName("Trips")
            assertTrue(app.account().isSaved)
            val second = app(other)
            second.account()
            second.signIn(keepProfile = true, keepRecords = false)
            assertEquals("Trips", second.account().accountName)
        }

    // C47
    @Test
    fun withAPin_theAccountWaitsForIt() =
        test {
            val first = saved()
            val parts = fakeParts(local = kens.keys, cipher = JvmSegmentCipher())
            assertEquals(
                DrivePinResult.DONE,
                DrivePin({ drive }, parts, kens.keys, FakeConnectivity(), { NOW }, Unconfined).change("482913"),
            )
            val app = app(other)
            app.expense("b")
            app.signIn()
            assertEquals(AccountKept.PIN_NEEDED, app.cloud.kept.first())
            assertNull(app.cloud.question.value)
            assertEquals("b", app.expenses())
            assertNotEquals(first.account().id, app.account().id)
            val lock = fakeParts(local = other.keys, cipher = JvmSegmentCipher())
            assertEquals(DrivePinResult.DONE, DrivePin({ drive }, lock, other.keys, FakeConnectivity(), { NOW }, Unconfined).open("482913"))
            app.controller.goOn()
            assertIs<SignInQuestion.Add>(app.cloud.question.value)
        }

    // C18: only what Drive gives back is saved
    @Test
    fun savedMeansReadBack() =
        test {
            val app = saved()
            drive.names.filter { it.startsWith("account-") }.forEach(drive::remove)
            assertEquals(CloudSave.Saved, app.cloud.save())
            assertEquals(1, accountFiles.size)
            drive.names.filter { it.startsWith("account-") }.forEach(drive::remove)
            drive.uploadError = Result.Error("offline", DriveOfflineException())
            assertEquals(CloudSave.NotPossible(CloudNeed.CONNECTION), app.cloud.save())
            drive.uploadError = null
            drive.listError = Result.Error("access", DriveAccessNeededException())
            app.access.standing = DriveAccessResult.NotGiven
            assertNotEquals(CloudSave.Saved, app.cloud.save())
        }

    @Test
    fun theCopyDeletedByTheUser_takesTheAccountAlong_andItIsNotSavedAnyMore() =
        test {
            val app = saved(keepProfile = false)
            deleteCopy(drive) {}
            assertTrue(accountFiles.isEmpty())
            assertEquals(SyncOutcome.Failed(SyncFailureKind.COPY_DELETED), app.engine.sync())
            assertNull(app.account().savedAtEpochMillis)
            assertEquals(AccountKept.OFF, app.cloud.kept.first())
        }

    // C10, C18
    @Test
    fun signingOutWithEverythingSaved_emptiesThePhone_andSigningInBringsItBack() =
        test {
            val app = saved()
            val id = app.account().id
            app.signOut.open()
            assertEquals(SignOutState.Saved, app.signOut.state.value)
            app.signOut.signOut(remove = true)
            assertEquals(
                listOf(
                    SignOutState.Closed,
                    SignOutState.Checking,
                    SignOutState.Saved,
                    SignOutState.Checking,
                    SignOutState.Removing,
                    SignOutState.Closed,
                ),
                app.shown,
            )
            assertEquals("", app.expenses())
            assertEquals(listOf("drafts"), app.cleared)
            assertEquals("Ken", app.disk.profile.name)
            assertNull(app.disk.google.stored)
            assertNotEquals(id, app.account().id)
            assertNull(app.account().keptFrom)
            assertEquals("a", app(other).also { it.signIn() }.expenses())

            app.signIn()
            assertEquals(listOf<SignInQuestion?>(null), app.questions)
            assertEquals(id, app.account().id)
            assertEquals("a", app.expenses())
        }

    // C11
    @Test
    fun unsavedChangesAreNamed_andSavedOnlyWhenAsked() =
        test {
            val app = saved()
            app.expense("b")
            app.signOut.open()
            val state = assertIs<SignOutState.Unsaved>(app.signOut.state.value)
            assertEquals(1 to 1, state.unsent.changes to state.unsent.amounts[DataKind.EXPENSES])
            app.signOut.save()
            assertEquals(SignOutState.Saved, app.signOut.state.value)
            assertEquals("a,b", app(other).also { it.signIn() }.expenses())
        }

    // C12, C13
    @Test
    fun offline_theRecordsStay_unlessTheUserSaysTwiceThatTheyGo() =
        test {
            val app = saved()
            val id = app.account().id
            app.expense("b")
            app.online.value = false
            app.signOut.open()
            app.signOut.save()
            val failed = assertIs<SignOutState.NotSaved>(app.signOut.state.value)
            assertEquals(CloudNeed.CONNECTION to 1, failed.need to failed.unsent.changes)
            app.signOut.signOut(remove = true)
            assertEquals(failed, app.signOut.state.value)
            app.signOut.signOut(remove = false)
            assertEquals(SignOutState.Closed, app.signOut.state.value)
            assertEquals("a,b", app.expenses())
            assertEquals(id, app.account().keptFrom)
            assertNotEquals(id, app.account().id)
            assertTrue(SignOutState.Removing !in app.shown)

            // R10: the same profile takes them back without a question
            app.online.value = true
            app.signIn()
            assertEquals(listOf<SignInQuestion?>(null), app.questions)
            assertEquals(id, app.account().id)
            assertEquals("a,b", app.expenses())
        }

    @Test
    fun removedAnyway_theUnsavedOnesAreGone() =
        test {
            val app = saved()
            app.expense("b")
            app.signOut.open()
            app.signOut.signOut(remove = true, anyway = true)
            assertEquals("", app.expenses())
            app.signIn()
            assertEquals("a", app.expenses())
        }

    // C14
    @Test
    fun withoutRecordsInTheCloud_thisIsTheOnlyCopy() =
        test {
            val app = app(kens)
            app.account()
            app.expense("a")
            app.signIn(keepProfile = true, keepRecords = false)
            app.signOut.open()
            assertEquals(SignOutState.OnlyCopy, app.signOut.state.value)
        }

    // C15
    @Test
    fun anAccountThatIsNotSaved_isSavedFirst() =
        test {
            val app = app(kens)
            app.account()
            app.signIn(keepProfile = true, keepRecords = false)
            drive.names.filter { it.startsWith("account-") }.forEach(drive::remove)
            drive.uploadError = Result.Error("offline", DriveOfflineException())
            app.signOut.open()
            assertEquals(SignOutState.AccountNotSaved(CloudNeed.CONNECTION), app.signOut.state.value)
            drive.uploadError = null
            app.signOut.save()
            assertEquals(SignOutState.Saved, app.signOut.state.value)
        }

    // C16
    @Test
    fun anEntryAddedAfterTheCheck_stopsTheRemoval() =
        test {
            val app = saved()
            app.signOut.open()
            app.expense("b")
            app.signOut.signOut(remove = true)
            assertIs<SignOutState.Unsaved>(app.signOut.state.value)
            assertEquals("a,b", app.expenses())
            assertTrue(app.connection.recordsOn())
        }

    // C17
    @Test
    fun closedWhileRemoving_theNextStartEndsIt() =
        test {
            val app = saved()
            val id = app.account().id
            app.scope.cancel()
            kens.mark.step = SignOutStep(isRemoving = true, wasRecordsOn = true, checkedAt = null, keptFrom = null, keptAmounts = null)
            val again = app(kens)
            assertEquals(SignOutState.Removing, again.signOut.state.value)
            again.signOut.finish()
            assertEquals("", again.expenses())
            assertNull(kens.google.stored)
            assertNull(kens.mark.step)
            assertNotEquals(id, again.account().id)
        }

    @Test
    fun anEntryAddedInTheLastMoment_staysAndSyncGoesOn() =
        test {
            val app = saved()
            app.scope.cancel()
            kens.mark.step = SignOutStep(isRemoving = true, wasRecordsOn = true, checkedAt = 1, keptFrom = null, keptAmounts = null)
            val again = app(kens)
            again.signOut.finish()
            assertIs<SignOutState.Unsaved>(again.signOut.state.value)
            assertEquals("a", again.expenses())
            assertTrue(again.connection.recordsOn())
        }
}
